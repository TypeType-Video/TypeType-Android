package dev.typetype.android.feature.player.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import dev.typetype.android.domain.stream.SponsorBlockSegment

private val TRACK_HEIGHT = 3.dp
private val COMPACT_TRACK_HEIGHT = 2.dp
private val THUMB_WIDTH = 14.dp
private val COMPACT_THUMB_WIDTH = 10.dp
private val SCRUBBING_TRACK_HEIGHT = 6.dp
private val SCRUBBING_THUMB_SIZE = 22.dp
private val ICON_SIZE = 24.dp
private val COMPACT_ICON_SIZE = 18.dp
private val CHAPTER_GAP = 3.dp
private val SEGMENT_STRIPE = 2.dp
private val SCRUBBING_ICON_SIZE = 30.dp

@Composable
internal fun TimelineTrack(
    positionMs: Long,
    durationMs: Long,
    segments: List<SponsorBlockSegment>,
    compact: Boolean,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    expanded: Boolean = false,
    interactive: Boolean = true,
    chapterStartsMs: List<Long> = emptyList(),
    onScrub: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    onScrubCancelled: () -> Unit,
    accessibilityLabel: String,
    accessibilityStateDescription: String,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = Color.White.copy(alpha = 0.3f)
    val timelineModifier = if (interactive) {
        modifier
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = accessibilityStateDescription
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = positionMs.toFloat(),
                    range = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                )
                setProgress { target ->
                    val targetMs = target.toLong().coerceIn(0L, durationMs.coerceAtLeast(0L))
                    onScrub(targetMs)
                    onScrubFinished(targetMs)
                    true
                }
            }
            // The bar reaches both edges of the screen: without this, grabbing its ends reads as the system back swipe.
            .systemGestureExclusion()
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val targetMs = offset.x.toPositionMs(size.width.toFloat(), durationMs)
                    onScrub(targetMs)
                    onScrubFinished(targetMs)
                }
            }
            .pointerInput(durationMs) {
                var lastTargetMs = positionMs
                var held = false
                try {
                    detectDragGestures(
                        onDragStart = { offset ->
                            held = true
                            lastTargetMs = offset.x.toPositionMs(size.width.toFloat(), durationMs)
                            onScrub(lastTargetMs)
                        },
                        onDrag = { change, _ ->
                            lastTargetMs = change.position.x.toPositionMs(size.width.toFloat(), durationMs)
                            onScrub(lastTargetMs)
                        },
                        onDragEnd = {
                            held = false
                            onScrubFinished(lastTargetMs)
                        },
                        onDragCancel = {
                            held = false
                            onScrubCancelled()
                        },
                    )
                } finally {
                    // A drag cut short without a word (the duration arriving mid-drag restarts this block) must not
                    // leave the bar held at the finger's last place.
                    if (held) onScrubCancelled()
                }
            }
    } else {
        modifier
    }
    val thumbIcon = LocalSeekbarThumbIcon.current
    BoxWithConstraints(
        modifier = timelineModifier,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val targetTrackHeight = when {
                expanded -> if (emphasized) 10.dp else 6.dp
                emphasized -> SCRUBBING_TRACK_HEIGHT
                compact -> COMPACT_TRACK_HEIGHT
                else -> TRACK_HEIGHT
            }
            val targetThumbSize = when {
                expanded -> if (emphasized) 32.dp else 24.dp
                emphasized -> SCRUBBING_THUMB_SIZE
                compact -> COMPACT_THUMB_WIDTH
                else -> THUMB_WIDTH
            }
            val trackHeight = targetTrackHeight.toPx()
            val thumbWidth = targetThumbSize.toPx()
            val thumbHeight = targetThumbSize.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val trackRadius = trackHeight / 2f
            val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
            val progressX = progress.coerceIn(0f, 1f) * size.width
            // One piece per chapter, a hair apart: the bar shows how the video is cut before anyone opens a list.
            val gap = if (chapterStartsMs.isEmpty()) 0f else CHAPTER_GAP.toPx()
            val cuts = chapterStartsMs
                .filter { durationMs > 0 && it in 1 until durationMs }
                .map { it.toFloat() / durationMs * size.width }
            (listOf(0f) + cuts).zip(cuts + size.width).forEach { (from, to) ->
                val start = if (from == 0f) 0f else from + gap / 2f
                val end = if (to == size.width) to else to - gap / 2f
                if (end <= start) return@forEach
                val corner = CornerRadius(trackRadius)
                drawRoundRect(inactiveColor, Offset(start, trackTop), Size(end - start, trackHeight), corner)
                val played = progressX.coerceAtMost(end) - start
                if (played > 0f) drawRoundRect(activeColor, Offset(start, trackTop), Size(played, trackHeight), corner)
            }
            // SponsorBlock keeps its own colours, as a fine line under the bar: on the bar, its blue fought the accent.
            val stripeHeight = SEGMENT_STRIPE.toPx()
            if (durationMs > 0) segments.forEach { segment ->
                val startFraction = (segment.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val endFraction = (segment.endMs.toFloat() / durationMs.toFloat()).coerceIn(startFraction, 1f)
                val xStart = startFraction * size.width
                val xEnd = endFraction * size.width
                drawRoundRect(
                    color = sponsorBlockColorForCategory(segment.category),
                    topLeft = Offset(xStart, trackTop + trackHeight + stripeHeight),
                    size = Size((xEnd - xStart).coerceAtLeast(3f), stripeHeight),
                    cornerRadius = CornerRadius(stripeHeight / 2f),
                )
            }
            if (thumbIcon == SeekbarThumbIcon.Plain) drawRoundRect(
                color = Color.White,
                topLeft = Offset(
                    x = playerTimeBarThumbStartX(
                        progressX = progressX,
                        trackWidth = size.width,
                        thumbWidth = thumbWidth,
                    ),
                    y = (size.height - thumbHeight) / 2f,
                ),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
            )
        }
        if (thumbIcon != SeekbarThumbIcon.Plain) {
            val iconSize = when {
                expanded -> if (emphasized) 40.dp else 32.dp
                emphasized -> SCRUBBING_ICON_SIZE
                compact -> COMPACT_ICON_SIZE
                else -> ICON_SIZE
            }
            val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
            SeekbarThumbImage(
                icon = thumbIcon,
                modifier = Modifier
                    .offset {
                        val iconPx = iconSize.toPx()
                        val widthPx = constraints.maxWidth.toFloat()
                        IntOffset(
                            x = playerTimeBarThumbStartX(
                                progressX = progress.coerceIn(0f, 1f) * widthPx,
                                trackWidth = widthPx,
                                thumbWidth = iconPx,
                            ).roundToInt(),
                            y = ((constraints.maxHeight - iconPx) / 2f).roundToInt(),
                        )
                    }
                    .size(iconSize),
            )
        }
    }
}

internal fun playerTimeBarThumbStartX(
    progressX: Float,
    trackWidth: Float,
    thumbWidth: Float,
): Float {
    val maximumStartX = (trackWidth - thumbWidth).coerceAtLeast(0f)
    return (progressX - thumbWidth / 2f).coerceIn(0f, maximumStartX)
}

private fun Float.toPositionMs(width: Float, durationMs: Long): Long {
    if (durationMs <= 0 || width <= 0f) return 0L
    return ((this / width).coerceIn(0f, 1f) * durationMs).toLong()
}
