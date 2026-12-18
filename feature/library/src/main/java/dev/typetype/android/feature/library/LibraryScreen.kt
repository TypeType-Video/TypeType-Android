package dev.typetype.android.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.LibraryFilterBar
import dev.typetype.android.core.ui.components.LibrarySortMode
import dev.typetype.android.domain.library.HistoryDateRange
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.playback.toPlaybackQueueEntry
import dev.typetype.android.feature.menu.blockVideoUrl
import dev.typetype.android.feature.menu.clearWatchHistory
import dev.typetype.android.feature.menu.removeFavoriteUrl
import dev.typetype.android.feature.menu.removeHistoryUrl
import dev.typetype.android.feature.menu.removeWatchLaterUrl
import dev.typetype.android.feature.menu.toggleWatchedUrl
import kotlinx.coroutines.flow.Flow

@Composable
fun LibraryRoute(
    initialTab: LibraryTab? = null,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit = {},
    onOpenPublicPlaylist: (playlistUrl: String) -> Unit = {},
    onOpenChannel: (channelUrl: String) -> Unit = {},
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
    )
}

@Composable
fun LibraryScreen(
    state: LibraryState,
    historyPagingData: Flow<PagingData<HistoryItem>>,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit,
    onOpenPublicPlaylist: (playlistUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onAction: (LibraryAction) -> Unit,
    onHistoryQueryChange: (String, LibrarySortMode, HistoryDateRange?) -> Unit,
    tabs: List<LibraryTab> = LibraryTab.entries,
    onEditTabs: (() -> Unit)? = null,
) {
    var filter by rememberSaveable(state.selectedTab) { mutableStateOf("") }
    var sort by rememberSaveable(state.selectedTab) {
        mutableStateOf(defaultSortFor(state.selectedTab))
    }
    var historyDateSelectionName by rememberSaveable {
        mutableStateOf(HistoryDateSelection.All.name)
    }
    var selectedHistoryDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    val historyDateSelection = HistoryDateSelection.valueOf(historyDateSelectionName)
    val historyRange = historyDateRange(historyDateSelection, selectedHistoryDateMillis)
    LaunchedEffect(state.selectedTab, filter, sort, historyRange) {
        if (state.selectedTab == LibraryTab.History) {
            onHistoryQueryChange(filter, sort, historyRange)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LibraryTabs(
            selectedTab = state.selectedTab,
            onTabSelect = { onAction(LibraryAction.OnTabSelect(it)) },
            tabs = tabs,
            onEditTabs = onEditTabs,
        )

        if (state.shouldShowInitialLoader()) {
            FullScreenLoader()
            return
        }

        LibrarySyncStatusBar(
            isRefreshing = state.isLoading,
            lastSuccessfulSyncAtMillis = state.lastSuccessfulSyncAtMillis,
            errorMessage = state.errorMessage,
            requestId = state.syncRequestId,
            pendingWriteCount = state.pendingWriteCount,
            failedWriteCount = state.failedWriteCount,
            onRetry = { onAction(LibraryAction.OnRetry) },
        )

        LibraryFilterBar(
            query = filter,
            onQueryChange = { filter = it },
            sortOptions = sortOptionsFor(state.selectedTab),
            selectedSort = sort,
            onSortChange = { sort = it },
        )

        val menuHandler = when (state.selectedTab) {
            LibraryTab.History,
            LibraryTab.Favorites,
            LibraryTab.WatchLater,
            -> rememberLibraryMenuHandler()
            LibraryTab.Playlists,
            LibraryTab.SavedPlaylists,
            -> null
        }
        val menuVm = menuHandler?.first
        val watchedUrls = menuHandler?.second.orEmpty()

        if (state.selectedTab == LibraryTab.History) {
            HistoryDateFilterBar(
                selection = historyDateSelection,
                selectedDateMillis = selectedHistoryDateMillis,
                canClearHistory = state.historyItemCount > 0,
                onSelectionChange = { selection, dateMillis ->
                    historyDateSelectionName = selection.name
                    selectedHistoryDateMillis = dateMillis
                },
                onClearHistory = requireNotNull(menuVm)::clearWatchHistory,
            )
        }

        when (state.selectedTab) {
            LibraryTab.History -> requireNotNull(menuVm).let { handler ->
                HistoryTab(
                    pagingData = historyPagingData,
                    filter = filter,
                    isRefreshing = state.isLoading,
                    isLoadingMore = state.isLoadingMoreHistory,
                    hasMore = state.historyHasMore,
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    onPlayNext = { handler.playNext(it.toPlaybackQueueEntry()) },
                    onAddToQueue = { handler.addToQueue(it.toPlaybackQueueEntry()) },
                    onRemove = { handler.removeHistoryUrl(it.url) },
                    onLoadMore = { onAction(LibraryAction.OnLoadMoreHistory) },
                )
            }
            LibraryTab.Favorites -> requireNotNull(menuVm).let { handler ->
                PlaylistContextTab(
                    items = sortPlaylistVideos(filterPlaylistVideos(state.favorites, filter), sort),
                    filter = filter,
                    emptyDefault = stringResource(R.string.library_empty_favorites),
                    watchedUrls = watchedUrls,
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    onPlayNext = { handler.playNext(it.toPlaybackQueueEntry()) },
                    onAddToQueue = { handler.addToQueue(it.toPlaybackQueueEntry()) },
                    buildRemoveLabel = {
                        stringResource(R.string.playlist_action_remove_from_favorites)
                    },
                    onRemove = { video -> handler.removeFavoriteUrl(video.url) },
                    onToggleWatched = { video, isWatched ->
                        handler.toggleWatchedUrl(
                            videoUrl = video.url,
                            title = video.title,
                            thumbnail = video.thumbnailUrl,
                            duration = video.durationSeconds,
                            isCurrentlyWatched = isWatched,
                        )
                    },
                    onBlockVideo = { video -> handler.blockVideoUrl(video.url) },
                )
            }
            LibraryTab.WatchLater -> requireNotNull(menuVm).let { handler ->
                PlaylistContextTab(
                    items = sortPlaylistVideos(filterPlaylistVideos(state.watchLater, filter), sort),
                    filter = filter,
                    emptyDefault = stringResource(R.string.library_empty_watch_later),
                    watchedUrls = watchedUrls,
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    onPlayNext = { handler.playNext(it.toPlaybackQueueEntry()) },
                    onAddToQueue = { handler.addToQueue(it.toPlaybackQueueEntry()) },
                    buildRemoveLabel = {
                        stringResource(R.string.playlist_action_remove_from_watch_later)
                    },
                    onRemove = { video -> handler.removeWatchLaterUrl(video.url) },
                    onToggleWatched = { video, isWatched ->
                        handler.toggleWatchedUrl(
                            videoUrl = video.url,
                            title = video.title,
                            thumbnail = video.thumbnailUrl,
                            duration = video.durationSeconds,
                            isCurrentlyWatched = isWatched,
                        )
                    },
                    onBlockVideo = { video -> handler.blockVideoUrl(video.url) },
                )
            }
            LibraryTab.Playlists -> PlaylistsTab(
                playlists = sortPlaylists(filterPlaylists(state.playlists, filter), sort),
                filter = filter,
                isMutationInFlight = state.isPlaylistMutationInFlight,
                onOpenPlaylist = onOpenPlaylist,
                onCreatePlaylist = { onAction(LibraryAction.OnCreatePlaylist(it)) },
                onRenamePlaylist = { playlistId, name ->
                    onAction(LibraryAction.OnRenamePlaylist(playlistId, name))
                },
                onDeletePlaylist = { onAction(LibraryAction.OnDeletePlaylist(it)) },
            )
            LibraryTab.SavedPlaylists -> SavedPlaylistsTab(
                playlists = sortSavedPlaylists(
                    filterSavedPlaylists(state.savedPlaylists, filter),
                    sort,
                ),
                filter = filter,
                canSave = state.canSavePublicPlaylists,
                isMutationInFlight = state.isSavedPlaylistMutationInFlight,
                onOpenPlaylist = onOpenPublicPlaylist,
                onRemovePlaylist = {
                    onAction(LibraryAction.OnRemoveSavedPlaylist(it))
                },
            )
        }
    }
}
