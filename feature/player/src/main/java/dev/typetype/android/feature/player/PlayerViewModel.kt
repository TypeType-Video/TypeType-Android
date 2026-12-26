package dev.typetype.android.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.data.network.PlaybackNetworkMonitor
import dev.typetype.android.domain.comments.CommentsRepository
import dev.typetype.android.domain.download.DownloadProgress
import dev.typetype.android.domain.download.DownloadRepository
import dev.typetype.android.domain.download.DownloadSelection
import dev.typetype.android.domain.library.LibraryRepository
import dev.typetype.android.domain.preferences.PreferencesRepository
import dev.typetype.android.domain.usersettings.UserSettingsRepository
import dev.typetype.android.feature.player.error.classifyStreamError
import dev.typetype.android.playback.DevicePlaybackCodecSupport
import dev.typetype.android.services.PlaybackBandwidthEstimate
import dev.typetype.android.services.PlaybackQueueCoordinator
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playerStreamLoader: PlayerStreamLoader,
    private val playerLibraryActions: PlayerLibraryActions,
    private val preferencesRepository: PreferencesRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val playerHostController: PlayerHostController,
    private val downloadRepository: DownloadRepository,
    sabrPlaybackFactory: PlayerSabrPlaybackFactory,
    private val playbackQueueCoordinator: PlaybackQueueCoordinator,
    val commentsRepository: CommentsRepository,
    val subtitleCueLoader: PlayerSubtitleCueLoader,
    val codecSupport: DevicePlaybackCodecSupport,
    internal val networkMonitor: PlaybackNetworkMonitor,
    bandwidthEstimate: PlaybackBandwidthEstimate,
    liveSabrFallback: LiveSabrFallback,
) : ViewModel() {
    private val videoUrlFlow = combine(
        playerHostController.state.map { it.videoUrl },
        playbackQueueCoordinator.state,
    ) { hostUrl, queue -> queue.current?.videoUrl ?: hostUrl }
        .distinctUntilChanged()
    private val _state = MutableStateFlow(PlayerState())
    val state = _state.asStateFlow()
    val playRequests: Flow<String> = playerHostController.playRequests
    internal val sabrPlayback = sabrPlaybackFactory.create(
        onFailure = { stream, failure ->
            val current = _state.value.stream
            if (current?.id == stream.id && current.requestScope == stream.requestScope) {
                if (liveSabrFallback.take(stream)) {
                    loadStream(_state.value.videoUrl)
                } else {
                    _state.update { it.copy(error = classifyStreamError(failure, networkMonitor.states.value.isAvailable)) }
                }
            }
        },
    )
    private val _events = Channel<PlayerEvent>(Channel.BUFFERED)
    val events: Flow<PlayerEvent> = _events.receiveAsFlow()
    val comments = playerCommentsFlow(commentsRepository, videoUrlFlow, viewModelScope)
    private var loadStreamJob: Job? = null
    private val playerPreferences = PlayerPreferenceCoordinator(
        preferencesRepository,
        userSettingsRepository,
        networkMonitor.states,
        videoUrlFlow,
        bandwidthEstimate::bitsPerSecond,
        viewModelScope,
    )
    private val navigationController = PlayerNavigationController(playerHostController, playbackQueueCoordinator)
    private val libraryStatusObserver = PlayerLibraryStatusObserver(
        repository = libraryRepository,
        observeIsDisliked = playerLibraryActions::observeIsDisliked,
        scope = viewModelScope,
        currentUrl = ::currentUrl,
        onLikedChanged = { value -> _state.update { it.copy(isLiked = value) } },
        onDislikedChanged = { value -> _state.update { it.copy(isDisliked = value) } },
        onWatchLaterChanged = { value -> _state.update { it.copy(isInWatchLater = value) } },
    )
    init {
        observePlayerStreamNetworkRecovery(
            viewModelScope, state, networkMonitor.states, ::loadStream,
        )
        viewModelScope.launch {
            videoUrlFlow.collect { url ->
                val hostState = playerHostController.state.value
                _state.update {
                    it.copy(
                        videoUrl = url.orEmpty(),
                        stream = null,
                        resumeAtMillis = hostState.resumePositionMillis ?: 0L,
                        initialPlayWhenReady = hostState.initialPlayWhenReady,
                        isLoading = !url.isNullOrBlank(),
                        error = null,
                        isLiked = false,
                        isDisliked = false,
                        isInWatchLater = false,
                        downloadInFlight = false,
                    )
                }
                if (url.isNullOrBlank()) {
                    loadStreamJob?.cancel()
                    libraryStatusObserver.clear()
                } else {
                    loadStream(url)
                    libraryStatusObserver.observe(url)
                }
                navigationController.setRelatedVideoCount(0)
            }
        }
        liveSabrFallback.observe(viewModelScope, _state::value, ::loadStream)
        observePreferences()
        viewModelScope.launch {
            navigationController.state.collect { navigation ->
                _state.update {
                    it.copy(
                        playbackQueue = navigation.queue,
                        canPlayPreviousVideo = navigation.availability.previous,
                        canPlayNextVideo = navigation.availability.next,
                    )
                }
            }
        }
        viewModelScope.launch {
            libraryRepository.observePlaylists().collect { playlists ->
                _state.update { it.copy(playlists = playlists) }
            }
        }
    }
    private fun observePreferences() {
        viewModelScope.launch {
            playerPreferences.states.collect { prefs ->
                _state.update { it.applyPreferences(prefs) }
            }
        }
        viewModelScope.launch { playerPreferences.refresh() }
    }
    fun onAction(action: PlayerAction) {
        when (action) {
            PlayerAction.OnToggleLike -> react { url, now -> toggleLike(url, now.stream, now.isLiked) }
            PlayerAction.OnToggleDislike -> react { url, now -> toggleDislike(url, now.isLiked, now.isDisliked) }
            PlayerAction.OnToggleWatchLater -> toggleWatchLater()
            PlayerAction.OnRetry -> if (_state.value.stream == null) currentUrl()?.let(::loadStream) else _state.update(PlayerState::retryPlayback)
            PlayerAction.OnAdvanceQueue -> playbackQueueCoordinator.playAutoplayNow()
            PlayerAction.OnPlayPreviousVideo -> navigationController.playPrevious()
            PlayerAction.OnPlayNextVideo -> navigationController.playNext(
                _state.value.stream?.relatedStreams?.firstOrNull()?.url,
            )
            is PlayerAction.OnStartOver -> navigationController.playNext(action.recordingUrl)
            PlayerAction.OnCancelQueueAutoplay -> playbackQueueCoordinator.cancelAutoplay()
            PlayerAction.OnToggleQueueAutoplayPause ->
                playbackQueueCoordinator.toggleAutoplayPause()
            is PlayerAction.OnSetPlaybackBrightness -> playerPreferences.updateBrightness(action.percent) {
                _state.update { state -> state.copy(playbackBrightnessPercent = it) }
            }
            is PlayerAction.OnSetPreferredCodec -> {
                _state.update { it.copy(preferredCodec = action.codec) }
                playerPreferences.updatePreferredCodec(action.codec)
            }
            is PlayerAction.OnSetAutoplay -> updateAutoplay(action.enabled)
            is PlayerAction.OnSetShortsAutoAdvance -> updateShortsAutoAdvance(action.enabled)
            is PlayerAction.OnDownload -> downloadCurrentVideo(action.selection)
            PlayerAction.OnOpenPlaylistPicker ->
                _state.update { it.copy(playlistPickerVisible = true) }
            PlayerAction.OnDismissPlaylistPicker ->
                _state.update { it.copy(playlistPickerVisible = false) }
            is PlayerAction.OnAddToPlaylist -> addCurrentToPlaylist(action.playlistId)
            is PlayerAction.OnCreatePlaylistAndAdd -> createPlaylistAndAdd(action.name)
            is PlayerAction.OnSaveProgress -> viewModelScope.launch {
                libraryRepository.saveProgress(action.videoUrl, action.positionMillis)
            }
        }
    }

    private fun updateAutoplay(enabled: Boolean) {
        playerPreferences.updateAutoplay(
            enabled = enabled,
            onChanged = { value ->
                _state.update { it.copy(userSettings = it.userSettings.copy(autoplay = value)) }
            },
            onFailure = {
                _state.update { it.copy(userSettings = it.userSettings.copy(autoplay = !enabled)) }
                viewModelScope.launch { _events.send(PlayerEvent.ActionFailed) }
            },
        )
    }

    private fun updateShortsAutoAdvance(enabled: Boolean) {
        val show = { value: Boolean -> _state.update { it.copy(userSettings = it.userSettings.copy(shortsAutoAdvance = value)) } }
        show(enabled)
        viewModelScope.launch { playerPreferences.updateShortsAutoAdvance(enabled).onFailure { show(!enabled) } }
    }

    private fun addCurrentToPlaylist(playlistId: String) {
        val url = currentUrl() ?: return
        val stream = _state.value.stream ?: return
        val playlistName = _state.value.playlists.firstOrNull { it.id == playlistId }?.name.orEmpty()
        viewModelScope.launch {
            _state.update { it.copy(playlistActionInFlight = true) }
            playerLibraryActions.addToPlaylist(playlistId, url, stream).fold(
                onSuccess = {
                    _state.update {
                        it.copy(playlistActionInFlight = false, playlistPickerVisible = false)
                    }
                    _events.send(PlayerEvent.AddedToPlaylist(playlistName))
                },
                onFailure = {
                    _state.update { it.copy(playlistActionInFlight = false) }
                    _events.send(PlayerEvent.ActionFailed)
                },
            )
        }
    }

    private fun createPlaylistAndAdd(name: String) {
        val cleanedName = name.trim()
        if (cleanedName.isEmpty()) return
        val url = currentUrl() ?: return
        val stream = _state.value.stream ?: return
        viewModelScope.launch {
            _state.update { it.copy(playlistActionInFlight = true) }
            playerLibraryActions.createPlaylistAndAdd(cleanedName, url, stream).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            playlistActionInFlight = false,
                            playlistPickerVisible = false,
                        )
                    }
                    _events.send(PlayerEvent.AddedToPlaylist(cleanedName))
                },
                onFailure = {
                    _state.update { it.copy(playlistActionInFlight = false) }
                    _events.send(PlayerEvent.ActionFailed)
                },
            )
        }
    }

    private fun currentUrl(): String? = playbackQueueCoordinator.state.value.current?.videoUrl
        ?: playerHostController.state.value.videoUrl

    private fun downloadCurrentVideo(selection: DownloadSelection) {
        val url = currentUrl() ?: return
        val stream = _state.value.stream ?: return
        if (_state.value.downloadInFlight) return
        viewModelScope.launch {
            _state.update { if (it.videoUrl == url) it.copy(downloadInFlight = true) else it }
            var queuedSent = false
            suspendRunCatching {
                downloadRepository.downloadVideo(
                    videoUrl = url,
                    title = stream.title,
                    selection = selection,
                ).collect { progress ->
                    when (progress) {
                        is DownloadProgress.Queued -> {
                            if (!queuedSent) {
                                queuedSent = true
                                _events.send(PlayerEvent.DownloadQueued(progress.cached))
                            }
                        }
                        is DownloadProgress.Running -> Unit
                        is DownloadProgress.Enqueued ->
                            _events.send(PlayerEvent.DownloadEnqueued(progress.fileName))
                    }
                }
            }.onFailure {
                _events.send(PlayerEvent.DownloadFailed)
            }
            _state.update { if (it.videoUrl == url) it.copy(downloadInFlight = false) else it }
        }
    }

    private fun loadStream(url: String) {
        loadStreamJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadStreamJob = viewModelScope.launch {
            playerStreamLoader.load(url).collect { update ->
                if (currentUrl() != url) return@collect
                val online = networkMonitor.states.value.isAvailable
                _state.update { it.applyStreamUpdate(update, playerHostController.state.value, online) }
                navigationController.setRelatedVideoCount(
                    _state.value.stream?.relatedStreams?.size ?: 0,
                )
                when (update) {
                    is PlayerStreamUpdate.PlaybackReady ->
                        launch { playerStreamLoader.record(url, update.loaded.stream) }
                    is PlayerStreamUpdate.MetadataEnriched ->
                        launch { playerStreamLoader.cacheMetadata(url, update.stream) }
                    is PlayerStreamUpdate.Failed -> Unit
                }
            }
        }
    }

    private fun react(toggle: suspend PlayerLibraryActions.(String, PlayerState) -> Result<PlayerEvent>) {
        val url = currentUrl() ?: return
        val now = _state.value
        viewModelScope.launch { _events.send(playerLibraryActions.toggle(url, now).getOrDefault(PlayerEvent.ActionFailed)) }
    }

    private fun toggleWatchLater() {
        val url = currentUrl() ?: return
        val inWatchLater = _state.value.isInWatchLater
        val stream = _state.value.stream ?: return
        viewModelScope.launch {
            val result = playerLibraryActions.toggleWatchLater(url, stream, inWatchLater)
            result.fold(
                onSuccess = {
                    _events.send(
                        if (inWatchLater) PlayerEvent.WatchLaterRemoved
                        else PlayerEvent.WatchLaterAdded(stream.title),
                    )
                },
                onFailure = { _events.send(PlayerEvent.ActionFailed) },
            )
        }
    }
}
