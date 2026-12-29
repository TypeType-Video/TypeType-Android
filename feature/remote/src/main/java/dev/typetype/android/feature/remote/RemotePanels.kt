package dev.typetype.android.feature.remote

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteKey
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvScreen
import java.util.Locale

@Composable
internal fun RemotePanel(tv: RemoteTv, onCommand: (RemoteCommand) -> Unit, onSearch: (String) -> Unit) {
    val press: (RemoteKey) -> Unit = { onCommand(RemoteCommand.Press(it)) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        when (tv.screen) {
            RemoteTvScreen.Player -> {
                PlayerPanel(tv, onCommand)
                RemotePad(press, compact = true)
            }
            RemoteTvScreen.Search -> {
                SearchPanel(onSearch)
                RemotePad(press, compact = true)
            }
            RemoteTvScreen.Detail -> {
                Button(onClick = { press(RemoteKey.Ok) }, modifier = Modifier.widthIn(min = 200.dp).height(56.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(stringResource(R.string.remote_play))
                }
                RemotePad(press)
            }
            RemoteTvScreen.Screensaver -> Button(
                onClick = { onCommand(RemoteCommand.Wake) },
                modifier = Modifier.widthIn(min = 240.dp).height(64.dp),
            ) { Text(stringResource(R.string.remote_wake)) }
            RemoteTvScreen.Standby -> Button(
                onClick = { onCommand(RemoteCommand.Wake) },
                modifier = Modifier.widthIn(min = 240.dp).height(64.dp),
            ) { Text(stringResource(R.string.remote_open_app)) }
            else -> RemotePad(press)
        }
    }
}

@Composable
private fun PlayerPanel(tv: RemoteTv, onCommand: (RemoteCommand) -> Unit) {
    val video = tv.video
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.md)) {
        if (video?.thumbnailUrl != null) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.medium),
            )
        }
        if (video != null) {
            Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(video.channel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (tv.durationMs > 0) PositionBar(tv, onCommand)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { onCommand(RemoteCommand.Skip(-SKIP_MILLIS)) }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.Replay10, contentDescription = stringResource(R.string.remote_back_10))
            }
            FilledIconButton(
                onClick = { onCommand(if (tv.playing) RemoteCommand.Pause else RemoteCommand.Play) },
                modifier = Modifier.size(76.dp),
            ) {
                Icon(
                    if (tv.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (tv.playing) R.string.remote_pause else R.string.remote_play),
                    modifier = Modifier.size(40.dp),
                )
            }
            FilledTonalIconButton(onClick = { onCommand(RemoteCommand.Skip(SKIP_MILLIS)) }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.Forward10, contentDescription = stringResource(R.string.remote_forward_10))
            }
        }
    }
}

@Composable
private fun PositionBar(tv: RemoteTv, onCommand: (RemoteCommand) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragged by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragged else tv.positionMs.toFloat()
    val description = stringResource(R.string.remote_position)
    Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        Slider(
            value = shown.coerceIn(0f, tv.durationMs.toFloat()),
            valueRange = 0f..tv.durationMs.toFloat(),
            onValueChange = {
                dragging = true
                dragged = it
            },
            onValueChangeFinished = {
                onCommand(RemoteCommand.Seek(dragged.toLong()))
                dragging = false
            },
            modifier = Modifier.semantics { contentDescription = description },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock(shown.toLong()), style = MaterialTheme.typography.labelMedium)
            Text(clock(tv.durationMs), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SearchPanel(onSearch: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onSearch(it)
        },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text(stringResource(R.string.remote_search_hint)) },
        singleLine = true,
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    )
}

internal fun clock(millis: Long): String {
    val total = (millis / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

private const val SKIP_MILLIS = 10_000L
