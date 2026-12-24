package dev.typetype.android.feature.library.playlist

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.LocalAppSnackbarHost
import dev.typetype.android.core.ui.components.PlaylistVideoActionsSheet
import dev.typetype.android.domain.library.PlaylistVideo
import dev.typetype.android.domain.playback.toPlaybackQueueEntry
import dev.typetype.android.feature.menu.VideoMenuEvent
import dev.typetype.android.feature.menu.VideoMenuHandlerViewModel
import dev.typetype.android.feature.menu.blockVideoUrl
import dev.typetype.android.feature.menu.removeFromPlaylist
import dev.typetype.android.feature.menu.toggleWatchedUrl

/** What can be done with one video of a playlist, on a sheet. */
@Composable
internal fun PlaylistTrackMenu(
    video: PlaylistVideo,
    playlistId: String,
    playlistTitle: String,
    isWatched: Boolean,
    index: Int,
    lastIndex: Int,
    canStep: Boolean,
    menuVm: VideoMenuHandlerViewModel,
    onMoveVideo: (videoUrl: String, direction: Int) -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val step = { direction: Int -> { onMoveVideo(video.url, direction) } }
    PlaylistVideoActionsSheet(
        removeLabel = stringResource(R.string.playlist_action_remove_from_playlist, playlistTitle),
        isWatched = isWatched,
        canMoveUp = canStep && index > 0,
        canMoveDown = canStep && index in 0 until lastIndex,
        onMoveUp = if (canStep) step(-1) else null,
        onMoveDown = if (canStep) step(1) else null,
        onPlayNext = { menuVm.playNext(video.toPlaybackQueueEntry()) },
        onAddToQueue = { menuVm.addToQueue(video.toPlaybackQueueEntry()) },
        onRemoveFromList = { menuVm.removeFromPlaylist(playlistId, playlistTitle, video.url) },
        onToggleWatched = {
            menuVm.toggleWatchedUrl(
                videoUrl = video.url,
                title = video.title,
                thumbnail = video.thumbnailUrl,
                duration = video.durationSeconds,
                isCurrentlyWatched = isWatched,
            )
        },
        onShare = onShare,
        onBlockVideo = { menuVm.blockVideoUrl(video.url) },
        onDismiss = onDismiss,
    )
}

@Composable
internal fun VideoMenuSnackbars(menuVm: VideoMenuHandlerViewModel) {
    val snackbarHost = LocalAppSnackbarHost.current
    LaunchedEffect(menuVm, snackbarHost) {
        if (snackbarHost == null) return@LaunchedEffect
        menuVm.events.collect { event ->
            when (event) {
                is VideoMenuEvent.Snackbar -> snackbarHost.showSnackbar(event.message, duration = SnackbarDuration.Short)
            }
        }
    }
}
