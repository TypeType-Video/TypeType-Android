package dev.typetype.android.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.data.account.AccountScopeProvider
import dev.typetype.android.domain.account.AccountRepository
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import dev.typetype.android.domain.remote.track
import dev.typetype.android.feature.player.tv.TvCast
import dev.typetype.android.feature.player.tv.TvCastEnd
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The TVs the open video can go to, and the one that plays it. */
@HiltViewModel
class PlayerTvViewModel @Inject constructor(
    private val remote: RemoteControlRepository,
    private val accountScope: AccountScopeProvider,
    private val accounts: AccountRepository,
) : ViewModel() {
    private val _tvs = MutableStateFlow<List<RemoteTv>>(emptyList())
    val tvs = _tvs.asStateFlow()
    private val _cast = MutableStateFlow<TvCast?>(null)
    val cast = _cast.asStateFlow()
    private var elsewhere: String? = null
    private var followJob: Job? = null

    fun refresh() {
        viewModelScope.launch { load() }
    }

    /** Keeps the list fresh while a person chooses. */
    suspend fun watchTvs() {
        while (true) {
            load()
            delay(CHOOSING_REFRESH_MILLIS)
        }
    }

    fun play(tv: RemoteTv, videoUrl: String, positionMs: Long?) {
        if (_cast.value?.tv?.deviceId != tv.deviceId) command(RemoteCommand.Pause)
        val opening = TvCast(videoUrl, tv, startedAt = now(), before = tv.video?.url, positionMs = positionMs ?: 0)
        _cast.value = opening
        elsewhere = videoUrl
        follow()
        viewModelScope.launch {
            when (remote.send(tv.deviceId, RemoteCommand.Open(videoUrl, positionMs))) {
                RemoteSendResult.Sent -> Unit
                RemoteSendResult.Offline -> end(opening, TvCastEnd.Gone)
                RemoteSendResult.TooFast, RemoteSendResult.Failed -> end(opening, TvCastEnd.Unreachable)
            }
        }
    }

    fun command(command: RemoteCommand) {
        val cast = _cast.value?.takeIf { it.ended == null } ?: return
        _cast.value = cast.commanded(command, now())
        viewModelScope.launch { remote.send(cast.tv.deviceId, command) }
    }

    fun follow() {
        followJob?.cancel()
        val cast = _cast.value?.takeIf { it.ended == null } ?: return
        followJob = viewModelScope.launch {
            launch {
                delay(OPEN_LIMIT_MILLIS)
                if (_cast.value?.opening == true) end(cast, TvCastEnd.Unreachable)
            }
            remote.track(cast.tv.deviceId).collect { event ->
                when (event) {
                    is RemoteTvEvent.State -> _cast.update { it?.after(event.tv, now()) }
                    RemoteTvEvent.Gone -> end(cast, TvCastEnd.Gone)
                }
            }
        }
    }

    fun unfollow() {
        followJob?.cancel()
    }

    /** Ends the cast to play here again, and returns where the TV was when it had started. */
    fun takeBack(): Long? {
        val cast = _cast.value
        command(RemoteCommand.Pause)
        forget()
        elsewhere = null
        return cast?.takeIf { it.showing != null }?.position(now())
    }

    /** The player shows [videoUrl]: a cast of another video is no longer its business. */
    fun onVideo(videoUrl: String) {
        if (_cast.value?.videoUrl != videoUrl) {
            forget()
            if (elsewhere == videoUrl) elsewhere = null
        }
    }

    /** The TV saves the progress of a video it was sent; the place it left here would bring it back. */
    fun playsElsewhere(videoUrl: String): Boolean = elsewhere == videoUrl

    fun now(): Long = System.nanoTime() / 1_000_000

    private fun forget() {
        unfollow()
        _cast.value = null
    }

    private fun end(cast: TvCast, reason: TvCastEnd) {
        val current = _cast.value ?: return
        if (current.startedAt != cast.startedAt || current.ended != null) return
        _cast.value = current.endedBy(reason, now())
        unfollow()
    }

    private suspend fun load() {
        _tvs.value = if (signedIn()) remote.tvs().getOrDefault(emptyList()) else emptyList()
    }

    private suspend fun signedIn(): Boolean = combine(accountScope.observe(), accounts.observeAccounts()) { scope, known ->
        scope != null && known.any { it.serverId == scope.serverId && it.id == scope.accountId && !it.isGuest }
    }.first()

    private companion object {
        const val CHOOSING_REFRESH_MILLIS = 3_000L
        const val OPEN_LIMIT_MILLIS = 20_000L
    }
}

/** Where the TV starts the video, or null when it should decide by itself: a live, the very start or the very end. */
internal fun tvStartPosition(positionMs: Long, durationMs: Long, isLive: Boolean): Long? = when {
    isLive || positionMs < BARELY_STARTED_MS -> null
    durationMs > 0 && positionMs > durationMs - NEARLY_OVER_MS -> null
    else -> positionMs
}

private const val BARELY_STARTED_MS = 3_000L
private const val NEARLY_OVER_MS = 5_000L
