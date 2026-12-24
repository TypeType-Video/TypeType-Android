package dev.typetype.android.feature.player.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.Player
import kotlinx.coroutines.delay

@Composable
internal fun PlayerControlsAutoHideEffect(
    player: Player,
    controlsVisible: Boolean,
    isPlaying: Boolean,
    accessibleControls: Boolean,
    holding: Boolean,
    onHide: () -> Unit,
) {
    val hide by rememberUpdatedState(onHide)
    // Playback that starts takes the controls away at once: an opening shows the video, and Play answers by leaving.
    DisposableEffect(player, accessibleControls) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady && !accessibleControls) hide()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(controlsVisible, isPlaying, accessibleControls, holding) {
        if (controlsVisible && isPlaying && !accessibleControls && !holding) {
            delay(AUTO_HIDE_DELAY_MS)
            onHide()
        }
    }
}

private const val AUTO_HIDE_DELAY_MS = 3_500L
