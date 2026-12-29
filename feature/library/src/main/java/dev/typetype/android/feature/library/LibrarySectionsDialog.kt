package dev.typetype.android.feature.library

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R

@Composable
internal fun LibrarySectionsDialog(
    sections: List<LibrarySection>,
    onDismiss: () -> Unit,
    onSave: (List<LibrarySection>) -> Unit,
) {
    var draft by remember(sections) { mutableStateOf(sections) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_sections_title)) },
        text = {
            LazyColumn {
                itemsIndexed(draft, key = { _, section -> section.tab.name }) { index, section ->
                    LibrarySectionRow(
                        section = section,
                        canMoveUp = index > 0,
                        canMoveDown = index < draft.lastIndex,
                        canHide = draft.count { it.visible } > 1,
                        onMove = { by -> draft = draft.moved(index, index + by) },
                        onToggle = { draft = draft.toggled(index) },
                    )
                }
                item {
                    TextButton(onClick = { draft = defaultLibrarySections() }) {
                        Text(stringResource(R.string.library_sections_reset))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text(stringResource(R.string.library_sections_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun LibrarySectionRow(
    section: LibrarySection,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canHide: Boolean,
    onMove: (Int) -> Unit,
    onToggle: () -> Unit,
) {
    val name = libraryTabLabel(section.tab)
    val showLabel = stringResource(R.string.library_sections_show, name)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (section.visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.library_sections_move_up, name))
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.library_sections_move_down, name))
        }
        Switch(
            checked = section.visible,
            onCheckedChange = { onToggle() },
            enabled = !section.visible || canHide,
            modifier = Modifier.semantics { contentDescription = showLabel },
        )
    }
}
