package dev.typetype.android.feature.player.host

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

// What the player draws follows the screen, not the request. When entering or leaving fullscreen turns the device,
// the player keeps its current form until the window has turned: the system then rotates from the picture that is on
// screen. Switching at once emptied the window for a layout it did not have yet, two black frames before every turn.
@Composable
internal fun rememberFullscreenAfterTurn(
    isFullscreen: Boolean,
    orientation: DeviceOrientation,
    orientationState: FullscreenOrientationState,
    windowCanTurn: Boolean,
): Boolean {
    var shown by remember { mutableStateOf(isFullscreen) }
    LaunchedEffect(isFullscreen, orientation, orientationState, windowCanTurn) {
        val awaitsTurn = windowCanTurn && shown != isFullscreen && if (isFullscreen) {
            orientationState.locksLandscape && orientation == DeviceOrientation.Portrait
        } else {
            orientationState.restoresPortraitOnExit && orientation == DeviceOrientation.Landscape
        }
        // A turn the system refuses must not leave the player waiting for it.
        if (awaitsTurn) delay(TURN_TIMEOUT_MS)
        shown = isFullscreen
    }
    return shown
}

private const val TURN_TIMEOUT_MS = 700L
