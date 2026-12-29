package dev.typetype.android.feature.player.tv

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.remote.RemoteCommand
import kotlinx.coroutines.delay

data class TvCastActions(
    val command: (RemoteCommand) -> Unit,
    val playHere: () -> Unit,
    val retry: () -> Unit,
    val changeTv: (() -> Unit)?,
    val leave: () -> Unit,
    val now: () -> Long,
)

/** Laid over the frozen picture while a TV plays the video. */
@Composable
internal fun TvCastOverlay(
    cast: TvCast,
    isLive: Boolean,
    isFullscreen: Boolean,
    actions: TvCastActions,
    modifier: Modifier = Modifier,
    transition: () -> Float = { 0f },
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - transition().coerceIn(0f, 1f) }
            .background(COVER)
            // The player under it keeps none of its gestures; dragging the page away still works.
            .pointerInput(Unit) { detectTapGestures {} }
            .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier)
            .padding(Space.xs),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopRow(cast, isFullscreen, actions)
        if (cast.playing) {
            Transport(cast.tv.playing, isLive, actions.command)
        } else if (cast.ended == TvCastEnd.Unreachable) {
            Text(
                text = stringResource(R.string.remote_cast_check),
                style = MaterialTheme.typography.bodyMedium,
                color = SOFT,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.lg),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (cast.ended == TvCastEnd.Gone || cast.ended == TvCastEnd.Unreachable) {
                    CastButton(R.string.remote_retry, main = true, actions.retry)
                }
                CastButton(R.string.remote_cast_play_here, main = false, actions.playHere)
            }
            if (cast.playing && !isLive && cast.tv.durationMs > 0) {
                TvCastBar(
                    position = rememberCastPosition(cast, actions.now),
                    duration = cast.tv.durationMs,
                    onSeek = { actions.command(RemoteCommand.Seek(it)) },
                    modifier = Modifier.padding(horizontal = Space.sm),
                )
            }
        }
    }
}

@Composable
private fun TopRow(cast: TvCast, isFullscreen: Boolean, actions: TvCastActions) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = actions.leave) {
            Icon(
                imageVector = if (isFullscreen) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_back),
                tint = Color.White,
            )
        }
        Text(
            text = stringResource(cast.title(), cast.tv.name),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        val changeTv = actions.changeTv
        if (changeTv == null) {
            Box(Modifier.size(48.dp))
        } else {
            IconButton(onClick = changeTv) {
                Icon(Icons.Outlined.Tv, contentDescription = stringResource(R.string.remote_choose), tint = Color.White)
            }
        }
    }
}

@Composable
private fun Transport(tvPlaying: Boolean, isLive: Boolean, onCommand: (RemoteCommand) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.xl), verticalAlignment = Alignment.CenterVertically) {
        if (!isLive) {
            RoundKey(Icons.Filled.Replay10, R.string.remote_back_10, 48.dp) { onCommand(RemoteCommand.Skip(-SKIP_MILLIS)) }
        }
        RoundKey(
            icon = if (tvPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            label = if (tvPlaying) R.string.remote_pause else R.string.remote_play,
            size = 60.dp,
        ) { onCommand(if (tvPlaying) RemoteCommand.Pause else RemoteCommand.Play) }
        if (!isLive) {
            RoundKey(Icons.Filled.Forward10, R.string.remote_forward_10, 48.dp) { onCommand(RemoteCommand.Skip(SKIP_MILLIS)) }
        }
    }
}

@Composable
private fun RoundKey(icon: ImageVector, @StringRes label: Int, size: Dp, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = KEY, contentColor = Color.White),
        modifier = Modifier.size(size),
    ) {
        Icon(icon, contentDescription = stringResource(label), modifier = Modifier.size(size / 2))
    }
}

@Composable
private fun CastButton(@StringRes label: Int, main: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (main) Color.White else KEY,
            contentColor = if (main) Color.Black else Color.White,
        ),
        modifier = Modifier.height(40.dp).widthIn(min = 96.dp),
    ) {
        Text(stringResource(label), maxLines = 1)
    }
}

@StringRes
internal fun TvCast.title(): Int = when {
    ended == TvCastEnd.Stopped -> R.string.remote_cast_stopped
    ended == TvCastEnd.Gone -> R.string.remote_cast_gone
    ended == TvCastEnd.Unreachable -> R.string.remote_cast_unreachable
    opening -> R.string.remote_cast_opening
    else -> R.string.remote_playing_on
}

@Composable
private fun rememberCastPosition(cast: TvCast, now: () -> Long): Long {
    var time by remember { mutableLongStateOf(now()) }
    LaunchedEffect(cast.tv.playing) {
        while (cast.tv.playing) {
            time = now()
            delay(TICK_MILLIS)
        }
    }
    return cast.position(time.coerceAtLeast(cast.heardAt))
}

private val COVER = Color.Black.copy(alpha = 0.72f)
private val KEY = Color.White.copy(alpha = 0.18f)
private val SOFT = Color.White.copy(alpha = 0.75f)
private const val SKIP_MILLIS = 10_000L
private const val TICK_MILLIS = 500L
