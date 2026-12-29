package dev.typetype.android.feature.player.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.feature.player.SponsorBlockPlaybackPolicy

private val TOP_BAR = 56.dp
private val TOP_BUTTONS = 112.dp

@Composable
internal fun BoxScope.PlayerSurfaceFeedback(
    player: Player,
    isPlaying: Boolean,
    isInPip: Boolean,
    isFullscreen: Boolean,
    controlsVisible: Boolean,
    sponsorBlockPolicy: SponsorBlockPlaybackPolicy,
) {
    PipPlaybackStateOverlay(
        visible = isInPip,
        isPlaying = isPlaying,
        modifier = Modifier.align(Alignment.BottomStart).padding(Space.sm),
    )
    // The notice never covers a button: in the page it sits at the start and steps aside for the back arrow,
    // in fullscreen it sits at the end and drops under the top bar.
    val makeRoom by animateDpAsState(if (controlsVisible) TOP_BAR else Space.lg, Motion.quick(), label = "notice")
    SponsorBlockPlaybackFeedback(
        player = player,
        policy = sponsorBlockPolicy,
        visible = !isInPip,
        alignment = if (isFullscreen) Alignment.End else Alignment.Start,
        modifier = if (isFullscreen) {
            Modifier.align(Alignment.TopEnd).padding(top = makeRoom, end = Space.lg)
        } else {
            Modifier.align(Alignment.TopStart).padding(start = makeRoom, top = Space.sm, end = TOP_BUTTONS)
        },
    )
}
