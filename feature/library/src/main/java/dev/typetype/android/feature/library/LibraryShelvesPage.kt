package dev.typetype.android.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.paging.compose.collectAsLazyPagingItems
import dev.typetype.android.core.ui.components.LibrarySortMode

/** The front page of the library when every shelf shares one page. It reads what the library already loaded. */
@Composable
internal fun LibraryShelvesPage(
    state: LibraryState,
    viewModel: LibraryViewModel,
    tabs: List<LibraryTab>,
    onOpenShelf: (LibraryTab) -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenPublicPlaylist: (String) -> Unit,
) {
    // Coming back from a filtered history, the shelf shows the latest videos again.
    LaunchedEffect(viewModel) { viewModel.updateHistoryQuery("", defaultSortFor(LibraryTab.History), null) }
    val history = viewModel.historyPagingData.collectAsLazyPagingItems()
    val (_, watchedUrls) = rememberLibraryMenuHandler()
    Column(Modifier.fillMaxSize()) {
        LibrarySyncStatusBar(
            isRefreshing = state.isLoading,
            errorMessage = state.errorMessage,
            requestId = state.syncRequestId,
            pendingWriteCount = state.pendingWriteCount,
            failedWriteCount = state.failedWriteCount,
            onRetry = { viewModel.onAction(LibraryAction.OnRetry) },
        )
        LibraryShelves(
            state = state,
            history = history,
            tabs = tabs,
            watchedUrls = watchedUrls,
            onOpenShelf = onOpenShelf,
            onPlayVideo = onPlayVideo,
            onOpenPlaylist = onOpenPlaylist,
            onOpenPublicPlaylist = onOpenPublicPlaylist,
        )
    }
}
