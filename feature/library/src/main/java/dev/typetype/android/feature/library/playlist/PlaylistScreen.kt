package dev.typetype.android.feature.library.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AlbumHeader
import dev.typetype.android.core.ui.components.AlbumPinnedBar
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LibraryFilterBar
import dev.typetype.android.core.ui.components.LibrarySortMode
import dev.typetype.android.core.ui.components.albumFacts
import dev.typetype.android.core.ui.share.ShareChooserSheet
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.library.PlaylistVideo
import dev.typetype.android.feature.library.LibrarySyncStatusBar
import dev.typetype.android.feature.library.components.rememberVideoMetas
import dev.typetype.android.feature.menu.VideoMenuHandlerViewModel

@Composable
fun PlaylistRoute(
    onNavigateBack: () -> Unit,
    onPlayQueue: (title: String, videos: List<PlaylistVideo>, shuffle: Boolean, startUrl: String?) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    viewModel: PlaylistViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, onNavigateBack) {
        viewModel.events.collect { event ->
            if (event == PlaylistDetailEvent.Deleted) onNavigateBack()
        }
    }
    PlaylistScreen(
        playlistId = state.playlistId,
        title = state.title,
        videos = state.videos,
        isLoading = state.isLoading,
        isRefreshing = state.isRefreshing,
        isReordering = state.isReordering,
        isMutationInFlight = state.isMutationInFlight,
        errorMessage = state.errorMessage,
        errorRequestId = state.errorRequestId,
        onNavigateBack = onNavigateBack,
        onPlayQueue = onPlayQueue,
        onOpenChannel = onOpenChannel,
        onRetry = viewModel::retry,
        onMoveVideo = viewModel::moveVideo,
        onMoveVideoTo = viewModel::moveVideoTo,
        onRenamePlaylist = viewModel::renamePlaylist,
        onDeletePlaylist = viewModel::deletePlaylist,
    )
}

