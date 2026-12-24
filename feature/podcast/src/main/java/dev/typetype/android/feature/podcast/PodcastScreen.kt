package dev.typetype.android.feature.podcast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AlbumPinnedBar
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.menu.rememberVideoMenuScope

@Composable
fun PodcastRoute(
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onPlayQueue: (String, List<Video>, Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    viewModel: PodcastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PodcastScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onPlayQueue = onPlayQueue,
        onOpenChannel = onOpenChannel,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastScreen(
    state: PodcastState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onPlayQueue: (String, List<Video>, Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (PodcastAction) -> Unit,
) {
    when {
        state.podcast != null -> PodcastContent(
            state = state,
            onNavigateBack = onNavigateBack,
            onPlayVideo = onPlayVideo,
            onPlayQueue = onPlayQueue,
            onOpenChannel = onOpenChannel,
            onLoadMore = { onAction(PodcastAction.OnLoadMore) },
        )
        else -> Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.padding(horizontal = Space.xs)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (state.errorMessage != null) {
                    AnimatedError(
                        message = state.errorMessage,
                        requestId = state.errorRequestId,
                        onRetry = { onAction(PodcastAction.OnRetry) },
                    )
                } else {
                    FullScreenLoader()
                }
            }
        }
    }
}

@Composable
private fun PodcastContent(
    state: PodcastState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onPlayQueue: (String, List<Video>, Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    PodcastContentGrid(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onPlayQueue = onPlayQueue,
        onOpenChannel = onOpenChannel,
        onLoadMore = onLoadMore,
        menuScope = rememberVideoMenuScope(onOpenChannel),
    )
}

@Composable
internal fun PodcastContentGrid(
    state: PodcastState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onPlayQueue: (String, List<Video>, Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onLoadMore: () -> Unit,
    menuScope: VideoMenuScope,
) {
    val podcast = requireNotNull(state.podcast)
    val episodes = state.episodes.filterNot(menuScope::isHidden)
    val gridState = rememberLazyGridState()
    // A podcast made by one channel already names it once, under the title.
    val oneChannel = episodes.isNotEmpty() && episodes.all { it.uploaderName == podcast.uploaderName }
    val header: @Composable () -> Unit = {
        PodcastHeader(
            podcast = podcast,
            loadedCount = episodes.size,
            loadedSeconds = episodes.sumOf { it.durationSeconds },
            hasMore = state.nextPage != null,
            onPlay = { onPlayQueue(podcast.title, episodes, false) },
            onShuffle = { onPlayQueue(podcast.title, episodes, true) },
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= 840.dp && maxHeight >= 480.dp
        Row(Modifier.fillMaxSize()) {
            if (twoPane) {
                Column(Modifier.width(PANE_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState())) { header() }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 360.dp),
                state = gridState,
                modifier = Modifier.weight(1f).fillMaxHeight().then(if (twoPane) Modifier.statusBarsPadding() else Modifier),
                contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
                horizontalArrangement = Arrangement.spacedBy(Space.lg),
                verticalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                if (!twoPane) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "podcast-header") {
                        Box(Modifier.bleed(Space.edge)) { header() }
                    }
                }
                items(episodes, key = { it.url }, contentType = { "podcast-episode" }) { episode ->
                    VideoCard(
                        video = episode,
                        format = VideoCardFormat.Row,
                        showChannel = !oneChannel,
                        onClick = { onPlayVideo(episode.url) },
                        onChannelClick = episode.uploaderUrl.takeIf(String::isNotBlank)?.let { url ->
                            { onOpenChannel(url) }
                        },
                        onMenuAction = { action -> menuScope.onAction(action, episode) },
                        menuItemState = menuScope.stateFor(episode),
                    )
                }
                if (episodes.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(title = stringResource(R.string.podcast_empty))
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "podcast-pagination") {
                    PodcastPagination(
                        cursor = state.nextPage,
                        loading = state.isLoadingMore,
                        failed = state.loadMoreError,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
        AlbumPinnedBar(
            title = podcast.title,
            scrolled = {
                when {
                    twoPane -> 0
                    gridState.firstVisibleItemIndex > 0 -> Int.MAX_VALUE
                    else -> gridState.firstVisibleItemScrollOffset
                }
            },
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun PodcastPagination(
    cursor: String?,
    loading: Boolean,
    failed: Boolean,
    onLoadMore: () -> Unit,
) {
    LazyPaginationFooter(
        continuationKey = cursor,
        isLoading = loading,
        hasError = failed,
        onLoadMore = onLoadMore,
    )
}

private val PANE_WIDTH = 360.dp
