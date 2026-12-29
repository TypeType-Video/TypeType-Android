package dev.typetype.android.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.TopBarExtras
import dev.typetype.android.domain.preferences.LibraryPresentation

@Composable
fun LibraryRoute(
    initialTab: LibraryTab? = null,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit = {},
    onOpenPublicPlaylist: (playlistUrl: String) -> Unit = {},
    onOpenChannel: (channelUrl: String) -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
    sectionsViewModel: LibrarySectionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections by sectionsViewModel.sections.collectAsStateWithLifecycle()
    var openedOnFirstSection by rememberSaveable { mutableStateOf(false) }
    var editingSections by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialTab) {
        initialTab?.let { viewModel.onAction(LibraryAction.OnTabSelect(it)) }
    }
    LaunchedEffect(sections) {
        val visible = sections?.visibleTabs() ?: return@LaunchedEffect
        val target = if (openedOnFirstSection || initialTab != null) viewModel.state.value.selectedTab else visible.first()
        openedOnFirstSection = true
        viewModel.onAction(LibraryAction.OnTabSelect(target.takeIf { it in visible } ?: visible.first()))
    }
    if (editingSections) {
        sections?.let { current ->
            LibrarySectionsDialog(
                sections = current,
                onDismiss = { editingSections = false },
                onSave = {
                    sectionsViewModel.save(it)
                    editingSections = false
                },
            )
        }
    }
    var showFilters by rememberSaveable(state.selectedTab) { mutableStateOf(false) }
    var creatingPlaylist by remember { mutableStateOf(false) }
    val presentation by sectionsViewModel.presentation.collectAsStateWithLifecycle()
    var insideShelf by rememberSaveable { mutableStateOf(initialTab != null) }
    val onShelves = presentation == LibraryPresentation.Shelves && !insideShelf
    BackHandler(enabled = presentation == LibraryPresentation.Shelves && insideShelf) { insideShelf = false }
    val hasDownloads by hiltViewModel<DownloadsShortcutViewModel>().hasDownloads.collectAsStateWithLifecycle()
    TopBarExtras(
        actions = {
            if (hasDownloads) {
                IconButton(onClick = onOpenDownloads) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = stringResource(R.string.settings_storage_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onShelves) return@TopBarExtras
            if (state.selectedTab == LibraryTab.Playlists) {
                IconButton(onClick = { creatingPlaylist = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.library_playlist_create))
                }
            }
            IconButton(
                onClick = { showFilters = !showFilters },
                modifier = Modifier.semantics { selected = showFilters },
            ) {
                Icon(
                    imageVector = Icons.Outlined.FilterList,
                    contentDescription = stringResource(R.string.library_filter_toggle),
                    tint = if (showFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
    if (presentation == null) return
    if (onShelves) {
        LibraryShelvesPage(
            state = state,
            viewModel = viewModel,
            tabs = sections?.visibleTabs() ?: LibraryTab.entries,
            onOpenShelf = { tab ->
                viewModel.onAction(LibraryAction.OnTabSelect(tab))
                insideShelf = true
            },
            onPlayVideo = onPlayVideo,
            onOpenPlaylist = onOpenPlaylist,
            onOpenPublicPlaylist = onOpenPublicPlaylist,
        )
        return
    }
    LibraryScreen(
        state = state,
        historyPagingData = viewModel.historyPagingData,
        onPlayVideo = onPlayVideo,
        onOpenPlaylist = onOpenPlaylist,
        onOpenPublicPlaylist = onOpenPublicPlaylist,
        onOpenChannel = onOpenChannel,
        onAction = viewModel::onAction,
        onHistoryQueryChange = viewModel::updateHistoryQuery,
        tabs = sections?.visibleTabs() ?: LibraryTab.entries,
        onEditTabs = { editingSections = true },
        showFilters = showFilters,
        creatingPlaylist = creatingPlaylist,
        onCreatingPlaylistShown = { creatingPlaylist = false },
    )
}
