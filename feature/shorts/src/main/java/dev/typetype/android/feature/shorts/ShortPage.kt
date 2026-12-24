package dev.typetype.android.feature.shorts

import android.annotation.SuppressLint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.components.VideoMenuAction
import dev.typetype.android.core.ui.components.VideoMenuItemState
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.player.ShortsPlaybackProgress
import dev.typetype.android.feature.player.components.LocalMediaController
import dev.typetype.android.feature.player.components.rememberCurrentMediaId
import kotlin.math.absoluteValue

internal fun shortsOverlayAlpha(pageOffset: Float): Float =
    1f - pageOffset.coerceIn(0f, 1f) * 0.62f

internal fun shortsOverlayTranslationY(pageOffset: Float): Float =
    pageOffset.coerceIn(0f, 1f) * 24f

@SuppressLint("ModifierParameter")
@Composable
internal fun ShortPage(
    video: Video,
    isActive: Boolean,
    showActions: () -> Boolean,
    embeddedPlaybackEnabled: Boolean,
    enhanceBranding: Boolean,
    overlayMotion: Modifier,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    menuItemState: VideoMenuItemState,
    stats: ShortsVideoStats,
    onMenuAction: (VideoMenuAction) -> Unit,
    onShowComments: (() -> Unit)?,
    onCopyTitle: (String) -> Unit,
    isSubscribed: Boolean,
    subscriptionInFlight: Boolean,
    onToggleSubscription: () -> Unit,
    commentsOpen: Boolean = false,
    embeddedPlayback: @Composable (onDoubleTap: (Offset) -> Unit) -> Unit,
) {
    val mediaController = LocalMediaController.current
    val serverBaseUrl = LocalServerBaseUrl.current
    val hapticFeedback = LocalHapticFeedback.current
    val currentMediaId = rememberCurrentMediaId(mediaController)
    val branding = rememberVideoBranding(
        sourceUrl = video.url,
        title = video.title,
        thumbnailUrl = video.thumbnailUrl,
        durationSeconds = video.durationSeconds,
        loadEnhancements = enhanceBranding,
    )
    // The bottom strip belongs to the system when it is driven by gestures: a finger sliding along it there is taken
    // for "switch app" and never reaches the bar. Everything sits just above that strip.
    val systemStrip = WindowInsets.mandatorySystemGestures.asPaddingValues().calculateBottomPadding()
    var scrubbing by remember(video.id) { mutableStateOf(false) }
    val bursts = remember(video.id) { ShortsLikeBursts() }
    // As on the web, the words step aside in 120 ms while the bar is dragged: the picture is what is being searched.
    val infoAlpha by animateFloatAsState(if (scrubbing) 0f else 1f, tween(120, easing = LinearEasing), label = "info")
    val aside by rememberStepAside(commentsOpen && isActive)
    Box(
        modifier = Modifier.fillMaxSize()
            .pointerInput(video.id, video.uploaderUrl) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    var horizontalDrag = 0f
                    var verticalDrag = 0f
                    do {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id } ?: break
                        val delta = change.positionChange()
                        horizontalDrag += delta.x
                        verticalDrag += delta.y
                    } while (change.pressed)
                    if (
                        horizontalDrag <= -SHORTS_CHANNEL_SWIPE_THRESHOLD_PX &&
                        horizontalDrag.absoluteValue > verticalDrag.absoluteValue
                    ) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenChannel(video.uploaderUrl)
                    }
                }
            },
    ) {
        Box(Modifier.fillMaxSize().steppedAside { aside }) {
            AsyncImage(
                model = buildImageUrl(serverBaseUrl, branding.thumbnailUrl),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isActive) {
                // Two taps like, never unlike: a second pair on a liked Short only throws another thumb.
                embeddedPlayback { point ->
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    bursts.throwAt(point)
                    if (!menuItemState.isLiked) onMenuAction(VideoMenuAction.ToggleLike)
                }
            }
        }
        if (!isActive && !embeddedPlaybackEnabled) {
            FilledIconButton(
                onClick = { onPlayVideo(video.url) },
                modifier = Modifier.align(Alignment.Center).size(68.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.shorts_play, branding.title),
                    modifier = Modifier.size(38.dp),
                )
            }
        }
        ShortsInfoOverlay(
            video = video,
            title = branding.title,
            stats = stats,
            onOpenChannel = { onOpenChannel(video.uploaderUrl) },
            onCopyTitle = onCopyTitle,
            bottomInset = systemStrip,
            modifier = Modifier.align(Alignment.BottomStart).then(overlayMotion).graphicsLayer { alpha *= infoAlpha * (1f - aside) },
        )
        ShortsLikeBurstLayer(bursts)
        // Above the words and their veil, so the veil does not dim the actions.
        WhenShown(showActions) {
            ShortsActionRail(
                video = video,
                state = menuItemState,
                likeCount = stats.likeCount,
                isSubscribed = isSubscribed,
                subscriptionInFlight = subscriptionInFlight,
                onOpenChannel = { onOpenChannel(video.uploaderUrl) },
                onToggleSubscription = onToggleSubscription,
                onOpenPlayer = { onPlayVideo(video.url) },
                onAction = onMenuAction,
                onShowComments = onShowComments,
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = Space.sm, bottom = RAIL_ABOVE_THE_BAR + systemStrip)
                    .then(overlayMotion)
                    .graphicsLayer { alpha *= 1f - aside },
            )
        }
        if (isActive && mediaController != null && currentMediaId == video.url && aside == 0f) {
            ShortsPlaybackProgress(
                player = mediaController,
                fallbackDurationMs = video.durationSeconds * 1_000L,
                onScrubbingChanged = { scrubbing = it },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = systemStrip),
            )
        }
    }
}

/** Its own scope, so that showing the actions mid-swipe composes them and nothing else of the page. */
@Composable
private fun WhenShown(shown: () -> Boolean, content: @Composable () -> Unit) {
    if (shown()) content()
}

private const val SHORTS_CHANNEL_SWIPE_THRESHOLD_PX = 96f
private val RAIL_ABOVE_THE_BAR = 44.dp
