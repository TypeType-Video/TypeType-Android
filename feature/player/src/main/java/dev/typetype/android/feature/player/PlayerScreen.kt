package dev.typetype.android.feature.player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import dev.typetype.android.feature.player.components.LocalLivePlayback
import dev.typetype.android.feature.player.components.LocalPlayerOffline
import dev.typetype.android.feature.player.host.LocalPlayerOpening
import dev.typetype.android.feature.player.host.isTallVideo
import dev.typetype.android.feature.player.components.LocalCommentGifsAnimated
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import dev.typetype.android.R
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.feature.player.components.LocalMediaController
import dev.typetype.android.feature.player.components.LocalPlayerThumbs
import dev.typetype.android.feature.player.components.LocalSeekbarThumbIcon
import dev.typetype.android.feature.player.components.seekbarThumbIcon
import dev.typetype.android.playback.PlaybackCodecSupport
import dev.typetype.android.playback.PrepareSabrPlayback
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.merge

private const val PLAYLIST_NAME_PLACEHOLDER = "__PLAYLIST_NAME__"

@Composable
fun PlayerRoute(
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    hostTransitionProgress: () -> Float = { 0f },
    onFullscreenChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onFailedChange: (Boolean) -> Unit = {},
    onTallVideoChange: (Boolean) -> Unit = {},
    onOpenAccounts: () -> Unit,
    onOpenLinkedAccounts: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onAutoplayVideo: (videoUrl: String) -> Unit = onPlayVideo,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    viewModel: PlayerViewModel = hiltViewModel(),
    channelActionsViewModel: PlayerChannelActionsViewModel = hiltViewModel(),
    danmakuViewModel: PlayerDanmakuViewModel = hiltViewModel(),
    tvViewModel: PlayerTvViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val channelState by channelActionsViewModel.state.collectAsStateWithLifecycle()
    val danmakuState by danmakuViewModel.state.collectAsStateWithLifecycle()
    val playerEvents = remember(viewModel, channelActionsViewModel) {
        merge(viewModel.events, channelActionsViewModel.events)
    }
    val channelUrl = state.stream?.uploaderUrl.orEmpty()
    PlayRequestEffect(LocalMediaController.current, state.videoUrl, viewModel.playRequests)
    val failed = state.error != null
    LaunchedEffect(failed) { onFailedChange(failed) }
    val tallVideo = state.stream?.isTallVideo() == true
    LaunchedEffect(tallVideo) { onTallVideoChange(tallVideo) }
    val network by viewModel.networkMonitor.states.collectAsStateWithLifecycle()
    val controller = LocalMediaController.current
    val playOnTv = rememberPlayerTvAction(tvViewModel, state.videoUrl, state.stream, controller)
    val tvCast = rememberPlayerTvCast(tvViewModel, state.videoUrl, controller)
    CompositionLocalProvider(
        LocalPlayerOffline provides !network.isAvailable,
        LocalPlayerTvAction provides playOnTv,
        LocalPlayerTvCast provides tvCast,
    ) {
    PlayerScreen(
        state = state,
        commentsFlow = viewModel.comments,
        eventsFlow = playerEvents,
        commentsRepository = viewModel.commentsRepository,
        prepareSabrPlayback = viewModel.sabrPlayback::prepare,
        codecSupport = viewModel.codecSupport,
        loadSubtitleCues = viewModel.subtitleCueLoader::load,
        isFullscreen = isFullscreen,
        hostTransitionProgress = hostTransitionProgress,
        onFullscreenChange = onFullscreenChange,
        onNavigateBack = onNavigateBack,
        onOpenAccounts = onOpenAccounts,
        onOpenLinkedAccounts = onOpenLinkedAccounts,
        onPlayVideo = onPlayVideo,
        onAutoplayVideo = onAutoplayVideo,
        onOpenChannel = onOpenChannel,
        onOpenPlaylist = onOpenPlaylist,
        modifier = modifier,
        isSubscribed = channelState.isSubscribed(channelUrl),
        subscriptionInFlight = channelState.isUpdating(channelUrl),
        onToggleSubscription = {
            state.stream?.let(channelActionsViewModel::toggle)
        },
        danmakuState = danmakuState,
        onDanmakuAction = danmakuViewModel::onAction,
        onAction = { action ->
            val savedByTv = action is PlayerAction.OnSaveProgress && tvViewModel.playsElsewhere(action.videoUrl)
            if (!savedByTv) viewModel.onAction(action)
        },
    )
    }
}

