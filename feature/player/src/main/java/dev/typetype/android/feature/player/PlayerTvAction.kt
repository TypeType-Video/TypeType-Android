package dev.typetype.android.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.feature.menu.TvPickerSheet

/** Sends the open video to a TV; null while the account has no TV to send it to. */
internal val LocalPlayerTvAction = compositionLocalOf<(() -> Unit)?> { null }

@Composable
internal fun rememberPlayerTvAction(
    viewModel: PlayerTvViewModel,
    videoUrl: String,
    stream: Stream?,
    player: Player?,
): (() -> Unit)? {
    val tvs by viewModel.tvs.collectAsStateWithLifecycle()
    var choosing by remember(videoUrl) { mutableStateOf(false) }
    val opened = stream != null
    LifecycleResumeEffect(videoUrl, opened) {
        if (opened) viewModel.refresh()
        onPauseOrDispose {}
    }
    if (stream == null || player == null || tvs.isEmpty()) return null
    val play = remember(viewModel, videoUrl, stream, player) {
        { tv: RemoteTv ->
            // The player may still hold the previous video while this one opens.
            val reached = player.currentPosition.takeIf { player.currentMediaItem?.mediaId == videoUrl } ?: 0L
            val position = tvStartPosition(reached, stream.durationSeconds * 1_000, stream.isLive)
            viewModel.play(tv, videoUrl, position, onPlaying = player::pause)
        }
    }
    if (choosing) {
        TvPickerSheet(
            tvs = tvs,
            onChoose = { tv ->
                choosing = false
                play(tv)
            },
            onDismiss = { choosing = false },
        )
    }
    return remember(tvs, play) { { tvs.singleOrNull()?.let(play) ?: run { choosing = true } } }
}
