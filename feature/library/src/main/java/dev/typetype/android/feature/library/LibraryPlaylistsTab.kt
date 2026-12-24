package dev.typetype.android.feature.library

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.library.Playlist

@Composable
fun PlaylistsTab(
    playlists: List<Playlist>,
    filter: String,
    isMutationInFlight: Boolean,
    onOpenPlaylist: (playlistId: String) -> Unit,
    onCreatePlaylist: (name: String) -> Unit,
    onRenamePlaylist: (playlistId: String, name: String) -> Unit,
    onDeletePlaylist: (playlistId: String) -> Unit,
    creating: Boolean = false,
    onCreatingShown: () -> Unit = {},
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    var dialog by remember { mutableStateOf<PlaylistDialog?>(null) }
    LaunchedEffect(creating) {
        if (creating) {
            dialog = PlaylistDialog.Create
            onCreatingShown()
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            Box(modifier = Modifier.weight(1f)) {
                EmptyTab(
                    message = emptyMessageFor(filter, stringResource(R.string.library_empty_playlists)),
                    actionLabel = stringResource(R.string.library_playlist_create).takeIf { filter.isBlank() },
                    onAction = { dialog = PlaylistDialog.Create },
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = Space.xs, vertical = Space.xs),
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistListCard(
                        playlist = playlist,
                        serverBaseUrl = serverBaseUrl,
                        actionsEnabled = !isMutationInFlight,
                        onClick = { onOpenPlaylist(playlist.id) },
                        onRename = { dialog = PlaylistDialog.Rename(playlist) },
                        onDelete = { dialog = PlaylistDialog.Delete(playlist) },
                    )
                }
            }
        }
    }

    when (val pending = dialog) {
        PlaylistDialog.Create -> PlaylistNameDialog(
            title = stringResource(R.string.playlist_picker_new_title),
            initialName = "",
            confirmLabel = stringResource(R.string.library_playlist_create_action),
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                onCreatePlaylist(it)
            },
        )
        is PlaylistDialog.Rename -> PlaylistNameDialog(
            title = stringResource(R.string.library_playlist_rename_title),
            initialName = pending.playlist.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                onRenamePlaylist(pending.playlist.id, it)
            },
        )
        is PlaylistDialog.Delete -> PlaylistDeleteDialog(
            playlistName = pending.playlist.name,
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                onDeletePlaylist(pending.playlist.id)
            },
        )
        null -> Unit
    }
}

@Composable
private fun PlaylistListCard(
    playlist: Playlist,
    serverBaseUrl: String?,
    actionsEnabled: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val countLabel = pluralStringResource(
        R.plurals.playlist_card_video_count,
        playlist.videoCount,
        playlist.videoCount,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(start = Space.lg, top = Space.sm, bottom = Space.sm, end = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Box(
            modifier = Modifier
                .width(COVER_WIDTH)
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            val cover = playlist.videos.firstOrNull()?.thumbnailUrl
            if (cover.isNullOrBlank()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PlaylistActionsMenu(
            expanded = menuExpanded,
            enabled = actionsEnabled,
            onExpand = { menuExpanded = true },
            onDismiss = { menuExpanded = false },
            onRename = onRename,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun PlaylistActionsMenu(
    expanded: Boolean,
    enabled: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        IconButton(onClick = onExpand, enabled = enabled) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.library_playlist_more_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_playlist_rename)) },
                onClick = {
                    onDismiss()
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_playlist_delete)) },
                onClick = {
                    onDismiss()
                    onDelete()
                },
            )
        }
    }
}

private sealed interface PlaylistDialog {
    data object Create : PlaylistDialog
    data class Rename(val playlist: Playlist) : PlaylistDialog
    data class Delete(val playlist: Playlist) : PlaylistDialog
}

private val COVER_WIDTH = 132.dp
