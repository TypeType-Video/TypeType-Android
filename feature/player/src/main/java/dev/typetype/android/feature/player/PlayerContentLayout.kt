package dev.typetype.android.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.util.windowHeightDp
import dev.typetype.android.feature.player.components.LocalPlayerAmbience
import dev.typetype.android.feature.player.components.PlayerAmbience
import dev.typetype.android.feature.player.components.ambientGlow
import dev.typetype.android.feature.player.components.rememberAmbientGlow
import dev.typetype.android.feature.player.host.isTabletScreen
import dev.typetype.android.feature.player.twitch.LocalTwitchPlayerChrome
import dev.typetype.android.feature.player.twitch.TwitchPlayerChrome
import kotlin.math.abs
import kotlin.math.roundToInt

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
    videoAspectRatio: Float = VIDEO_ASPECT_RATIO,
    viewport: @Composable (Modifier) -> Unit,
    details: @Composable (Modifier) -> Unit,
    recommendations: @Composable (Modifier) -> Unit = {},
    docked: (@Composable (Modifier) -> Unit)? = null,
    twitch: TwitchPlayerChrome? = null,
) {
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
    // The share of a tall video is counted on the height left between the system bars, as before the window size was read.
    val bars = WindowInsets.systemBars.asPaddingValues()
    val screenHeightDp = windowHeightDp() - (bars.calculateTopPadding() + bars.calculateBottomPadding()).value
    val growth = Motion.natural<Float>()
    // The place of the video starts wide, as the loading page shows it, and grows once a tall video is known.
    val placeAspect = remember { Animatable(VIDEO_ASPECT_RATIO) }
    CompositionLocalProvider(LocalPlayerAmbience provides ambience) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val asked = playerContentLayoutMode(
                widthDp = maxWidth.value,
                heightDp = maxHeight.value,
                smallestScreenWidthDp = smallestScreenWidthDp,
                isFullscreen = isFullscreen,
                isInPip = isInPip,
            )
            // Upright fullscreen of a tall video turns nothing, so no system rotation softens the change: the place
            // of the video grows to the window first, and shrinks back from it on the way out.
            val windowAspect = rememberUpdatedState(maxWidth.value / maxHeight.value)
            // Not in the floating window: it already has the shape of the video, and growing into it first showed
            // the whole page in miniature for seconds.
            val uprightFullscreen = asked == PlayerContentLayoutMode.Fullscreen && !isInPip &&
                videoAspectRatio < 1f && maxHeight > maxWidth
            val filled by remember {
                derivedStateOf { abs(placeAspect.value - windowAspect.value) < FILLED_TOLERANCE }
            }
            val mode = if (uprightFullscreen && !filled) PlayerContentLayoutMode.SingleColumn else asked
            val viewportTag = when (mode) {
                PlayerContentLayoutMode.Fullscreen -> Modifier
                else -> Modifier.testTag(PLAYER_VIEWPORT_TAG)
            }
            val beside = docked.takeIf {
                twitch?.chatShown == true && mode == PlayerContentLayoutMode.Fullscreen && !isInPip && maxWidth > maxHeight
            }
            val chatWidthPx = if (beside == null) 0 else with(density) { (maxWidth * CHAT_WIDTH_SHARE).coerceIn(CHAT_MIN_WIDTH, CHAT_MAX_WIDTH).roundToPx() }
            val videoWidthPx = with(density) { maxWidth.toPx() } * mode.videoWidthFraction()
            // A video narrower than 16:9 gets a place of its own shape on a phone: in a wide place a 4:3 film kept
            // black sides and a tall video was a thin strip. Its height is capped so that what comes next still shows
            // on a small phone.
            val ownShape = videoAspectRatio < VIDEO_ASPECT_RATIO - SHAPE_TOLERANCE &&
                mode != PlayerContentLayoutMode.TwoPane
            val targetAspect = if (uprightFullscreen) {
                windowAspect.value
            } else if (ownShape) {
                maxOf(videoAspectRatio, maxWidth.value / (screenHeightDp * TALL_VIDEO_SCREEN_SHARE))
            } else {
                VIDEO_ASPECT_RATIO
            }
            LaunchedEffect(targetAspect) { placeAspect.animateTo(targetAspect, growth) }
            val hidden = if (detailsHidden) Modifier.clearAndSetSemantics { } else Modifier
            val underVideo = Modifier
                .playerDetailsTransition(hostTransitionProgress) {
                    miniTopPx + miniHeightPx - videoWidthPx / placeAspect.value
                }
                .then(hidden)
            val shrinking = remember(hostTransitionProgress) { derivedStateOf { hostTransitionProgress() > 0f } }
            // The video is always the first child of this one layout, so a change of mode only measures it again.
            // Moved between containers, its view left the window, lost its surface and showed black until the next
            // decoded frame: a flash in every passage to and from fullscreen.
            Layout(
                modifier = Modifier.fillMaxSize().layoutTag(mode),
                measurePolicy = remember(mode, chatWidthPx) {
                    PlayerContentMeasurePolicy(mode, chatWidthPx, { shrinking.value }) { placeAspect.value }
                },
                content = {
                    CompositionLocalProvider(LocalTwitchPlayerChrome provides twitch) {
                        viewport(
                            Modifier
                                .playerViewportTransition(
                                    progress = hostTransitionProgress,
                                    miniWidthPx = miniWidthPx,
                                    miniHeightPx = miniHeightPx,
                                    miniStartPx = miniStartPx,
                                    miniTopPx = miniTopPx,
                                )
                                .then(viewportTag),
                        )
                    }
                    when (mode) {
                        PlayerContentLayoutMode.Fullscreen -> beside?.let { chat ->
                            Box(Modifier.background(MaterialTheme.colorScheme.background), propagateMinConstraints = true) {
                                chat(Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End)))
                            }
                        }
                        PlayerContentLayoutMode.SingleColumn -> if (docked != null) {
                            // A live chat fills what the video and the details leave, so the column does not scroll.
                            Column {
                                details(Modifier.fillMaxWidth().then(underVideo).ambientGlow({ glow }, glowStrength))
                                docked(Modifier.weight(1f).fillMaxWidth().then(underVideo))
                            }
                        } else {
                            // The video stays: what is under it scrolls on its own, so one reads on while watching.
                            Column(
                                modifier = underVideo
                                    .ambientGlow({ glow }, glowStrength)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                details(Modifier.fillMaxWidth())
                                recommendations(Modifier.fillMaxWidth())
                            }
                        }
                        PlayerContentLayoutMode.TwoPane -> {
                            Box(
                                modifier = underVideo.ambientGlow({ glow }, glowStrength),
                                propagateMinConstraints = true,
                            ) {
                                // At its own height: stretched to the pane, one line stood in the middle of it.
                                details(Modifier.wrapContentHeight(Alignment.Top).verticalScroll(rememberScrollState()))
                            }
                            Box(
                                modifier = Modifier.playerDetailsTransition(hostTransitionProgress).then(hidden),
                                propagateMinConstraints = true,
                            ) {
                                if (docked != null) {
                                    docked(Modifier)
                                } else {
                                    recommendations(Modifier.verticalScroll(rememberScrollState()))
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

private fun PlayerContentLayoutMode.videoWidthFraction(): Float = when (this) {
    PlayerContentLayoutMode.TwoPane -> PLAYER_PANE_WEIGHT / (PLAYER_PANE_WEIGHT + DETAILS_PANE_WEIGHT)
    else -> 1f
}

private fun Modifier.layoutTag(mode: PlayerContentLayoutMode): Modifier = when (mode) {
    PlayerContentLayoutMode.Fullscreen -> this
    PlayerContentLayoutMode.SingleColumn -> testTag(PLAYER_SINGLE_COLUMN_LAYOUT_TAG)
    PlayerContentLayoutMode.TwoPane -> testTag(PLAYER_TWO_PANE_LAYOUT_TAG)
}

// Children in order: the video, what sits under it, and in two panes what sits beside it.
private class PlayerContentMeasurePolicy(
    private val mode: PlayerContentLayoutMode,
    private val chatWidth: Int,
    private val shrinking: () -> Boolean,
    private val placeAspect: () -> Float,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val paneWidth = (width * mode.videoWidthFraction()).roundToInt()
        val aspect = if (mode == PlayerContentLayoutMode.SingleColumn) placeAspect() else VIDEO_ASPECT_RATIO
        val paneVideoHeight = (paneWidth / aspect).roundToInt()
        // The host shrinks to the height of the mini bar: the video keeps its size there and is only scaled on screen.
        // Measured again at each step, its surface was resized on every frame of the gesture.
        val videoSize = when {
            mode == PlayerContentLayoutMode.Fullscreen -> IntSize(width - chatWidth, height)
            paneVideoHeight <= height || shrinking() -> IntSize(paneWidth, paneVideoHeight)
            else -> IntSize((height * aspect).roundToInt(), height)
        }
        val video = measurables[0].measure(Constraints.fixed(videoSize.width, videoSize.height))
        if (mode == PlayerContentLayoutMode.Fullscreen) {
            val chat = measurables.getOrNull(1)?.measure(Constraints.fixed(chatWidth, height))
            return layout(width, height) {
                video.placeRelative(0, 0)
                chat?.placeRelative(videoSize.width, 0)
            }
        }
        val under = measurables.getOrNull(1)?.measure(Constraints.fixed(paneWidth, (height - videoSize.height).coerceAtLeast(0)))
        val beside = measurables.getOrNull(2)?.measure(Constraints.fixed(width - paneWidth, height))
        return layout(width, height) {
            video.placeRelative(0, 0)
            under?.placeRelative(0, videoSize.height)
            beside?.placeRelative(paneWidth, 0)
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
    // One scale for both sides, so a place that is not 16:9 lands whole and centred in the slot of the bar.
    val targetScale = minOf(miniWidthPx / size.width.coerceAtLeast(1f), miniHeightPx / size.height.coerceAtLeast(1f))
    scaleX = 1f + (targetScale - 1f) * fraction
    scaleY = scaleX
    translationX = (miniStartPx + (miniWidthPx - size.width * targetScale) / 2f) * fraction
    translationY = (miniTopPx + (miniHeightPx - size.height * targetScale) / 2f) * fraction
    transformOrigin = TransformOrigin(0f, 0f)
    this.shape = RoundedCornerShape(MINI_VIDEO_CORNER * fraction)
    clip = fraction > 0f
}

private fun Modifier.playerDetailsTransition(
    progress: () -> Float,
    verticalTravelPx: () -> Float = { 0f },
): Modifier = graphicsLayer {
    val fraction = progress().coerceIn(0f, 1f)
    translationY = verticalTravelPx() * fraction
    alpha = 1f - fraction
}

private const val VIDEO_ASPECT_RATIO = 16f / 9f
private const val TALL_VIDEO_SCREEN_SHARE = 0.42f
private const val FILLED_TOLERANCE = 0.005f
private const val SHAPE_TOLERANCE = 0.02f
private const val CHAT_WIDTH_SHARE = 0.34f
private val CHAT_MIN_WIDTH = 240.dp
private val CHAT_MAX_WIDTH = 380.dp
private const val TWO_PANE_MIN_WIDTH_DP = 840f
private const val PLAYER_PANE_WEIGHT = 1.45f
private const val DETAILS_PANE_WEIGHT = 1f
private val MINI_VIDEO_WIDTH = 80.dp
private val MINI_VIDEO_HEIGHT = 45.dp
private val MINI_VIDEO_START = 8.dp
private val MINI_VIDEO_TOP = 9.dp
private val MINI_VIDEO_CORNER = 6.dp
const val PLAYER_VIEWPORT_TAG = "player_viewport"
