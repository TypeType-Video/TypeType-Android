package dev.typetype.android.feature.remote

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.domain.remote.RemoteKey

@Composable
internal fun VolumeRow(onKey: (RemoteKey) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val press: (RemoteKey) -> Unit = { key ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onKey(key)
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        VolumeKey(Icons.AutoMirrored.Filled.VolumeDown, R.string.remote_volume_down) { press(RemoteKey.VolumeDown) }
        VolumeKey(Icons.AutoMirrored.Filled.VolumeOff, R.string.remote_mute) { press(RemoteKey.Mute) }
        VolumeKey(Icons.AutoMirrored.Filled.VolumeUp, R.string.remote_volume_up) { press(RemoteKey.VolumeUp) }
    }
}

@Composable
private fun VolumeKey(icon: ImageVector, label: Int, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        Icon(icon, contentDescription = stringResource(label))
    }
}

// The phone's own volume buttons turn the TV up and down while its remote shows. Compose only hands key events to a
// focused node, so the controller holds the focus whenever the search field does not.
@Composable
internal fun Modifier.volumeKeys(onKey: (RemoteKey) -> Unit): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    return this
        .onPreviewKeyEvent { event ->
            val key = when (event.key) {
                Key.VolumeUp -> RemoteKey.VolumeUp
                Key.VolumeDown -> RemoteKey.VolumeDown
                else -> return@onPreviewKeyEvent false
            }
            if (event.type == KeyEventType.KeyDown) onKey(key)
            true
        }
        .focusRequester(focus)
        .focusable()
}