@Composable
fun PlayerScreen(
    state: PlayerState,
    commentsFlow: Flow<PagingData<Comment>>,
    modifier: Modifier = Modifier,
    eventsFlow: Flow<PlayerEvent> = emptyFlow(),
    commentsRepository: dev.typetype.android.domain.comments.CommentsRepository? = null,
    prepareSabrPlayback: PrepareSabrPlayback = { _, _, _ -> null },
    codecSupport: PlaybackCodecSupport,
    loadSubtitleCues: LoadSubtitleCues = { Result.success(emptyList()) },
    isFullscreen: Boolean = false,
    hostTransitionProgress: () -> Float = { 0f },
    onFullscreenChange: (Boolean) -> Unit = {},
    onNavigateBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenLinkedAccounts: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onAutoplayVideo: (videoUrl: String) -> Unit = onPlayVideo,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    isSubscribed: Boolean = false,
    subscriptionInFlight: Boolean = false,
    onToggleSubscription: () -> Unit = {},
    danmakuState: PlayerDanmakuState = PlayerDanmakuState(),
    onDanmakuAction: (PlayerDanmakuAction) -> Unit = {},
    onAction: (PlayerAction) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val thumbs = remember(state.videoUrl, state.isLiked, state.isDisliked, onAction) { state.thumbs(onAction) }
    val liked = stringResource(R.string.snackbar_liked)
    val unliked = stringResource(R.string.snackbar_unliked)
    val disliked = stringResource(R.string.snackbar_disliked)
    val undisliked = stringResource(R.string.snackbar_undisliked)
    val watchLaterAdded = stringResource(R.string.player_snackbar_watch_later_added)
    val watchLaterRemoved = stringResource(R.string.player_snackbar_watch_later_removed)
    val downloadQueued = stringResource(R.string.player_snackbar_download_queued)
    val downloadCached = stringResource(R.string.player_snackbar_download_cached)
    val downloadEnqueued = stringResource(R.string.player_snackbar_download_enqueued)
    val downloadFailed = stringResource(R.string.player_snackbar_download_failed)
    val actionFailed = stringResource(R.string.snackbar_action_failed)
    val addedToPlaylist = stringResource(
        R.string.player_snackbar_added_to_playlist,
        PLAYLIST_NAME_PLACEHOLDER,
    )
    LaunchedEffect(
        eventsFlow,
        liked,
        unliked,
        disliked,
        undisliked,
        watchLaterAdded,
        watchLaterRemoved,
        downloadQueued,
        downloadCached,
        downloadEnqueued,
        downloadFailed,
        actionFailed,
        addedToPlaylist,
    ) {
        eventsFlow.collect { event ->
            val message = when (event) {
                PlayerEvent.Liked -> liked
                PlayerEvent.Unliked -> unliked
                PlayerEvent.Disliked -> disliked
                PlayerEvent.Undisliked -> undisliked
                is PlayerEvent.WatchLaterAdded -> watchLaterAdded
                PlayerEvent.WatchLaterRemoved -> watchLaterRemoved
                is PlayerEvent.AddedToPlaylist ->
                    addedToPlaylist.replace(PLAYLIST_NAME_PLACEHOLDER, event.playlistName)
                is PlayerEvent.DownloadQueued -> if (event.cached) downloadCached else downloadQueued
                is PlayerEvent.DownloadEnqueued -> downloadEnqueued
                PlayerEvent.DownloadFailed -> downloadFailed
                PlayerEvent.ActionFailed -> actionFailed
            }
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.navigationBarsPadding()) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding),
            color = MaterialTheme.colorScheme.background,
        ) {
            CompositionLocalProvider(
                LocalSeekbarThumbIcon provides state.userSettings.seekbarThumbIcon(),
                LocalCommentGifsAnimated provides state.commentGifsAnimated,
                LocalPlayerThumbs provides thumbs,
                LocalLivePlayback provides (state.stream?.isLive == true),
            ) {
                val opening = LocalPlayerOpening.current
                when {
                    state.isLoading || (opening?.travelling == true && state.error == null) -> PlayerPlaceholderLayer(hostTransitionProgress) {
                        LoadingState()
                    }
                    state.error != null -> PlayerPlaceholderLayer(hostTransitionProgress) {
                        ErrorState(
                            classification = state.error,
                            onNavigateBack = onNavigateBack,
                            onRetry = { onAction(PlayerAction.OnRetry) },
                            onOpenAccounts = onOpenAccounts,
                            onOpenLinkedAccounts = onOpenLinkedAccounts,
                        )
                    }
                    state.stream != null -> LoadedPlayer(
                        stream = state.stream,
                        videoUrl = state.videoUrl,
                        resumeAtMillis = state.resumeAtMillis,
                        initialPlayWhenReady = state.initialPlayWhenReady,
                        playbackBindGeneration = state.playbackBindGeneration,
                        isLiked = state.isLiked,
                        isDisliked = state.isDisliked,
                        isInWatchLater = state.isInWatchLater,
                        gestureConfig = state.gestureConfig,
                        playbackBrightnessPercent = state.playbackBrightnessPercent,
                        autoplayCountdownSeconds = state.autoplayCountdownSeconds,
                        audioOnlyPlaybackDefault = state.audioOnlyPlaybackDefault,
                        preferredCodec = state.preferredCodec,
                        userSettings = state.userSettings,
                        playlists = state.playlists,
                        playlistPickerVisible = state.playlistPickerVisible,
                        playlistActionInFlight = state.playlistActionInFlight,
                        downloadInFlight = state.downloadInFlight,
                        playbackQueue = state.playbackQueue,
                        navigation = PlayerNavigationControls(
                            availability = PlayerNavigationAvailability(
                                previous = state.canPlayPreviousVideo,
                                next = state.canPlayNextVideo,
                            ),
                            onPrevious = { onAction(PlayerAction.OnPlayPreviousVideo) },
                            onNext = { onAction(PlayerAction.OnPlayNextVideo) },
                        ),
                        endScreen = EndScreenActions(onPlayVideo, onOpenChannel, onOpenPlaylist),
                        commentsFlow = commentsFlow,
                        commentsRepository = commentsRepository,
                        prepareSabrPlayback = prepareSabrPlayback,
                        codecSupport = codecSupport,
                        loadSubtitleCues = loadSubtitleCues,
                        isFullscreen = isFullscreen,
                        hostTransitionProgress = hostTransitionProgress,
                        onFullscreenChange = onFullscreenChange,
                        onNavigateBack = onNavigateBack,
                        onOpenAccounts = onOpenAccounts,
                        onPlayVideo = onPlayVideo,
                        onAutoplayVideo = onAutoplayVideo,
                        onOpenChannel = onOpenChannel,
                        isSubscribed = isSubscribed,
                        subscriptionInFlight = subscriptionInFlight,
                        onToggleSubscription = onToggleSubscription,
                        danmakuState = danmakuState,
                        onDanmakuAction = onDanmakuAction,
                        onAction = onAction,
                    )
                }
            }
        }
    }
}
