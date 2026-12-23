package dev.typetype.android.feature.player

import dev.typetype.android.feature.player.components.rememberAmbientGlow
import dev.typetype.android.feature.player.components.ambientGlow
import dev.typetype.android.feature.player.components.PlayerAmbience
import dev.typetype.android.feature.player.components.LocalPlayerAmbience
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.composed
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.typetype.android.feature.player.host.isTabletScreen

internal const val PLAYER_SINGLE_COLUMN_LAYOUT_TAG = "player_single_column_layout"
internal const val PLAYER_TWO_PANE_LAYOUT_TAG = "player_two_pane_layout"

internal enum class PlayerContentLayoutMode {
    Fullscreen,
    SingleColumn,
    TwoPane,
}

// The device class, not the height left by the system bars: on an 8.7-inch tablet in landscape the status bar, the
// bottom bar and the taskbar left under 480 dp, and the single column showed a video taller than the screen.
internal fun playerContentLayoutMode(
    widthDp: Float,
    heightDp: Float,
    smallestScreenWidthDp: Int,
    isFullscreen: Boolean,
    isInPip: Boolean = false,
): PlayerContentLayoutMode = when {
    isFullscreen || isInPip -> PlayerContentLayoutMode.Fullscreen
    widthDp > heightDp &&
        widthDp >= TWO_PANE_MIN_WIDTH_DP &&
        isTabletScreen(smallestScreenWidthDp) ->
        PlayerContentLayoutMode.TwoPane
    else -> PlayerContentLayoutMode.SingleColumn
}

