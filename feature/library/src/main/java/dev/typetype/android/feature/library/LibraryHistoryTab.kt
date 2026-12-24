package dev.typetype.android.feature.library

import androidx.compose.runtime.CompositionLocalProvider
import dev.typetype.android.core.ui.prewarm.LocalPlaybackPrewarm
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedLoader
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.VideoMoreActionsButton
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.library.VideoMeta
import dev.typetype.android.feature.library.components.rememberVideoMetas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

private const val LOAD_MORE_THRESHOLD = 8

@Composable
fun HistoryTab(
    pagingData: Flow<PagingData<HistoryItem>>,
    filter: String,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onPlayNext: (HistoryItem) -> Unit,
    onAddToQueue: (HistoryItem) -> Unit,
    onRemove: (HistoryItem) -> Unit,
    onLoadMore: () -> Unit,
) {
    val items = pagingData.collectAsLazyPagingItems()
    var pendingRemoval by remember { mutableStateOf<HistoryItem?>(null) }
    if (items.itemCount == 0 && isRefreshing) {
        FullScreenLoader()
        return
    }
    if (items.itemCount == 0 && !hasMore) {
        EmptyTab(emptyMessageFor(filter, stringResource(R.string.library_empty_history)))
        return
    }
    val urlsMissingInfo = (0 until items.itemCount).mapNotNull(items::peek)
        .filter { it.channelAvatarUrl.isBlank() }
        .map { it.url }
    val metas = rememberVideoMetas(urlsMissingInfo)
    val gridState = rememberLazyGridState()
    val shouldLoadMore by remember(items.itemCount, hasMore, isLoadingMore) {
        derivedStateOf {
            if (!hasMore || isLoadingMore) {
                false
            } else if (items.itemCount <= LOAD_MORE_THRESHOLD) {
                true
            } else {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                lastVisible >= items.itemCount - LOAD_MORE_THRESHOLD
            }
        }
    }
    LaunchedEffect(gridState, items.itemCount, hasMore, isLoadingMore) {
        snapshotFlow { shouldLoadMore }
            .distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 400.dp),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Space.md, vertical = Space.xs),
    ) {
        items(
            count = items.itemCount,
            key = { index -> items.peek(index)?.id ?: "history-$index" },
            contentType = { "history-video" },
        ) { index ->
            items[index]?.let { item ->
                HistoryRow(
                    item = item,
                    meta = metas[item.url],
                    onClick = { onPlayVideo(item.url) },
                    onOpenChannel = onOpenChannel,
                    onPlayNext = { onPlayNext(item) },
                    onAddToQueue = { onAddToQueue(item) },
                    onRemove = { pendingRemoval = item },
                )
            }
        }
        if (isLoadingMore) {
            item(key = "history-load-more", span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(Space.lg), contentAlignment = Alignment.Center) {
                    AnimatedLoader(size = 56.dp)
                }
            }
        }
    }
    pendingRemoval?.let { item ->
        HistoryRemovalDialog(
            title = item.title,
            onConfirm = {
                pendingRemoval = null
                onRemove(item)
            },
            onDismiss = { pendingRemoval = null },
        )
    }
}

@Composable
private fun HistoryRow(
    item: HistoryItem,
    meta: VideoMeta?,
    onClick: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onRemove: () -> Unit,
) {
    val channelUrl = item.channelUrl.ifBlank { meta?.channelUrl.orEmpty() }
    // The history never asked the server to prepare a video before a press, and it still does not.
    CompositionLocalProvider(LocalPlaybackPrewarm provides null) {
        VideoCard(
            video = Video(
                id = item.id,
                url = item.url,
                title = item.title,
                thumbnailUrl = item.thumbnailUrl,
                uploaderName = item.channelName,
                uploaderUrl = channelUrl,
                uploaderAvatarUrl = item.channelAvatarUrl.ifBlank { meta?.channelAvatarUrl.orEmpty() },
                uploaderVerified = false,
                durationSeconds = item.durationSeconds,
                isLive = false,
                viewCount = -1L,
                uploadedAtMillis = 0L,
                isShortFormContent = false,
                shortDescription = null,
            ),
            format = VideoCardFormat.Row,
            details = listOfNotNull(item.channelName.takeIf(String::isNotBlank), Formats.day(item.watchedAtMillis)),
            onClick = onClick,
            onChannelClick = if (channelUrl.isNotBlank()) ({ onOpenChannel(channelUrl) }) else null,
            action = {
                HistoryQueueMenu(
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onOpenChannel = if (channelUrl.isNotBlank()) ({ onOpenChannel(channelUrl) }) else null,
                    onRemove = onRemove,
                )
            },
            modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.md),
        )
    }
}

@Composable
private fun HistoryQueueMenu(
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenChannel: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        VideoMoreActionsButton(onClick = { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.video_menu_play_next)) },
                leadingIcon = { Icon(Icons.Filled.SkipNext, contentDescription = null) },
                onClick = {
                    expanded = false
                    onPlayNext()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.video_menu_add_to_queue)) },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null)
                },
                onClick = {
                    expanded = false
                    onAddToQueue()
                },
            )
            if (onOpenChannel != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.video_menu_open_channel)) },
                    leadingIcon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onOpenChannel()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.video_menu_unmark_as_watched)) },
                leadingIcon = {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                },
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
        }
    }
}
