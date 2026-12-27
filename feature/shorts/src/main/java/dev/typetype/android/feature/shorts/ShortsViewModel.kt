package dev.typetype.android.feature.shorts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.shortIdentity
import dev.typetype.android.domain.library.VideoMetaRepository
import dev.typetype.android.domain.library.cacheVideos
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.domain.usersettings.UserSettingsRepository
import dev.typetype.android.feature.player.PlaybackPreheater
import dev.typetype.android.playback.PlaybackCodecSupport
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PREPARING_TRIES = 6
private const val PREPARING_MILLIS = 2_000L

@HiltViewModel
class ShortsViewModel @Inject constructor(
    private val feedRepository: HomeFeedRepository,
    private val videoMetaRepository: VideoMetaRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val errorMapper: UserErrorMapper,
    private val playbackPreheater: PlaybackPreheater,
) : ViewModel() {
    private val _state = MutableStateFlow(ShortsState())
    val state = _state.asStateFlow()

    private val visit = ShortsVisit()
    private var loadJob: Job? = null
    private val playbackPreloads = mutableMapOf<String, ShortsPlaybackPreload>()

    init {
        viewModelScope.launch {
            userSettingsRepository.observe()
                .map { it.hideShorts }
                .distinctUntilChanged()
                .collect { hidden ->
                    if (hidden) {
                        loadJob?.cancel()
                        _state.value = ShortsState(isLoading = false, hidden = true)
                    } else {
                        refresh()
                    }
                }
        }
        viewModelScope.launch { userSettingsRepository.refresh() }
    }

    fun onAction(action: ShortsAction) {
        when (action) {
            ShortsAction.Refresh -> refresh()
            ShortsAction.LoadMore -> loadMore()
            ShortsAction.Part -> part()
            is ShortsAction.Left -> left(action.played)
            is ShortsAction.ToggleRefused -> toggleRefused(action.url)
        }
    }

    internal fun preheatPlayback(
        videoUrl: String,
        settings: UserSettings,
        codecSupport: PlaybackCodecSupport,
        prepareSession: Boolean,
    ) {
        val jobToStart = synchronized(playbackPreloads) {
            playbackPreloads[videoUrl]?.takeIf { it.job.isActive }?.let {
                it.prepareSession = it.prepareSession || prepareSession
                return
            }
            val preload = ShortsPlaybackPreload(prepareSession)
            val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
                playbackPreheater.preheat(
                    videoUrl,
                    settings,
                    codecSupport,
                    onStream = { learnChannel(videoUrl, it) },
                ) {
                    synchronized(playbackPreloads) { preload.prepareSession }
                }
            }
            preload.job = job
            playbackPreloads[videoUrl] = preload
            job.invokeOnCompletion {
                synchronized(playbackPreloads) {
                    if (playbackPreloads[videoUrl] === preload) playbackPreloads.remove(videoUrl)
                }
            }
            job
        }
        jobToStart.start()
    }

    internal fun learnChannel(videoUrl: String, stream: Stream) = _state.update {
        it.copy(channels = it.channels.learning(videoUrl, stream.shortsChannel()))
    }

    private fun refresh() {
        loadJob?.cancel()
        visit.restart()
        _state.update {
            it.copy(
                videos = emptyList(),
                isLoading = true,
                isLoadingMore = false,
                hidden = false,
                errorMessage = null,
                errorRequestId = null,
                loadMoreError = false,
                refused = emptySet(),
                channels = emptyMap(),
            )
        }
        ask()
    }

    private fun loadMore() {
        val current = _state.value
        if (current.isLoading || !current.hasMore || loadJob?.isActive == true) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = false) }
        ask()
    }

    private fun ask() {
        loadJob = viewModelScope.launch {
            repeat(PREPARING_TRIES) {
                val request = visit.request(_state.value.videos)
                val next = feedRepository.nextShorts(request).getOrElse { failure ->
                    showFailure(failure)
                    return@launch
                }
                visit.answered(request, next)
                val known = _state.value.videos.mapTo(mutableSetOf()) { it.shortIdentity() }
                val additions = next.videos.filter { known.add(it.shortIdentity()) }
                val waiting = next.preparing && additions.isEmpty()
                _state.update {
                    it.copy(videos = it.videos + additions, hasMore = next.hasMore || next.preparing, isLoading = waiting && it.isLoading)
                }
                videoMetaRepository.cacheVideos(additions)
                if (additions.isNotEmpty() || !next.preparing && next.continuation == null) {
                    _state.update { it.copy(isLoadingMore = false) }
                    return@launch
                }
                if (waiting) delay(PREPARING_MILLIS)
            }
            _state.update { it.copy(isLoading = false, isLoadingMore = false) }
        }
    }

    private fun showFailure(failure: Throwable) {
        val details = errorMapper.details(failure, R.string.shorts_load_failed)
        _state.update {
            if (it.videos.isEmpty()) {
                it.copy(isLoading = false, isLoadingMore = false, errorMessage = details.message, errorRequestId = details.requestId)
            } else {
                it.copy(isLoadingMore = false, loadMoreError = true)
            }
        }
    }

    private fun left(played: ShortPlayed) {
        if (played.url !in _state.value.refused) return visit.left(played)
        visit.left(played.copy(notInterested = true))
        // What was chosen before this refusal goes, except the next Short, which is ready to play.
        _state.update { state ->
            val place = state.videos.indexOfFirst { it.url == played.url }
            if (place < 0) state else state.copy(videos = state.videos.take(place + 2))
        }
        loadMore()
    }

    private fun toggleRefused(url: String) = _state.update {
        it.copy(refused = if (url in it.refused) it.refused - url else it.refused + url)
    }

    private fun part() {
        if (loadJob?.isActive == true) return
        val request = visit.parting() ?: return
        viewModelScope.launch { feedRepository.nextShorts(request).onFailure { visit.notParted(request) } }
    }
}

private class ShortsPlaybackPreload(
    var prepareSession: Boolean,
) {
    lateinit var job: Job
}