@Composable
internal fun PlaylistScreen(
    playlistId: String,
    title: String,
    videos: List<PlaylistVideo>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    isReordering: Boolean,
    isMutationInFlight: Boolean,
    errorMessage: String?,
    errorRequestId: String?,
    onNavigateBack: () -> Unit,
    onPlayQueue: (title: String, videos: List<PlaylistVideo>, shuffle: Boolean, startUrl: String?) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRetry: () -> Unit,
    onMoveVideo: (videoUrl: String, direction: Int) -> Unit,
    onRenamePlaylist: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onMoveVideoTo: (videoUrl: String, index: Int) -> Unit = { _, _ -> },
) {
    var filter by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(LibrarySortMode.DefaultOrder) }
    val sortOptions = listOf(
        LibrarySortMode.DefaultOrder,
        LibrarySortMode.TitleAZ,
        LibrarySortMode.TitleZA,
    )
    val ordered = remember(videos) { videos.sortedBy { it.position } }
    val filtered = if (filter.isBlank()) {
        ordered
    } else {
        val needle = filter.trim()
        ordered.filter { it.title.contains(needle, ignoreCase = true) }
    }
    val visible = when (sort) {
        LibrarySortMode.TitleAZ -> filtered.sortedBy { it.title.lowercase() }
        LibrarySortMode.TitleZA -> filtered.sortedByDescending { it.title.lowercase() }
        else -> filtered
    }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var reordering by rememberSaveable { mutableStateOf(false) }
    val busy = isLoading || isRefreshing || isReordering || isMutationInFlight
    val canReorder = filter.isBlank() && sort == LibrarySortMode.DefaultOrder && videos.size > 1
    BackHandler(enabled = reordering) { reordering = false }

    // The rows follow the finger at once; the playlist itself is told when the finger lets go.
    val shown = remember(visible) { visible.toMutableStateList() }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reorder = remember(listState, shown) {
        PlaylistReorderState(
            listState = listState,
            scope = scope,
            onLift = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            onSwap = { moving, over ->
                val from = shown.indexOfFirst { it.id == moving }
                val to = shown.indexOfFirst { it.id == over }
                if (from >= 0 && to >= 0) {
                    shown.add(to, shown.removeAt(from))
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onDrop = { moving ->
                val index = shown.indexOfFirst { it.id == moving }
                shown.getOrNull(index)?.let { onMoveVideoTo(it.url, index) }
            },
        )
    }

    // An empty playlist has no video to act on, and so needs nothing of the video menu.
    val menuVm = if (videos.isEmpty()) null else hiltViewModel<VideoMenuHandlerViewModel>()
    val watchedUrls = menuVm?.watchedUrls?.collectAsStateWithLifecycle()?.value.orEmpty()
    if (menuVm != null) VideoMenuSnackbars(menuVm)
    val serverBaseUrl = dev.typetype.android.core.ui.share.LocalServerBaseUrl.current
    var pendingMenu by remember { mutableStateOf<PlaylistVideo?>(null) }
    var shareVideoUrl by remember { mutableStateOf<String?>(null) }
    val metas = if (videos.isEmpty()) {
        emptyMap()
    } else {
        rememberVideoMetas(visible.filter { it.channelAvatarUrl.isBlank() || it.channelName.isBlank() }.map { it.url })
    }

    val doneLeavesAfter = with(LocalDensity.current) { DONE_LEAVES_AFTER.roundToPx() }
    val headGone by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > doneLeavesAfter }
    }
    val moreMenu: @Composable () -> Unit = {
        PlaylistMoreMenu(
            title = title,
            enabled = !isMutationInFlight,
            canReorder = canReorder,
            canFilter = videos.isNotEmpty(),
            onReorder = { reordering = true },
            onFilter = { filtersOpen = !filtersOpen },
            onRename = onRenamePlaylist,
            onDelete = onDeletePlaylist,
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxHeight().widthIn(max = PAGE_MAX_WIDTH),
            contentPadding = PaddingValues(bottom = Space.lg),
        ) {
            item(key = "playlist-header") {
                AlbumHeader(
                    title = title,
                    facts = albumFacts(videos.size, videos.sumOf { it.durationSeconds }),
                    coverUrl = ordered.firstOrNull()?.thumbnailUrl,
                    onPlay = { onPlayQueue(title, ordered, false, null) },
                    onShuffle = { onPlayQueue(title, videos, true, null) },
                    playEnabled = videos.isNotEmpty() && !busy,
                    extra = moreMenu,
                    actions = when {
                        reordering -> {
                            {
                                FilledTonalButton(onClick = { reordering = false }) {
                                    Text(stringResource(R.string.playlist_reorder_done))
                                }
                            }
                        }
                        videos.isEmpty() && !isLoading -> moreMenu
                        else -> null
                    },
                ) {
                    LibrarySyncStatusBar(
                        isRefreshing = isRefreshing || isReordering || isMutationInFlight,
                        errorMessage = errorMessage,
                        requestId = errorRequestId,
                        pendingWriteCount = 0,
                        failedWriteCount = 0,
                        onRetry = onRetry,
                    )
                }
            }
            if (filtersOpen && !reordering && videos.isNotEmpty()) {
                item(key = "playlist-filters") {
                    LibraryFilterBar(
                        query = filter,
                        onQueryChange = { filter = it },
                        sortOptions = sortOptions,
                        selectedSort = sort,
                        onSortChange = { sort = it },
                    )
                }
            }
            when {
                isLoading -> item(key = "playlist-loading") {
                    val loading = stringResource(R.string.state_loading)
                    Box(Modifier.fillMaxWidth().padding(Space.xxl), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
                    }
                }
                shown.isEmpty() -> item(key = "playlist-empty") {
                    EmptyState(
                        title = if (filter.isBlank()) {
                            stringResource(R.string.playlist_empty)
                        } else {
                            stringResource(R.string.library_filter_no_match, filter)
                        },
                        message = stringResource(R.string.playlist_empty_hint).takeIf { filter.isBlank() },
                    )
                }
                else -> items(shown, key = { it.id }, contentType = { TRACK_CONTENT_TYPE }) { video ->
                    PlaylistTrack(
                        video = video,
                        isWatched = video.url in watchedUrls,
                        meta = metas[video.url],
                        reorder = reorder.takeIf { reordering && canReorder },
                        reorderEnabled = !isReordering && !isMutationInFlight,
                        onOpen = { onPlayQueue(title, visible, false, video.url) },
                        onMenu = { pendingMenu = video },
                        onOpenChannel = onOpenChannel,
                        onStep = { direction -> onMoveVideo(video.url, direction) },
                    )
                }
            }
        }

        AlbumPinnedBar(
            title = title,
            scrolled = { if (listState.firstVisibleItemIndex > 0) Int.MAX_VALUE else listState.firstVisibleItemScrollOffset },
            onNavigateBack = onNavigateBack,
        ) {
            // The head carries the same button; this one takes over once it has scrolled away.
            if (reordering && headGone) {
                TextButton(onClick = { reordering = false }) { Text(stringResource(R.string.playlist_reorder_done)) }
            }
        }

        pendingMenu?.takeIf { menuVm != null }?.let { video ->
            PlaylistTrackMenu(
                video = video,
                playlistId = playlistId,
                playlistTitle = title,
                isWatched = video.url in watchedUrls,
                index = ordered.indexOfFirst { it.url == video.url },
                lastIndex = ordered.lastIndex,
                canStep = canReorder && !isReordering,
                menuVm = requireNotNull(menuVm),
                onMoveVideo = onMoveVideo,
                onShare = { shareVideoUrl = video.url },
                onDismiss = { pendingMenu = null },
            )
        }
        shareVideoUrl?.let { videoUrl ->
            ShareChooserSheet(
                serverBaseUrl = serverBaseUrl,
                videoUrl = videoUrl,
                onDismiss = { shareVideoUrl = null },
            )
        }
    }
}

private val PAGE_MAX_WIDTH = 840.dp
private val DONE_LEAVES_AFTER = 220.dp
