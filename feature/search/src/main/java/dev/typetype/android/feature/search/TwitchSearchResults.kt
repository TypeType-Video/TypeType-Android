package dev.typetype.android.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoGridSkeleton
import dev.typetype.android.core.ui.components.videoGridStyle
import dev.typetype.android.core.ui.theme.RowCellMinWidth
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.menu.rememberVideoMenuScope

@Composable
internal fun TwitchSearchResults(
    query: String,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenCategory: (TwitchCategory) -> Unit,
    viewModel: TwitchSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(query) { viewModel.search(query) }
    TwitchSearchContent(
        state = state,
        menuScope = rememberVideoMenuScope(onOpenChannel),
        onSelect = viewModel::select,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onOpenCategory = onOpenCategory,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
    )
}

@Composable
internal fun TwitchSearchContent(
    state: TwitchSearchState,
    menuScope: VideoMenuScope,
    onSelect: (TwitchSearchKind) -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenCategory: (TwitchCategory) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val page = state.page
    Column(Modifier.fillMaxSize()) {
        SecondaryTabRow(
            selectedTabIndex = state.kind.ordinal,
            containerColor = MaterialTheme.colorScheme.background,
            divider = {},
        ) {
            TwitchSearchKind.entries.forEach { kind ->
                Tab(selected = kind == state.kind, onClick = { onSelect(kind) }, text = { Text(stringResource(kind.labelRes)) })
            }
        }
        when {
            page.isLoading -> VideoGridSkeleton(verticalPadding = Space.md)
            page.errorMessage != null -> AnimatedError(page.errorMessage, requestId = page.errorRequestId, onRetry = onRetry)
            else -> TwitchSearchGrid(state, menuScope, onPlayVideo, onOpenChannel, onOpenCategory, onLoadMore)
        }
    }
}

@Composable
private fun TwitchSearchGrid(
    state: TwitchSearchState,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenCategory: (TwitchCategory) -> Unit,
    onLoadMore: () -> Unit,
) {
    val page = state.page
    val channels = page.channels.filterNot { it.url in menuScope.blockedChannelUrls }
    val lives = page.lives.filterNot(menuScope::isHidden)
    val grid = videoGridStyle()
    val gridState = rememberSaveable(state.query, state.kind, saver = LazyGridState.Saver) { LazyGridState() }
    LazyVerticalGrid(
        columns = when (state.kind) {
            TwitchSearchKind.Channels -> GridCells.Adaptive(RowCellMinWidth)
            TwitchSearchKind.Lives -> grid.cells
            TwitchSearchKind.Categories -> GridCells.Adaptive(CATEGORY_MIN_WIDTH)
        },
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, top = Space.md, bottom = Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        if (channels.isEmpty() && lives.isEmpty() && page.categories.isEmpty()) {
            item(key = "twitch-empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(title = stringResource(R.string.search_no_results, state.query))
            }
        }
        items(channels, key = { "channel-${it.login}" }, contentType = { "channel" }) { channel ->
            TwitchChannelCard(channel, onClick = { onOpenChannel(channel.url) })
        }
        items(lives, key = { "live-${it.url}" }, contentType = { "video" }) { video ->
            VideoCard(
                video = video,
                format = grid.format(),
                onClick = { onPlayVideo(video.url) },
                onChannelClick = { onOpenChannel(video.uploaderUrl) },
            )
        }
        items(page.categories, key = { "category-${it.slug}" }, contentType = { "category" }) { category ->
            TwitchCategoryCard(category, onClick = { onOpenCategory(category) })
        }
        item(key = "twitch-pagination", span = { GridItemSpan(maxLineSpan) }) {
            LazyPaginationFooter(page.cursor, page.isLoadingMore, page.loadMoreError, onLoadMore)
        }
    }
}

private val CATEGORY_MIN_WIDTH = 104.dp
