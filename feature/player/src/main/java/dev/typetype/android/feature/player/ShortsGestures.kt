package dev.typetype.android.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.OnVideoDisc
import dev.typetype.android.core.ui.theme.Space

/**
 * The picture of a Short is the control: one tap pauses, two taps like where the finger is, and a finger held
 * down plays at double speed until it lifts.
 */
@Composable
internal fun rememberShortGestures(
    player: Player,
    restingSpeed: Float,
    onDoubleTap: (Offset) -> Unit,
    onHold: (Boolean) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val label = stringResource(R.string.player_play_pause)
    val speed by rememberUpdatedState(restingSpeed)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val hold by rememberUpdatedState(onHold)
    val toggle = { if (player.isPlaying) player.pause() else player.play() }
    return Modifier
        .semantics {
            contentDescription = label
            role = Role.Button
            onClick {
                toggle()
                true
            }
        }
        .pointerInput(player) {
            var held = false
            detectTapGestures(
                onTap = { toggle() },
                onDoubleTap = { doubleTap(it) },
                onLongPress = {
                    if (player.isPlaying) {
                        held = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        player.setPlaybackSpeed(HELD_SPEED)
                        hold(true)
                    }
                },
                onPress = {
                    tryAwaitRelease()
                    if (held) {
                        held = false
                        player.setPlaybackSpeed(speed)
                        hold(false)
                    }
                },
            )
        }
}

/** Paused, a quiet arrow waits on the picture; when playback resumes it swells and fades. Nothing shows at the start. */
@Composable
internal fun ShortsTapGlyph(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val leaving = remember { Animatable(0f) }
    val arriving = remember { Animatable(1f) }
    var wasPaused by remember { mutableStateOf(false) }
    LaunchedEffect(isPlaying) {
        if (isPlaying && wasPaused) {
            leaving.snapTo(1f)
            leaving.animateTo(0f, tween(GLYPH_FADE_MILLIS, easing = EaseOut))
        } else if (!isPlaying) {
            arriving.snapTo(0.6f)
            arriving.animateTo(1f, tween(GLYPH_POP_MILLIS, easing = EaseOut))
        }
        wasPaused = !isPlaying
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                alpha = if (isPlaying) leaving.value else 1f
                val scale = if (isPlaying) 1f + (1f - leaving.value) * 0.3f else arriving.value
                scaleX = scale
                scaleY = scale
            }
            .size(76.dp)
            .background(OnVideoDisc, CircleShape),
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
    }
}

@Composable
internal fun ShortsHeldSpeedPill(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.background(OnVideoDisc, CircleShape).padding(horizontal = Space.md, vertical = Space.sm),
    ) {
        Text(text = stringResource(R.string.shorts_held_speed), color = Color.White, style = MaterialTheme.typography.labelLarge)
        Icon(Icons.Filled.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.padding(start = Space.xs).size(18.dp))
    }
}

private const val HELD_SPEED = 2f
private const val GLYPH_FADE_MILLIS = 420
private const val GLYPH_POP_MILLIS = 140
