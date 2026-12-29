package dev.typetype.android.feature.player.host

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.feature.player.PlayerTvViewModel
import dev.typetype.android.feature.player.PlayerViewModel
import dev.typetype.android.feature.player.components.MiniPlayerBar
import dev.typetype.android.feature.player.components.MiniPlayerTvTransport
import dev.typetype.android.feature.player.sleep.PlaybackSleepTimerViewModel
import dev.typetype.android.feature.player.sleep.summary
import dev.typetype.android.feature.player.tv.TvCast
import dev.typetype.android.feature.player.tv.title
import dev.typetype.android.domain.remote.RemoteCommand

@Composable
internal fun MiniPlayerRuntime(
    controller: MediaController?,
    onExpand: () -> Unit,
    onSendToBackground: () -> Unit,
    onClose: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
    sleepTimerViewModel: PlaybackSleepTimerViewModel = hiltViewModel(),
    tvViewModel: PlayerTvViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sleepTimer by sleepTimerViewModel.state.collectAsStateWithLifecycle()
    val tvCast by tvViewModel.cast.collectAsStateWithLifecycle()
    val cast = tvCast?.takeIf { it.videoUrl == state.videoUrl }
    val currentItem by rememberCurrentMediaItem(controller)
    val stream = state.stream

    val item = currentItem
    if (controller != null && item != null) {
        val branding = rememberVideoBranding(
            sourceUrl = state.videoUrl,
            title = item.mediaMetadata.title?.toString().orEmpty(),
            thumbnailUrl = item.mediaMetadata.artworkUri?.toString().orEmpty(),
            durationSeconds = stream?.durationSeconds ?: 0,
        )
        MiniPlayerBar(
            player = controller,
            title = branding.title,
            subtitle = cast?.let { stringResource(it.title(), it.tv.name) } ?: item.mediaMetadata.artist?.toString().orEmpty(),
            onExpand = onExpand,
            onSendToBackground = onSendToBackground,
            onClose = onClose,
            sleepTimerLabel = if (sleepTimer.isActive) {
                stringResource(R.string.sleep_timer_active_accessibility, sleepTimer.summary())
            } else {
                null
            },
            tvTransport = cast?.let { MiniPlayerTvTransport(it.tv.playing, tvViewModel.toggleOf(it)) },
        )
    } else {
        PendingMiniPlayer(
            title = stream?.title,
            failed = state.error != null,
            onExpand = onExpand,
            onClose = onClose,
        )
    }
}

private fun PlayerTvViewModel.toggleOf(cast: TvCast): (() -> Unit)? =
    { command(if (cast.tv.playing) RemoteCommand.Pause else RemoteCommand.Play) }.takeIf { cast.playing }

@Composable
private fun PendingMiniPlayer(
    title: String?,
    failed: Boolean,
    onExpand: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onExpand)
            .padding(start = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!failed) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.size(Space.md))
        }
        Text(
            text = title ?: stringResource(
                if (failed) R.string.mini_player_restore_failed
                else R.string.mini_player_restoring,
            ),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.mini_player_close),
            )
        }
    }
}

@Composable
private fun rememberCurrentMediaItem(controller: MediaController?): State<MediaItem?> {
    val current = remember(controller) { mutableStateOf(controller?.currentMediaItem) }
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                current.value = mediaItem
            }
        }
        controller?.addListener(listener)
        current.value = controller?.currentMediaItem
        onDispose { controller?.removeListener(listener) }
    }
    return current
}
