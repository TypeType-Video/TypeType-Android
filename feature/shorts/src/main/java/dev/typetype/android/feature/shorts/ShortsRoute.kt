package dev.typetype.android.feature.shorts

import androidx.core.view.WindowCompat
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.LocalAppSnackbarHost
import dev.typetype.android.core.ui.copyPlainText
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.menu.rememberVideoMenuScope
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.player.PlayerChannelActionsViewModel
import dev.typetype.android.feature.player.PlayerViewModel
import dev.typetype.android.feature.player.ShortsPlayerRoute
import dev.typetype.android.feature.player.components.CommentsSheet
import dev.typetype.android.feature.player.components.LocalMediaController
import dev.typetype.android.feature.player.components.rememberCurrentMediaId
import dev.typetype.android.feature.player.components.rememberPlayerPlaybackStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShortsRoute(
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    playerHostController: PlayerHostController,
    playerViewModel: PlayerViewModel,
    viewModel: ShortsViewModel = hiltViewModel(),
    channelActionsViewModel: PlayerChannelActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playerState by playerViewModel.state.collectAsStateWithLifecycle()
    val channelState by channelActionsViewModel.state.collectAsStateWithLifecycle()
    val playerHostState by playerHostController.state.collectAsStateWithLifecycle()
    val mediaController = LocalMediaController.current
    val currentMediaId = rememberCurrentMediaId(mediaController)
    val playbackStatus = mediaController?.let { rememberPlayerPlaybackStatus(it) }
    val menuScope = rememberVideoMenuScope(onOpenChannel, quietLikes = true)
    val visibleState = remember(state, menuScope) {
        state.copy(videos = state.videos.filterNot(menuScope::isHidden))
    }
    val snackbarHost = LocalAppSnackbarHost.current
    val context = LocalContext.current
    val codecSupport = playerViewModel.codecSupport
    val activity = LocalActivity.current
    // A Short sits in a black frame, bars included: the system icons stay white, whatever the theme.
    DisposableEffect(activity) {
        val bars = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val wasLightStatus = bars?.isAppearanceLightStatusBars
        val wasLightNavigation = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            if (wasLightStatus != null) bars.isAppearanceLightStatusBars = wasLightStatus
            if (wasLightNavigation != null) bars.isAppearanceLightNavigationBars = wasLightNavigation
        }
    }
    val actionFailed = stringResource(R.string.snackbar_action_failed)
    val titleCopied = stringResource(R.string.shorts_title_copied)
    val coroutineScope = rememberCoroutineScope()
    var commentsVideoUrl by remember { mutableStateOf<String?>(null) }
    var playbackOptionsOpen by remember { mutableStateOf(false) }
    val playbackReady = playerHostState.target == PlayerHostTarget.Embedded &&
        currentMediaId == playerHostState.videoUrl &&
        playbackStatus?.playbackState == Player.STATE_READY

    LaunchedEffect(channelActionsViewModel, snackbarHost, actionFailed) {
        channelActionsViewModel.events.collect {
            snackbarHost?.showSnackbar(actionFailed, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(playerState.videoUrl, playerState.stream) {
        playerState.stream?.let { viewModel.learnChannel(playerState.videoUrl, it) }
    }

    var activeVideo by remember { mutableStateOf<Video?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onAction(ShortsAction.Part) }
    DisposableEffect(playerHostController) {
        onDispose {
            playerHostController.closeEmbeddedPlayback()
            viewModel.onAction(ShortsAction.Part)
        }
    }
    ShortsWatchEffect(mediaController, activeVideo) { viewModel.onAction(ShortsAction.Left(it)) }
    LaunchedEffect(visibleState.hidden, visibleState.videos.isEmpty()) {
        if (visibleState.hidden || visibleState.videos.isEmpty()) {
            playerHostController.closeEmbeddedPlayback()
        }
    }

    ShortsScreen(
        state = visibleState,
        onPlayVideo = { url ->
            if (
                playerHostState.videoUrl == url &&
                playerHostState.target == PlayerHostTarget.Embedded
            ) {
                playerHostController.expand()
            } else {
                onPlayVideo(url)
            }
        },
        onOpenChannel = { feedChannelUrl ->
            val playbackChannelUrl = playerState.stream?.uploaderUrl?.takeIf {
                playerState.videoUrl == playerHostState.videoUrl && it.isNotBlank()
            }
            (playbackChannelUrl ?: feedChannelUrl.takeIf(String::isNotBlank))?.let(onOpenChannel)
        },
        onRefresh = { viewModel.onAction(ShortsAction.Refresh) },
        onLoadMore = { viewModel.onAction(ShortsAction.LoadMore) },
        menuItemState = menuScope::stateFor,
        onMenuAction = { action, video -> menuScope.onAction(action, video) },
        onShowComments = if (playerState.userSettings.hideComments) null else {
            { video -> commentsVideoUrl = video.url }
        },
        onPlaybackOptions = { playbackOptionsOpen = true },
        commentsOpen = commentsVideoUrl != null,
        onToggleRefused = { viewModel.onAction(ShortsAction.ToggleRefused(it.url)) },
        onCopyTitle = { title ->
            copyPlainText(
                context = context,
                value = title,
                labelRes = R.string.shorts_title_clipboard_label,
                confirmationRes = R.string.shorts_title_copied,
            )
            coroutineScope.launch {
                snackbarHost?.showSnackbar(titleCopied, duration = SnackbarDuration.Short)
            }
        },
        isSubscribed = { channelState.isSubscribed(it.uploaderUrl) },
        subscriptionInFlight = { channelState.isUpdating(it.uploaderUrl) },
        onToggleSubscription = { video ->
            channelActionsViewModel.toggle(
                video.uploaderUrl,
                video.uploaderName,
                video.uploaderAvatarUrl,
            )
        },
        embeddedPlaybackEnabled = true,
        playbackReady = playbackReady,
        onActiveVideoChanged = { video ->
            activeVideo = video
            if (video == null) {
                mediaController?.pause()
            } else {
                val host = playerHostController.state.value
                if (host.videoUrl != video.url) {
                    mediaController?.pause()
                } else if (host.target != PlayerHostTarget.Embedded) {
                    // The same video was waiting in the mini player: taking the screen as a Short starts it.
                    mediaController?.play()
                }
                playerHostController.openEmbeddedVideo(
                    url = video.url,
                    autoplay = true,
                    returnPositionMillis = mediaController?.currentPosition?.coerceAtLeast(0L),
                    returnPlayWhenReady = mediaController?.playWhenReady == true,
                )
            }
        },
        onUpcomingVideosChanged = { videos ->
            if (context.allowsShortsPlaybackPrefetch()) {
                videos.forEachIndexed { index, video ->
                    if (index > 0) delay(SHORTS_SECONDARY_PREFETCH_DELAY_MILLIS)
                    viewModel.preheatPlayback(
                        videoUrl = video.url,
                        settings = playerState.userSettings,
                        codecSupport = codecSupport,
                        prepareSession = index == 0,
                    )
                }
            }
        },
        statsForVideo = { video ->
            val stream = playerState.stream.takeIf { playerState.videoUrl == video.url }
            ShortsVideoStats(
                viewCount = stream?.viewCount?.takeIf { it >= 0L }
                    ?: video.viewCount.takeIf { it >= 0L },
                likeCount = stream?.likeCount?.takeIf { it >= 0L },
                dislikeCount = stream?.dislikeCount?.takeIf { it >= 0L },
            )
        },
        embeddedPlayback = { video, onAdvance, onDoubleTap ->
            if (
                playerHostState.videoUrl == video.url &&
                playerHostState.target == PlayerHostTarget.Embedded
            ) {
                ShortsPlayerRoute(
                    videoUrl = video.url,
                    viewModel = playerViewModel,
                    onAdvance = onAdvance,
                    onDoubleTap = onDoubleTap,
                    optionsVisible = playbackOptionsOpen,
                    onOptionsDismiss = { playbackOptionsOpen = false },
                )
            }
        },
    )

    commentsVideoUrl?.let { videoUrl ->
        CommentsSheet(
            pagingFlow = playerViewModel.comments,
            videoUrl = videoUrl,
            commentsRepository = playerViewModel.commentsRepository,
            onDismiss = { commentsVideoUrl = null },
            onTimestampClick = { positionMillis ->
                mediaController?.seekTo(positionMillis)
                commentsVideoUrl = null
            },
        )
    }
}

private const val SHORTS_SECONDARY_PREFETCH_DELAY_MILLIS = 750L
