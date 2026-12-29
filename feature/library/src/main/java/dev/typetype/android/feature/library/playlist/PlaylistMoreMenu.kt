package dev.typetype.android.feature.library.playlist

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.feature.library.PlaylistDeleteDialog
import dev.typetype.android.feature.library.PlaylistNameDialog

/** The few things done to a playlist as a whole, behind one button beside "Play". */
@Composable
internal fun PlaylistMoreMenu(
    title: String,
    enabled: Boolean,
    canReorder: Boolean,
    canFilter: Boolean,
    onReorder: () -> Unit,
    onFilter: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuExpanded = true }, enabled = enabled) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.library_playlist_more_actions))
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            val choose = { action: () -> Unit ->
                menuExpanded = false
                action()
            }
            if (canReorder) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_reorder)) },
                    onClick = { choose(onReorder) },
                )
            }
            if (canFilter) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.library_filter_toggle)) },
                    onClick = { choose(onFilter) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_playlist_rename)) },
                onClick = { choose { showRenameDialog = true } },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_playlist_delete)) },
                onClick = { choose { showDeleteDialog = true } },
            )
        }
    }

    if (showRenameDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.library_playlist_rename_title),
            initialName = title,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { showRenameDialog = false },
            onConfirm = {
                showRenameDialog = false
                onRename(it)
            },
        )
    }
    if (showDeleteDialog) {
        PlaylistDeleteDialog(
            playlistName = title,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
        )
    }
}
