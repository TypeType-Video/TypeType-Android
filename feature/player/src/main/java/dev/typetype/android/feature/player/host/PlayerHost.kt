package dev.typetype.android.feature.player.host

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import dev.typetype.android.core.ui.player.LocalVideoOpenOrigin
import dev.typetype.android.core.ui.theme.Motion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.feature.player.PlayerFullscreenEffect
import dev.typetype.android.feature.player.PlayerRoute as PlayerRouteScreen
import dev.typetype.android.feature.player.components.rememberAccessiblePlayerControls
import dev.typetype.android.feature.player.components.LocalPictureOwner
import dev.typetype.android.feature.player.components.rememberIsInPipMode
import dev.typetype.android.feature.player.components.rememberPictureOwner

private val MINI_PLAYER_HEIGHT = 64.dp
private val CORNER_MINI_WIDTH = 400.dp
private val CORNER_MINI_MIN_WINDOW = 600.dp
const val PLAYER_HOST_OVERLAY_TAG = "player_host_overlay"

@Composable
fun PlayerHost(
    controller: PlayerHostController,
    bottomBarHeightDp: Float,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    mediaController: MediaController?,
    onOpenChannel: (channelUrl: String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenLinkedAccounts: () -> Unit,
    onClosePlayback: () -> Unit,
    modifier: Modifier = Modifier,
    reserveNavigationBarInset: Boolean = true,
    accessibleControlsEnabled: Boolean = false,
    onTransitionProgressChange: (Float) -> Unit = {},
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val isInPip by rememberIsInPipMode()
    val accessibleControls = rememberAccessiblePlayerControls(accessibleControlsEnabled)
    val hapticFeedback = LocalHapticFeedback.current
    val openOrigin = LocalVideoOpenOrigin.current
    val opening = remember { PlayerOpening() }
    val pictureOwner = rememberPictureOwner(mediaController)
    val openingTravel = Motion.ample<Float>()
    val openingFade = Motion.fade<Float>()
    var hostOrigin by remember { mutableStateOf(Offset.Zero) }
    val topInsetPx = with(density) { WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding().toPx() }
    val layoutProgress = remember { mutableFloatStateOf(0f) }
    val shownUrl by rememberUpdatedState(state.videoUrl)
    LaunchedEffect(opening) {
        snapshotFlow {
            if (shownUrl == null) 1f else maxOf(layoutProgress.floatValue, 1f - opening.cover(shownUrl))
        }.collect { onTransitionProgressChange(it) }
    }
    LaunchedEffect(state.videoUrl) {
        val url = state.videoUrl
        if (url == null || controller.state.value.target != PlayerHostTarget.Expanded) {
            opening.settle(url)
        } else {
            opening.open(url, openOrigin.take(), openingTravel, openingFade)
        }
    }
    val activity = LocalActivity.current
    val configuration = LocalConfiguration.current
    val orientation = when (configuration.orientation) {
        Configuration.ORIENTATION_PORTRAIT -> DeviceOrientation.Portrait
        Configuration.ORIENTATION_LANDSCAPE -> DeviceOrientation.Landscape
        else -> DeviceOrientation.Other
    }
    var fullscreenOrientationState by rememberSaveable(
        stateSaver = FullscreenOrientationState.Saver,
    ) { mutableStateOf(FullscreenOrientationState()) }

    val navigationBarsBottom = if (reserveNavigationBarInset) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize().onGloballyPositioned { hostOrigin = it.positionInWindow() }) {
        val viewport = Rect(0f, topInsetPx, constraints.maxWidth.toFloat(), topInsetPx + constraints.maxWidth * 9f / 16f)
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val miniHeightPx = with(density) { MINI_PLAYER_HEIGHT.toPx() }
        val bottomBarPx = with(density) { bottomBarHeightDp.dp.toPx() }
        val gestureBarPx = with(density) { navigationBarsBottom.toPx() }
        val corner = if (minOf(maxWidth, maxHeight) >= CORNER_MINI_MIN_WINDOW) {
            with(density) {
                MiniCorner(constraints.maxWidth, CORNER_MINI_WIDTH.roundToPx(), Space.lg.roundToPx(), Space.md.toPx())
            }
        } else {
            null
        }
        val miniAnchorPx = (
            containerHeightPx - miniHeightPx - bottomBarPx - gestureBarPx - (corner?.edgePx ?: 0)
        ).coerceAtLeast(0f)
        val hasFullscreenMedia = state.videoUrl != null &&
            state.target == PlayerHostTarget.Expanded &&
            !isInPip
        val allowsRotationFullscreen = hasFullscreenMedia &&
            allowsRotationFullscreen(configuration.smallestScreenWidthDp)
        val requestFullscreen: (Boolean) -> Unit = { requested ->
            val transition = fullscreenOrientationState.onUserRequest(
                fullscreen = requested,
                orientation = orientation,
                isTablet = isTabletScreen(configuration.smallestScreenWidthDp),
            )
            fullscreenOrientationState = transition.state
            transition.fullscreenRequest?.let(onFullscreenChange)
        }

        var tallVideo by remember(state.videoUrl) { mutableStateOf(false) }
        val shownFullscreen = rememberFullscreenAfterTurn(
            isFullscreen = isFullscreen,
            orientation = orientation,
            orientationState = fullscreenOrientationState,
            windowCanTurn = activity?.isInMultiWindowMode != true && !tallVideo,
        )
        PlayerFullscreenEffect(
            activity = activity,
            isFullscreen = isFullscreen,
            locksLandscape = fullscreenOrientationState.locksLandscape,
            restoresPortraitOnExit = fullscreenOrientationState.restoresPortraitOnExit,
            immersive = shownFullscreen,
            uprightFullscreen = tallVideo,
        )

        LaunchedEffect(orientation, hasFullscreenMedia, allowsRotationFullscreen, isFullscreen) {
            val transition = fullscreenOrientationState.onEnvironmentChanged(
                orientation = orientation,
                hasFullscreenMedia = hasFullscreenMedia,
                allowsRotationFullscreen = allowsRotationFullscreen,
                isFullscreen = isFullscreen,
            )
            fullscreenOrientationState = transition.state
            transition.fullscreenRequest?.let(onFullscreenChange)
        }

        LaunchedEffect(state.playbackClearRequestStamp, mediaController) {
            val requestStamp = state.playbackClearRequestStamp ?: return@LaunchedEffect
            val player = mediaController ?: return@LaunchedEffect
            player.stop()
            player.clearMediaItems()
            controller.acknowledgePlaybackClear(requestStamp)
        }
        LaunchedEffect(state.videoUrl, mediaController) {
            val player = mediaController ?: return@LaunchedEffect
            if (player.isPlaying && leavesPlayingVideo(state.videoUrl, player.currentMediaItem?.mediaId)) {
                player.pause()
            }
        }
        LaunchedEffect(state.target, isFullscreen) {
            if (state.target != PlayerHostTarget.Expanded && isFullscreen) {
                requestFullscreen(false)
            }
        }
        LaunchedEffect(isInPip, isFullscreen) {
            if (isInPip && isFullscreen) {
                requestFullscreen(false)
            }
        }
        // The picture-in-picture window is too short for the mini and expanded anchors to differ, so the motion layout
        // could settle on either; the window must hold the expanded player alone, never the app around a mini player.
        LaunchedEffect(isInPip) {
            if (isInPip && state.videoUrl != null && state.target == PlayerHostTarget.Mini) {
                controller.expand()
            }
        }

        content()

        val hasVideo = state.videoUrl != null && state.target != PlayerHostTarget.Embedded
        // A video that could not load has nothing to keep in the bar: leaving its page closes it.
        var failed by remember(state.videoUrl) { mutableStateOf(false) }
        val leavePage = { if (failed) onClosePlayback() else controller.collapseExpanded() }

        PlayerKeyboardShortcuts(
            player = mediaController,
            enabled = hasVideo && state.target == PlayerHostTarget.Expanded && !isInPip,
            isFullscreen = isFullscreen,
            onFullscreenChange = requestFullscreen,
        )
        if (hasVideo) {
            Box(Modifier.fillMaxSize().dimmedBehindEntrance(opening, state.videoUrl))
            PlayerHostMotionLayout(
                modifier = Modifier
                    .playerEntrance(opening, state.videoUrl, viewport, with(density) { 64.dp.toPx() })
                    .takesKeyboardFocus(state.target == PlayerHostTarget.Expanded),
                backEnabled = state.target == PlayerHostTarget.Expanded && !isFullscreen && !isInPip,
                onBack = leavePage,
                target = state.target,
                requestStamp = state.requestStamp,
                miniAnchorPx = miniAnchorPx,
                containerHeightPx = containerHeightPx,
                miniHeightPx = miniHeightPx,
                corner = corner,
                dragEnabled = !isInPip && !accessibleControls && !isFullscreen,
                miniContentEnabled = !isInPip,
                onTargetSettled = { target ->
                    if (!isInPip) when (target) {
                        PlayerHostTarget.Expanded -> {
                            if (controller.state.value.target != target) controller.expand()
                        }
                        PlayerHostTarget.Mini -> {
                            if (isFullscreen) requestFullscreen(false)
                            when {
                                failed -> onClosePlayback()
                                controller.state.value.target != target -> controller.minimize()
                            }
                        }
                        else -> Unit
                    }
                },
                onProgressChange = { layoutProgress.floatValue = it },
                onDragAnchorCrossed = {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.GestureThresholdActivate,
                    )
                },
                onDragSettled = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                miniContent = {
                    MiniPlayerRuntime(
                        controller = mediaController,
                        onExpand = { controller.expand() },
                        onSendToBackground = { activity?.moveTaskToBack(false) },
                        onClose = onClosePlayback,
                    )
                },
                expandedContent = { transitionProgress ->
                    CompositionLocalProvider(LocalPlayerOpening provides opening, LocalPictureOwner provides pictureOwner) {
                    PlayerRouteScreen(
                        isFullscreen = shownFullscreen,
                        hostTransitionProgress = transitionProgress,
                        onFullscreenChange = requestFullscreen,
                        onNavigateBack = leavePage,
                        onFailedChange = { failed = it },
                        onTallVideoChange = { tallVideo = it },
                        onOpenAccounts = {
                            controller.minimize()
                            onOpenAccounts()
                        },
                        onOpenLinkedAccounts = {
                            controller.minimize()
                            onOpenLinkedAccounts()
                        },
                        onPlayVideo = { url -> controller.openVideo(url) },
                        onAutoplayVideo = { url -> controller.continueWithVideo(url) },
                        onOpenChannel = { url ->
                            controller.minimize()
                            onOpenChannel(url)
                        },
                        onOpenPlaylist = { url ->
                            controller.minimize()
                            onOpenPlaylist(url)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    }
                },
            )
            PlayerOpeningFlight(opening, state.videoUrl, viewport) { hostOrigin }

            BackHandler(enabled = isFullscreen) { requestFullscreen(false) }
        }
    }
}
