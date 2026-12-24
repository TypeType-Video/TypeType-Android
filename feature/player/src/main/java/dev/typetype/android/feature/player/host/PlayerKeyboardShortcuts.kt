package dev.typetype.android.feature.player.host

import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.media3.common.Player

/**
 * The keys of a physical keyboard while the video page is open. Only keys nothing else wanted arrive here, so a
 * focused button keeps Space, and nothing is read while a text field is being typed in.
 */
@Composable
internal fun PlayerKeyboardShortcuts(
    player: Player?,
    enabled: Boolean,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val fullscreen by rememberUpdatedState(isFullscreen)
    val changeFullscreen by rememberUpdatedState(onFullscreenChange)
    DisposableEffect(view, player, enabled) {
        if (!enabled || player == null) return@DisposableEffect onDispose { }
        val keyboard = view.context.getSystemService(InputMethodManager::class.java)
        val listener = ViewCompat.OnUnhandledKeyEventListenerCompat { _, event ->
            keyboard?.isAcceptingText != true && player.onShortcut(event) { changeFullscreen(!fullscreen) }
        }
        ViewCompat.addOnUnhandledKeyEventListener(view, listener)
        onDispose { ViewCompat.removeOnUnhandledKeyEventListener(view, listener) }
    }
}

internal fun Player.onShortcut(event: KeyEvent, toggleFullscreen: () -> Unit): Boolean {
    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return false
    val pressed = event.action == KeyEvent.ACTION_DOWN
    val first = pressed && event.repeatCount == 0
    when (event.keyCode) {
        KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_K -> if (first) togglePlayback()
        KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_DPAD_LEFT -> if (pressed) seekBack()
        KeyEvent.KEYCODE_L, KeyEvent.KEYCODE_DPAD_RIGHT -> if (pressed) seekForward()
        KeyEvent.KEYCODE_F -> if (first) toggleFullscreen()
        else -> return false
    }
    return true
}

private fun Player.togglePlayback() {
    if (playWhenReady) pause() else play()
}
