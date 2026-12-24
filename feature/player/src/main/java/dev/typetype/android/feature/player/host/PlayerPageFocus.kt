package dev.typetype.android.feature.player.host

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.platform.LocalFocusManager

/**
 * The video page takes the keyboard focus when it opens and gives it up when it leaves. Without this the focus
 * stayed on the page hidden behind, and Space or Enter activated something nobody could see.
 */
@Composable
internal fun Modifier.takesKeyboardFocus(open: Boolean): Modifier {
    val requester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            held = requester.requestFocus()
        } else if (held) {
            held = false
            focusManager.clearFocus()
        }
    }
    return focusRequester(requester).focusTarget()
}
