package dev.typetype.android.feature.player

import androidx.compose.runtime.Composable
import androidx.media3.session.MediaController
import androidx.paging.PagingData
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.domain.comments.CommentsRepository
import dev.typetype.android.domain.library.Playlist
import dev.typetype.android.feature.menu.DownloadSelectionSheet
import dev.typetype.android.feature.menu.PlaylistPickerSheet
import dev.typetype.android.feature.player.components.CommentsSheet
import kotlinx.coroutines.flow.Flow

@Composable
internal fun PlayerAuxiliarySheets(
    commentsVisible: Boolean,
    onDismissComments: () -> Unit,
    onCommentPreview: (String) -> Unit,
    commentsFlow: Flow<PagingData<Comment>>,
    commentsRepository: CommentsRepository?,
    videoUrl: String,
    controller: MediaController?,
    playlistPickerVisible: Boolean,
    playlists: List<Playlist>,
    playlistActionInFlight: Boolean,
    isInWatchLater: Boolean,
    downloadPickerVisible: Boolean,
    downloadInFlight: Boolean,
    onDismissDownload: () -> Unit,
    onAction: (PlayerAction) -> Unit,
) {
    if (commentsVisible && commentsRepository != null) {
        CommentsSheet(
            pagingFlow = commentsFlow,
            videoUrl = videoUrl,
            commentsRepository = commentsRepository,
            onDismiss = onDismissComments,
            onPreview = onCommentPreview,
            onTimestampClick = {
                controller?.seekTo(it)
                onDismissComments()
            },
        )
    }
    if (playlistPickerVisible) {
        PlaylistPickerSheet(
            playlists = playlists,
            isInFlight = playlistActionInFlight,
            onAddToPlaylist = { onAction(PlayerAction.OnAddToPlaylist(it)) },
            onCreatePlaylist = { onAction(PlayerAction.OnCreatePlaylistAndAdd(it)) },
            onDismiss = { onAction(PlayerAction.OnDismissPlaylistPicker) },
            inWatchLater = isInWatchLater,
            onToggleWatchLater = { onAction(PlayerAction.OnToggleWatchLater) },
        )
    }
    if (downloadPickerVisible) {
        DownloadSelectionSheet(
            isInFlight = downloadInFlight,
            onSelect = {
                onAction(PlayerAction.OnDownload(it))
                onDismissDownload()
            },
            onDismiss = onDismissDownload,
        )
    }
}
