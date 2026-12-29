package dev.typetype.android.feature.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.PlaylistRow
import dev.typetype.android.core.ui.theme.RowCellMinWidth
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.publicplaylist.SavedPublicPlaylist

@Composable
fun SavedPlaylistsTab(
    playlists: List<SavedPublicPlaylist>,
    filter: String,
    canSave: Boolean,
    isMutationInFlight: Boolean,
    onOpenPlaylist: (String) -> Unit,
    onRemovePlaylist: (String) -> Unit,
) {
    var pendingRemoval by remember { mutableStateOf<SavedPublicPlaylist?>(null) }
    if (playlists.isEmpty()) {
        EmptyTab(
            emptyMessageFor(
                filter,
                stringResource(
                    if (canSave) R.string.library_empty_saved_playlists
                    else R.string.library_saved_playlists_sign_in,
                ),
            ),
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = RowCellMinWidth),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Space.xs, vertical = Space.xs),
        ) {
            items(playlists, key = { it.id }) { playlist ->
                PlaylistRow(
                    title = playlist.title,
                    coverUrl = playlist.thumbnailUrl,
                    caption = playlist.uploaderName,
                    onClick = { onOpenPlaylist(playlist.url) },
                    contentPadding = PaddingValues(start = Space.lg, top = Space.sm, bottom = Space.sm, end = Space.xs),
                ) {
                    IconButton(onClick = { pendingRemoval = playlist }, enabled = !isMutationInFlight) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkRemove,
                            contentDescription = stringResource(
                                R.string.library_remove_saved_playlist_accessibility,
                                playlist.title,
                            ),
                        )
                    }
                }
            }
        }
    }

    pendingRemoval?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(R.string.library_remove_saved_playlist_title)) },
            text = { Text(stringResource(R.string.library_remove_saved_playlist_message, playlist.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoval = null
                        onRemovePlaylist(playlist.id)
                    },
                ) {
                    Text(stringResource(R.string.library_remove_saved_playlist_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
