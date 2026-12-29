package dev.typetype.android.feature.player.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats

/** Where the TV is in the video. The TV only moves once the finger is up. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TvCastBar(position: Long, duration: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    var dragged by remember { mutableStateOf<Float?>(null) }
    val shown = dragged ?: position.toFloat()
    val bar = remember(duration) { SliderState(trackRange = 0f..duration.toFloat()) }
    bar.value = shown.coerceIn(0f, duration.toFloat())
    val description = stringResource(R.string.remote_position)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(Formats.durationOfMillis(shown.toLong()), style = MaterialTheme.typography.labelMedium, color = Color.White)
        Slider(
            state = bar,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { onSeek(it.toLong()) }
                dragged = null
            },
            thumb = { Box(Modifier.size(THUMB).background(MaterialTheme.colorScheme.primary, CircleShape)) },
            track = {
                SliderDefaults.Track(
                    sliderState = bar,
                    modifier = Modifier.height(TRACK),
                    colors = SliderDefaults.colors(inactiveTrackColor = Color.White.copy(alpha = 0.3f)),
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                )
            },
            modifier = Modifier
                .weight(1f)
                .height(32.dp)
                .padding(horizontal = Space.sm)
                .semantics { contentDescription = description },
        )
        Text(Formats.durationOfMillis(duration), style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

private val TRACK = 4.dp
private val THUMB = 14.dp
