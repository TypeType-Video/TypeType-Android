package dev.typetype.android.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.StayAtTop
import dev.typetype.android.core.ui.components.VideoCardSkeleton
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.components.videoGridStyle
import dev.typetype.android.core.ui.theme.Space

@Composable
fun LiveRouteScreen(
    viewModel: LiveViewModel,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LiveContent(
        state = state,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onRetry = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onSearch = viewModel::search,
        onSelectCategory = viewModel::selectCategory,
        onToggleLanguage = viewModel::toggleLanguage,
        onClearLanguages = viewModel::clearLanguages,
    )
}

/**
 * The lives, in the order someone looks for them: the channels they follow, the broadcasts they left unfinished, who
 * of theirs is live, then everything else on Twitch. Searching and narrowing wait behind two buttons until they are asked for.
 */
@Composable
internal fun LiveContent(
    state: LiveState,
    onPlayVideo: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenChannel: (String) -> Unit = {},
    onLoadMore: () -> Unit,
    onSearch: (String) -> Unit = {},
    onSelectCategory: (String?) -> Unit = {},
    onToggleLanguage: (String) -> Unit = {},
    onClearLanguages: () -> Unit = {},
) {
    var searchOpen by rememberSaveable { mutableStateOf(state.query.isNotBlank()) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val grid = videoGridStyle()
    // Without a followed live, the poster is the first live of Twitch.
    val posterFromTwitch = state.followed.isEmpty()
    // A followed channel that is live is shown once, above: not again among the lives of Twitch, nor as the
    // broadcast it is still recording.
    val followedUrls = remember(state.followed) { state.followed.map { it.url }.toSet() }
    // The list of followed channels does not tell who is live: the list of their lives does.
    val channels = remember(state.followed, state.followedChannels) {
        state.followed + state.followedChannels.filterNot { it.url in followedUrls }
    }
    val replays = remember(state.replays, state.unfinished, followedUrls) {
        val begun = state.unfinished.map { it.url }.toSet()
        state.replays.filterNot { it.url in begun || it.isLive && it.uploaderUrl in followedUrls }
    }
    val videos = remember(state.videos, followedUrls) { state.videos.filterNot { it.url in followedUrls } }
    val clearFilters = {
        onSelectCategory(null)
        onClearLanguages()
    }
    // The followed channels answer after the lives of Twitch: the page stays at its start when they come in above.
    val gridState = rememberLazyGridState()
    gridState.StayAtTop(listOf(channels.isNotEmpty(), state.unfinished.isNotEmpty(), state.followed.firstOrNull()?.url, replays.isNotEmpty()))
    LazyVerticalGrid(
        columns = grid.cells,
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, top = Space.sm, bottom = Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        if (channels.isNotEmpty()) {
            item(key = "followed-channels", span = { GridItemSpan(maxLineSpan) }) {
                LiveChannelRail(channels, onOpenChannel, Modifier.bleed(Space.edge))
            }
        }
        if (state.unfinished.isNotEmpty()) {
            item(key = "unfinished", span = { GridItemSpan(maxLineSpan) }) {
                LiveUnfinished(state.unfinished, onPlayVideo, onOpenChannel)
            }
        }
        if (state.followed.isNotEmpty()) {
            item(key = "followed-header", span = { GridItemSpan(maxLineSpan) }) {
                LiveRowTitle(stringResource(R.string.live_channel_live_now))
            }
        }
        items(state.followed, key = { "followed-${it.url}" }, contentType = { "live-video" }) { channel ->
            channel.live?.let { LiveCard(it, grid.format(), onPlayVideo, onOpenChannel, followedLiveDetails(channel)) }
        }
        if (replays.isNotEmpty()) {
            item(key = "replays", span = { GridItemSpan(maxLineSpan) }) {
                LiveReplays(replays, onPlayVideo, onOpenChannel)
            }
        }
        item(key = "live-header", span = { GridItemSpan(maxLineSpan) }) {
            LiveSectionHeader(
                title = stringResource(R.string.live_popular),
                searchOpen = searchOpen,
                filterCount = state.activeFilterCount(),
                onToggleSearch = {
                    if (searchOpen) onSearch("")
                    searchOpen = !searchOpen
                },
                onOpenFilters = { filtersOpen = true },
            )
        }
        if (searchOpen) {
            item(key = "live-search", span = { GridItemSpan(maxLineSpan) }) { LiveSearchField(state.query, onSearch) }
            items(state.channels, key = { "channel-${it.login}" }, span = { GridItemSpan(maxLineSpan) }) { channel ->
                LiveChannelRow(channel, onOpen = { onOpenChannel(channel.url) })
            }
        }
        if (state.activeFilterCount() > 0) {
            item(key = "live-active-filters", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.bleed(Space.edge)) {
                    ActiveLiveFilters(state.categoryName(), state.languages, { onSelectCategory(null) }, onToggleLanguage)
                }
            }
        }
        when {
            state.errorMessage != null && videos.isEmpty() -> item(key = "live-error", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedError(message = state.errorMessage, requestId = state.errorRequestId, onRetry = onRetry)
            }
            state.isLoading && videos.isEmpty() -> items(SKELETONS, key = { "live-skeleton-$it" }) {
                VideoCardSkeleton(grid.format())
            }
            videos.isEmpty() -> item(key = "live-empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    title = stringResource(R.string.live_empty),
                    message = stringResource(R.string.live_empty_filtered).takeIf { state.activeFilterCount() > 0 },
                    actionLabel = stringResource(R.string.live_filters_reset).takeIf { state.activeFilterCount() > 0 },
                    onAction = clearFilters,
                )
            }
        }
        itemsIndexed(
            items = videos,
            key = { _, video -> video.url },
            contentType = { _, _ -> "live-video" },
        ) { index, video ->
            LiveCard(
                video = video,
                format = grid.format(leads = index == 0 && posterFromTwitch),
                onPlayVideo = onPlayVideo,
                onOpenChannel = onOpenChannel,
            )
        }
        item(key = "live-pagination", span = { GridItemSpan(maxLineSpan) }) {
            LazyPaginationFooter(
                continuationKey = state.cursor,
                isLoading = state.isLoadingMore,
                hasError = state.loadMoreError,
                onLoadMore = onLoadMore,
            )
        }
    }
    if (filtersOpen) {
        LiveFiltersSheet(
            state = state,
            onSelectCategory = onSelectCategory,
            onToggleLanguage = onToggleLanguage,
            onClearLanguages = onClearLanguages,
            onReset = clearFilters,
            onDismiss = { filtersOpen = false },
        )
    }
}

private const val SKELETONS = 6
