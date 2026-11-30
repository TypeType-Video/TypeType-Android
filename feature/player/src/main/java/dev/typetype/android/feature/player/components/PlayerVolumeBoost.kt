package dev.typetype.android.feature.player.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import dev.typetype.android.feature.player.state.PlayerGestureState
import dev.typetype.android.services.PlaybackVolumeBoostCommand
import dev.typetype.android.services.VolumeBoostGain
import kotlin.math.abs

private const val BOOST_STEP = 0.05f

internal fun volumeBoostOf(fraction: Float): Float = fraction.coerceIn(1f, VolumeBoostGain.MAX)

internal fun MediaController.applyVolumeBoost(state: PlayerGestureState, fraction: Float) {
    val boost = volumeBoostOf(fraction)
    val current = state.volumeBoost.floatValue
    if (abs(boost - current) < BOOST_STEP && !(boost == 1f && current != 1f)) return
    if (!isSessionCommandAvailable(PlaybackVolumeBoostCommand.command)) return
    state.volumeBoost.floatValue = boost
    sendCustomCommand(PlaybackVolumeBoostCommand.command, PlaybackVolumeBoostCommand.arguments(boost))
}

// The service puts each new video back at 100 %, so the gesture starts from the system volume again.
@Composable
internal fun ResetVolumeBoostOnNewVideo(player: MediaController, state: PlayerGestureState) {
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                state.volumeBoost.floatValue = 1f
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
}
