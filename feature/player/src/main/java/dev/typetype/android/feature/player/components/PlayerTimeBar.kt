package dev.typetype.android.feature.player.components

import androidx.annotation.OptIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.stream.Chapter
import dev.typetype.android.domain.stream.SponsorBlockSegment
import dev.typetype.android.domain.stream.StreamStoryboard

private const val TICK_INTERVAL_MS = 200L
private val TIMELINE_HEIGHT = 24.dp
private val COMPACT_TIMELINE_HEIGHT = 18.dp
private val FULLSCREEN_TIMELINE_HEIGHT = 28.dp
private val EXPANDED_TIMELINE_HEIGHT = 40.dp
private val CLASSIC_PREVIEW_WIDTH = 160.dp
private const val DIM_TEXT = 0.7f

// The bar tells the video: it runs edge to edge, is cut where the chapters are, and names the scene under the finger.
// The time and the chapter sit on the line above it, with whatever the caller puts at the end of that line.
@OptIn(markerClass = [UnstableApi::class])
@Composable
fun PlayerTimeBar(
    player: Player,
    modifier: Modifier = Modifier,
    storyboard: StreamStoryboard? = null,
    segments: List<SponsorBlockSegment> = emptyList(),
    chapters: List<Chapter> = emptyList(),
    compact: Boolean = false,
    expanded: Boolean = false,
    fullscreen: Boolean = false,
    previewPositionMs: Long? = null,
    onScrubbingChange: (Boolean) -> Unit = {},
    onOpenChapters: () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    val progressState = rememberProgressStateWithTickInterval(player, TICK_INTERVAL_MS)
    var scrubPositionMs by remember { mutableStateOf<Long?>(null) }

    val durationMs = progressState.durationMs.coerceAtLeast(0L)
    val displayedPosMs = scrubPositionMs
        ?: previewPositionMs?.takeIf { durationMs > 0L }
        ?: progressState.currentPositionMs.coerceIn(0L, durationMs)
    val emphasized = scrubPositionMs != null || previewPositionMs != null
    val positionLabel = Formats.durationOfMillis(displayedPosMs)
    val durationLabel = Formats.durationOfMillis(durationMs)
    val chapter = chapters.lastOrNull { it.startMs <= displayedPosMs }?.title?.takeIf { it.isNotBlank() }
    // The one tick of the bar: the finger has just crossed into another chapter.
    val haptics = LocalHapticFeedback.current
    val scrubbedChapter = scrubPositionMs?.let { at -> chapters.indexOfLast { it.startMs <= at } }
    var lastScrubbedChapter by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(scrubbedChapter) {
        val previous = lastScrubbedChapter
        lastScrubbedChapter = scrubbedChapter
        if (scrubbedChapter != null && previous != null && previous != scrubbedChapter) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val textStyle = MaterialTheme.typography.labelMedium.let { if (expanded) it.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize) else it }

    val trackHeight = when {
        expanded -> EXPANDED_TIMELINE_HEIGHT
        fullscreen -> FULLSCREEN_TIMELINE_HEIGHT
        compact -> COMPACT_TIMELINE_HEIGHT
        else -> TIMELINE_HEIGHT
    }

    BoxWithConstraints(modifier = modifier) {
        val scrubFraction = if (durationMs > 0L) {
            (displayedPosMs.toFloat() / durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }
        val previewOffsetX = (maxWidth - CLASSIC_PREVIEW_WIDTH).coerceAtLeast(0.dp) * scrubFraction

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.sm)
                    .alpha(if (scrubPositionMs == null) 1f else 0f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalLivePlayback.current) {
                    PlayerLiveClock(player, displayedPosMs, durationMs, textStyle)
                } else {
                    Text(
                        text = buildAnnotatedString {
                            append(positionLabel)
                            withStyle(SpanStyle(color = Color.White.copy(alpha = DIM_TEXT))) { append(" / $durationLabel") }
                        },
                        style = textStyle,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Box(modifier = Modifier.weight(1f).padding(start = Space.xs)) {
                    if (chapter != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.player_chapters),
                                    onClick = onOpenChapters,
                                )
                                .heightIn(min = if (compact) 32.dp else 48.dp)
                                .padding(horizontal = Space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = chapter,
                                style = textStyle,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = DIM_TEXT),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                trailing()
            }
            TimelineTrack(
                positionMs = displayedPosMs,
                durationMs = durationMs,
                segments = segments,
                compact = compact,
                expanded = expanded,
                emphasized = emphasized,
                chapterStartsMs = chapters.map { it.startMs },
                onScrub = {
                    onScrubbingChange(true)
                    scrubPositionMs = it
                },
                onScrubFinished = { targetMs ->
                    player.seekTo(targetMs)
                    onScrubbingChange(false)
                    scrubPositionMs = null
                },
                onScrubCancelled = {
                    onScrubbingChange(false)
                    scrubPositionMs = null
                },
                accessibilityLabel = stringResource(R.string.player_timeline),
                accessibilityStateDescription = stringResource(
                    R.string.player_timeline_position,
                    positionLabel,
                    durationLabel,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.sm)
                    .height(trackHeight),
            )
        }

        val classicScrubPositionMs = scrubPositionMs
        if (classicScrubPositionMs != null) {
            Box(
                // Zero height, content hung from its bottom: the preview sits on the line whatever its own height.
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = previewOffsetX, y = -trackHeight)
                    .requiredHeight(0.dp)
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true),
            ) {
                SeekStoryboardPreview(
                    frame = storyboard?.frameAt(classicScrubPositionMs),
                    timecode = Formats.durationOfMillis(classicScrubPositionMs),
                    scene = chapters.lastOrNull { it.startMs <= classicScrubPositionMs }?.title,
                )
            }
        }
    }
}

@Composable
internal fun PlayerSeekScrubOverlay(
    player: Player,
    positionMs: Long,
    segments: List<SponsorBlockSegment>,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    chapters: List<Chapter> = emptyList(),
) {
    BoxWithConstraints(modifier = modifier) {
        val expanded = LocalConfiguration.current.smallestScreenWidthDp >= 600 && maxWidth >= 600.dp
        TimelineTrack(
            positionMs = positionMs,
            durationMs = player.duration.coerceAtLeast(0L),
            segments = segments,
            compact = false,
            emphasized = true,
            expanded = expanded,
            interactive = false,
            chapterStartsMs = chapters.map { it.startMs },
            onScrub = {},
            onScrubFinished = {},
            onScrubCancelled = {},
            accessibilityLabel = "",
            accessibilityStateDescription = "",
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(if (expanded) 72.dp else if (isFullscreen) 52.dp else 40.dp)
                .padding(horizontal = Space.xs),
        )
    }
}
