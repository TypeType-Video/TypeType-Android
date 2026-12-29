package dev.typetype.android.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.feature.menu.TvPickerSheet
import dev.typetype.android.feature.player.tv.TvCast
import dev.typetype.android.feature.player.tv.TvCastActions
import dev.typetype.android.feature.player.tv.TvCastOverlay

/** Opens the choice of the TV for the open video; null while the account has no TV to send it to. */
internal val LocalPlayerTvAction = compositionLocalOf<(() -> Unit)?> { null }

/** The open video while a TV plays it. */
internal val LocalPlayerTvCast = compositionLocalOf<TvCast?> { null }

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
    if (stream == null || player == null || (tvs.isEmpty() && !choosing)) return null
    if (choosing) {
        LaunchedEffect(viewModel) { viewModel.watchTvs() }
        TvPickerSheet(
            tvs = tvs,
            onChoose = { tv ->
                choosing = false
                val cast = viewModel.cast.value?.takeIf { it.videoUrl == videoUrl && it.showing != null }
                // The player may still hold the previous video while this one opens.
                val reached = cast?.position(viewModel.now())
                    ?: player.currentPosition.takeIf { player.currentMediaItem?.mediaId == videoUrl }
                    ?: 0L
                viewModel.play(tv, videoUrl, tvStartPosition(reached, stream.durationSeconds * 1_000, stream.isLive))
            },
            onDismiss = { choosing = false },
        )
    }
    return remember { { choosing = true } }
}

/** Keeps the player frozen while a TV plays its video. */
@Composable
internal fun rememberPlayerTvCast(viewModel: PlayerTvViewModel, videoUrl: String, player: Player?): TvCast? {
    val cast by viewModel.cast.collectAsStateWithLifecycle()
    val current = cast?.takeIf { it.videoUrl == videoUrl }
    LaunchedEffect(viewModel, videoUrl) { viewModel.onVideo(videoUrl) }
    LifecycleStartEffect(viewModel) {
        viewModel.follow()
        onStopOrDispose { viewModel.unfollow() }
    }
    val held = current != null
    DisposableEffect(player, held) {
        if (player == null || !held) return@DisposableEffect onDispose {}
        val hold = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady && viewModel.cast.value != null) player.pause()
            }
        }
        player.addListener(hold)
        player.pause()
        onDispose { player.removeListener(hold) }
    }
    return current
}

@Composable
internal fun PlayerTvCastLayer(
    player: Player?,
    isLive: Boolean,
    isFullscreen: Boolean,
    isInPip: Boolean,
    transition: () -> Float,
    viewModel: PlayerTvViewModel = hiltViewModel(),
    onLeave: () -> Unit,
) {
    val cast = LocalPlayerTvCast.current ?: return
    if (player == null || isInPip) return
    TvCastOverlay(
        cast = cast,
        isLive = isLive,
        isFullscreen = isFullscreen,
        actions = TvCastActions(
            command = viewModel::command,
            playHere = { viewModel.playHere(player, isLive) },
            retry = { viewModel.play(cast.tv, cast.videoUrl, cast.positionMs.takeIf { it > 0 }) },
            changeTv = LocalPlayerTvAction.current,
            leave = onLeave,
            now = viewModel::now,
        ),
        transition = transition,
    )
}

private fun PlayerTvViewModel.playHere(player: Player, isLive: Boolean) {
    val duration = cast.value?.tv?.durationMs ?: 0
    takeBack()?.takeUnless { isLive }?.let { player.seekTo(tvStartPosition(it, duration, isLive) ?: 0) }
    player.play()
}
