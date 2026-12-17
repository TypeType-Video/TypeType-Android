package dev.typetype.android.feature.library

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R

@Composable
fun LibraryTabs(
    selectedTab: LibraryTab,
    onTabSelect: (LibraryTab) -> Unit,
    tabs: List<LibraryTab> = LibraryTab.entries,
    onEditTabs: (() -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SecondaryScrollableTabRow(
            selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 0.dp,
            modifier = Modifier.weight(1f),
        ) {
            tabs.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onTabSelect(tab) },
                    text = { Text(text = libraryTabLabel(tab)) },
                )
            }
        }
        if (onEditTabs != null) {
            IconButton(onClick = onEditTabs) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.library_sections_title))
            }
        }
    }
}

@Composable
internal fun libraryTabLabel(tab: LibraryTab): String = when (tab) {
    LibraryTab.History -> stringResource(R.string.library_tab_history)
    LibraryTab.Favorites -> stringResource(R.string.library_tab_favorites)
    LibraryTab.WatchLater -> stringResource(R.string.library_tab_watch_later)
    LibraryTab.Playlists -> stringResource(R.string.library_tab_playlists)
    LibraryTab.SavedPlaylists -> stringResource(R.string.library_tab_saved_playlists)
}
