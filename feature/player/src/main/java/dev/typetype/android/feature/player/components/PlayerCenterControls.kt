package dev.typetype.android.feature.player.components

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberSeekBackButtonState
import androidx.media3.ui.compose.state.rememberSeekForwardButtonState
import dev.typetype.android.R
import dev.typetype.android.feature.player.PlayerNavigationControls

// No disc behind the buttons: the veil of the controls carries the contrast. Previous and next only take their place
// when there is something to go to, and the two jumps say how many seconds they move.
@OptIn(markerClass = [UnstableApi::class])
@Composable
internal fun PlayerCenterControls(
    player: Player,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    expanded: Boolean = false,
    navigation: PlayerNavigationControls,
) {
    val playPauseState = rememberPlayPauseButtonState(player)
    val seekBackState = rememberSeekBackButtonState(player)
    val seekForwardState = rememberSeekForwardButtonState(player)
    // The wide row of fullscreen does not fit a phone held upright, as for a tall video: it keeps the page sizes there.
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_ROW_MIN_WIDTH_DP
    val sizes = when {
        expanded -> CenterSizes(
            spacing = 32.dp, step = 56.dp, stepIcon = 34.dp,
            jump = 72.dp, jumpIcon = 44.dp,
            play = 96.dp, playIcon = 64.dp,
        )
        isFullscreen && wide -> CenterSizes(
            spacing = 28.dp, step = 48.dp, stepIcon = 28.dp,
            jump = 62.dp, jumpIcon = 36.dp,
            play = 74.dp, playIcon = 52.dp,
        )
        compact -> CenterSizes(
            spacing = 12.dp, step = 32.dp, stepIcon = 20.dp,
            jump = 40.dp, jumpIcon = 26.dp,
            play = 48.dp, playIcon = 34.dp,
        )
        else -> CenterSizes(
            spacing = 16.dp, step = 40.dp, stepIcon = 24.dp,
            jump = 50.dp, jumpIcon = 30.dp,
            play = 62.dp, playIcon = 44.dp,
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(sizes.spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigation.availability.previous) {
            CenterButton(
                contentDescription = stringResource(R.string.player_previous_video),
                onClick = navigation.onPrevious,
                size = sizes.step,
            ) { StepIcon(Icons.Filled.SkipPrevious, sizes.stepIcon) }
        } else {
            Spacer(Modifier.size(sizes.step))
        }
        JumpButton(
            iconRes = R.drawable.ic_rewind,
            seconds = player.seekBackIncrement / 1000,
            contentDescription = stringResource(R.string.player_rewind),
            enabled = seekBackState.isEnabled,
            onClick = { seekBackState.onClick() },
            size = sizes.jump,
            iconSize = sizes.jumpIcon,
        )
        CenterButton(
            contentDescription = stringResource(
                if (playPauseState.showPlay) R.string.player_play else R.string.player_pause,
            ),
            enabled = playPauseState.isEnabled,
            onClick = { playPauseState.onClick() },
            size = sizes.play,
        ) {
            Icon(
                painter = painterResource(if (playPauseState.showPlay) R.drawable.ic_play else R.drawable.ic_pause),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(sizes.playIcon),
            )
        }
        JumpButton(
            iconRes = R.drawable.ic_forward,
            seconds = player.seekForwardIncrement / 1000,
            contentDescription = stringResource(R.string.player_forward),
            enabled = seekForwardState.isEnabled,
            onClick = { seekForwardState.onClick() },
            size = sizes.jump,
            iconSize = sizes.jumpIcon,
        )
        if (navigation.availability.next) {
            CenterButton(
                contentDescription = stringResource(R.string.player_next_video),
                onClick = navigation.onNext,
                size = sizes.step,
            ) { StepIcon(Icons.Filled.SkipNext, sizes.stepIcon) }
        } else {
            Spacer(Modifier.size(sizes.step))
        }
    }
}

private class CenterSizes(
    val spacing: Dp,
    val step: Dp,
    val stepIcon: Dp,
    val jump: Dp,
    val jumpIcon: Dp,
    val play: Dp,
    val playIcon: Dp,
)

@Composable
private fun CenterButton(
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .semantics { this.contentDescription = contentDescription },
        content = content,
    )
}

@Composable
private fun JumpButton(
    iconRes: Int,
    seconds: Long,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
) {
    CenterButton(contentDescription = contentDescription, onClick = onClick, size = size, enabled = enabled) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize),
            )
            // The arrow turns around an empty centre; the number fills it at a third of the icon, whatever the
            // font size setting.
            Text(
                text = seconds.toString(),
                color = Color.White,
                fontSize = with(LocalDensity.current) { (iconSize * JUMP_NUMBER_RATIO).toSp() },
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun StepIcon(icon: ImageVector, size: Dp) {
    Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size))
}

private const val DISABLED_ALPHA = 0.45f
private const val JUMP_NUMBER_RATIO = 0.34f

private const val WIDE_ROW_MIN_WIDTH_DP = 480
