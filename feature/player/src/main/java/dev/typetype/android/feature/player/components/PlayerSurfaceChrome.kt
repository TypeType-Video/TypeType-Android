package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.feature.player.state.ResizeMode
import androidx.compose.runtime.MutableState
import dev.typetype.android.core.ui.theme.Space
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import dev.typetype.android.R
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.stream.Chapter
import dev.typetype.android.domain.stream.SponsorBlockSegment
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.feature.player.PlayerNavigationControls

@Composable
internal fun PlayerSurfaceChrome(
    player: MediaController,
    stream: Stream,
    title: String,
    sponsorBlockSegments: List<SponsorBlockSegment>,
    seekPreviewPositionMs: Long?,
    seekDragOverlayVisible: Boolean,
    seekDragPositionMs: Long,
    fineSeeking: Boolean,
    pictureSize: MutableState<ResizeMode>,
    isFullscreen: Boolean,
    isInPip: Boolean,
    controlsAllowedByProgress: Boolean,
    controlsVisible: Boolean,
    accessibleControls: Boolean,
    acceptsInput: Boolean,
    timelineScrubbing: Boolean,
    onTimelineScrubbingChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenChapters: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleFullscreen: () -> Unit,
    isPipAvailable: Boolean,
    chapters: List<Chapter>,
    navigation: PlayerNavigationControls,
    modifier: Modifier = Modifier,
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = seekDragOverlayVisible,
            enter = fadeIn(Motion.fade()),
            exit = fadeOut(Motion.fade()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SeekStoryboardPreview(
                    frame = stream.storyboard?.frameAt(seekDragPositionMs),
                    timecode = if (fineSeeking) {
                        stringResource(
                            R.string.player_fine_seek_position,
                            Formats.durationOfMillis(seekDragPositionMs),
                        )
                    } else {
                        Formats.durationOfMillis(seekDragPositionMs)
                    },
                    scene = chapters.lastOrNull { it.startMs <= seekDragPositionMs }?.title,
                )
                PlayerSeekScrubOverlay(
                    player = player,
                    positionMs = seekDragPositionMs,
                    segments = sponsorBlockSegments,
                    isFullscreen = isFullscreen,
                    chapters = chapters,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isFullscreen) {
                                Modifier.padding(start = Space.md, end = Space.sm, bottom = Space.sm)
                            } else {
                                Modifier.padding(start = Space.xs, end = Space.xs)
                            },
                        ),
                )
            }
        }

        AnimatedVisibility(
            visible = controlsAllowedByProgress &&
                (controlsVisible || accessibleControls) &&
                !isInPip && acceptsInput && !seekDragOverlayVisible,
            enter = fadeIn(Motion.fade()),
            exit = fadeOut(Motion.fade()),
        ) {
            PlayerControls(
                player = player,
                storyboard = stream.storyboard,
                title = title,
                onNavigateBack = onNavigateBack,
                onOpenOptions = onOpenOptions,
                onOpenChapters = onOpenChapters,
                pictureSize = pictureSize,
                onEnterPip = onEnterPip,
                onToggleFullscreen = onToggleFullscreen,
                isFullscreen = isFullscreen,
                isPipAvailable = isPipAvailable,
                chapters = chapters,
                sponsorBlockSegments = sponsorBlockSegments,
                seekPreviewPositionMs = seekPreviewPositionMs,
                onTimelineScrubbingChange = onTimelineScrubbingChange,
                timelineScrubbing = timelineScrubbing,
                navigation = navigation,
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}