@Composable
fun PlayerContentLayout(
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    isInPip: Boolean = false,
    smallestScreenWidthDp: Int = LocalConfiguration.current.smallestScreenWidthDp,
    hostTransitionProgress: () -> Float = { 0f },
    viewport: @Composable (Modifier) -> Unit,
    details: @Composable (Modifier) -> Unit,
    recommendations: @Composable (Modifier) -> Unit = {},
    docked: (@Composable (Modifier) -> Unit)? = null,
) {
    val currentViewport by rememberUpdatedState(viewport)
    val retainedViewport = remember {
        movableContentOf<Modifier> { viewportModifier ->
            currentViewport(viewportModifier)
        }
    }
    val density = LocalDensity.current
    val miniWidthPx = with(density) { MINI_VIDEO_WIDTH.toPx() }
    val miniHeightPx = with(density) { MINI_VIDEO_HEIGHT.toPx() }
    val miniStartPx = with(density) { MINI_VIDEO_START.toPx() }
    val miniTopPx = with(density) { MINI_VIDEO_TOP.toPx() }
    val detailsHidden by remember(hostTransitionProgress) {
        derivedStateOf { hostTransitionProgress() >= 0.99f }
    }
    val ambience = remember { PlayerAmbience() }
    val glow by rememberAmbientGlow(ambience)
    val glowStrength = { 1f - hostTransitionProgress() }
    CompositionLocalProvider(LocalPlayerAmbience provides ambience) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val availableWidthPx = with(density) { maxWidth.toPx() }
            val singleColumnDetailsTravelPx = miniTopPx + miniHeightPx -
                availableWidthPx / VIDEO_ASPECT_RATIO
            val twoPaneVideoWidthPx = availableWidthPx * PLAYER_PANE_WEIGHT /
                (PLAYER_PANE_WEIGHT + DETAILS_PANE_WEIGHT)
            val twoPaneDetailsTravelPx = miniTopPx + miniHeightPx -
                twoPaneVideoWidthPx / VIDEO_ASPECT_RATIO
            when (playerContentLayoutMode(maxWidth.value, maxHeight.value, smallestScreenWidthDp, isFullscreen, isInPip)) {
                PlayerContentLayoutMode.Fullscreen -> retainedViewport(
                    Modifier
                        .playerViewportTransition(
                            progress = hostTransitionProgress,
                            miniWidthPx = miniWidthPx,
                            miniHeightPx = miniHeightPx,
                            miniStartPx = miniStartPx,
                            miniTopPx = miniTopPx,
                        )
                        .fillMaxSize(),
                )
                PlayerContentLayoutMode.SingleColumn -> if (docked != null) {
                    // A live chat fills what the video and the details leave, so the column does not scroll.
                    Column(modifier = Modifier.fillMaxSize().testTag(PLAYER_SINGLE_COLUMN_LAYOUT_TAG)) {
                        retainedViewport(
                            Modifier
                                .playerViewportTransition(
                                    progress = hostTransitionProgress,
                                    miniWidthPx = miniWidthPx,
                                    miniHeightPx = miniHeightPx,
                                    miniStartPx = miniStartPx,
                                    miniTopPx = miniTopPx,
                                )
                                .fillMaxWidth()
                                .aspectRatio(VIDEO_ASPECT_RATIO)
                                .testTag(PLAYER_VIEWPORT_TAG),
                        )
                        val hidden = if (detailsHidden) Modifier.clearAndSetSemantics { } else Modifier
                        details(
                            Modifier.fillMaxWidth()
                                .playerDetailsTransition(hostTransitionProgress, singleColumnDetailsTravelPx)
                                .then(hidden)
                                .ambientGlow({ glow }, glowStrength),
                        )
                        docked(
                            Modifier.weight(1f).fillMaxWidth()
                                .playerDetailsTransition(hostTransitionProgress, singleColumnDetailsTravelPx)
                                .then(hidden),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize().testTag(PLAYER_SINGLE_COLUMN_LAYOUT_TAG)) {
                        retainedViewport(
                            Modifier
                                .playerViewportTransition(
                                    progress = hostTransitionProgress,
                                    miniWidthPx = miniWidthPx,
                                    miniHeightPx = miniHeightPx,
                                    miniStartPx = miniStartPx,
                                    miniTopPx = miniTopPx,
                                )
                                .fillMaxWidth()
                                .aspectRatio(VIDEO_ASPECT_RATIO)
                                .testTag(PLAYER_VIEWPORT_TAG),
                        )
                        // The video stays: what is under it scrolls on its own, so one reads on while watching.
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .playerDetailsTransition(hostTransitionProgress, singleColumnDetailsTravelPx)
                                .then(if (detailsHidden) Modifier.clearAndSetSemantics { } else Modifier)
                                .ambientGlow({ glow }, glowStrength)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            details(Modifier.fillMaxWidth())
                            recommendations(Modifier.fillMaxWidth())
                        }
                    }
                }
                PlayerContentLayoutMode.TwoPane -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(PLAYER_TWO_PANE_LAYOUT_TAG),
                    ) {
                        Column(modifier = Modifier.weight(PLAYER_PANE_WEIGHT).fillMaxHeight()) {
                            retainedViewport(
                                Modifier
                                    .playerViewportTransition(
                                        progress = hostTransitionProgress,
                                        miniWidthPx = miniWidthPx,
                                        miniHeightPx = miniHeightPx,
                                        miniStartPx = miniStartPx,
                                        miniTopPx = miniTopPx,
                                    )
                                    .fillMaxWidth()
                                    .aspectRatio(VIDEO_ASPECT_RATIO)
                                    .testTag(PLAYER_VIEWPORT_TAG),
                            )
                            details(
                                Modifier.weight(1f).fillMaxWidth()
                                    .playerDetailsTransition(
                                        progress = hostTransitionProgress,
                                        verticalTravelPx = twoPaneDetailsTravelPx,
                                    )
                                    .then(if (detailsHidden) Modifier.clearAndSetSemantics { } else Modifier)
                                    .ambientGlow({ glow }, glowStrength)
                                    .verticalScroll(rememberScrollState()),
                            )
                        }
                        val sidePane = Modifier
                            .weight(DETAILS_PANE_WEIGHT)
                            .fillMaxHeight()
                            .playerDetailsTransition(hostTransitionProgress)
                            .then(if (detailsHidden) Modifier.clearAndSetSemantics { } else Modifier)
                        if (docked != null) {
                            docked(sidePane)
                        } else {
                            recommendations(sidePane.verticalScroll(rememberScrollState()))
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.playerViewportTransition(
    progress: () -> Float,
    miniWidthPx: Float,
    miniHeightPx: Float,
    miniStartPx: Float,
    miniTopPx: Float,
): Modifier = graphicsLayer {
    val fraction = progress().coerceIn(0f, 1f)
    val targetScaleX = miniWidthPx / size.width.coerceAtLeast(1f)
    val targetScaleY = miniHeightPx / size.height.coerceAtLeast(1f)
    scaleX = 1f + (targetScaleX - 1f) * fraction
    scaleY = 1f + (targetScaleY - 1f) * fraction
    translationX = miniStartPx * fraction
    translationY = miniTopPx * fraction
    transformOrigin = TransformOrigin(0f, 0f)
    this.shape = RoundedCornerShape(MINI_VIDEO_CORNER * fraction)
    clip = fraction > 0f
}

private fun Modifier.playerDetailsTransition(
    progress: () -> Float,
    verticalTravelPx: Float = 0f,
): Modifier = graphicsLayer {
    val fraction = progress().coerceIn(0f, 1f)
    translationY = verticalTravelPx * fraction
    alpha = 1f - fraction
}

private const val VIDEO_ASPECT_RATIO = 16f / 9f
private const val TWO_PANE_MIN_WIDTH_DP = 840f
private const val PLAYER_PANE_WEIGHT = 1.45f
private const val DETAILS_PANE_WEIGHT = 1f
private val MINI_VIDEO_WIDTH = 80.dp
private val MINI_VIDEO_HEIGHT = 45.dp
private val MINI_VIDEO_START = 8.dp
private val MINI_VIDEO_TOP = 9.dp
private val MINI_VIDEO_CORNER = 6.dp
const val PLAYER_VIEWPORT_TAG = "player_viewport"
