package dev.typetype.android.feature.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.domain.remote.RemoteKey
import kotlin.math.abs

// The arrows, OK, Back and Home of a TV remote, plus a pad where a swipe moves the focus and a tap selects.
@Composable
internal fun RemotePad(onKey: (RemoteKey) -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    val haptics = LocalHapticFeedback.current
    val press: (RemoteKey) -> Unit = { key ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onKey(key)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!compact) Touchpad(onKey = press)
        val arrow = if (compact) 52.dp else 64.dp
        PadKey(Icons.Filled.KeyboardArrowUp, R.string.remote_key_up, arrow) { press(RemoteKey.Up) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PadKey(Icons.AutoMirrored.Filled.KeyboardArrowLeft, R.string.remote_key_left, arrow) { press(RemoteKey.Left) }
            Surface(
                onClick = { press(RemoteKey.Ok) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(arrow + 16.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.remote_key_ok), color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            PadKey(Icons.AutoMirrored.Filled.KeyboardArrowRight, R.string.remote_key_right, arrow) { press(RemoteKey.Right) }
        }
        PadKey(Icons.Filled.KeyboardArrowDown, R.string.remote_key_down, arrow) { press(RemoteKey.Down) }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            PadKey(Icons.AutoMirrored.Filled.ArrowBack, R.string.remote_key_back, arrow) { press(RemoteKey.Back) }
            PadKey(Icons.Filled.Home, R.string.remote_key_home, arrow) { press(RemoteKey.Home) }
        }
    }
}

@Composable
private fun PadKey(icon: ImageVector, label: Int, size: Dp, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(size)) {
        Icon(icon, contentDescription = stringResource(label), modifier = Modifier.size(size / 2))
    }
}

// Each stretch of a swipe sends one arrow, as moving a finger on a TV touchpad remote does.
@Composable
private fun Touchpad(onKey: (RemoteKey) -> Unit) {
    val step = with(LocalDensity.current) { SWIPE_STEP.toPx() }
    val description = stringResource(R.string.remote_touchpad)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
            .semantics { contentDescription = description }
            .pointerInput(Unit) { detectTapGestures(onTap = { onKey(RemoteKey.Ok) }) }
            .pointerInput(step) {
                var travel = Offset.Zero
                detectDragGestures(onDragStart = { travel = Offset.Zero }) { change, drag ->
                    change.consume()
                    travel += drag
                    val horizontal = abs(travel.x) >= abs(travel.y)
                    val distance = if (horizontal) travel.x else travel.y
                    if (abs(distance) >= step) {
                        onKey(
                            when {
                                horizontal && distance > 0 -> RemoteKey.Right
                                horizontal -> RemoteKey.Left
                                distance > 0 -> RemoteKey.Down
                                else -> RemoteKey.Up
                            },
                        )
                        travel = Offset.Zero
                    }
                }
            },
    ) {
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

private val SWIPE_STEP = 56.dp
