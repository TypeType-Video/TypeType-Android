package dev.typetype.android.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.VideoGridSkeleton
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.SectionHeader
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardSkeleton
import dev.typetype.android.domain.preferences.HomeLayout
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.menu.rememberVideoMenuScope

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onRetry = { viewModel.onAction(HomeAction.OnRefresh) },
        onLoadMore = { viewModel.onAction(HomeAction.OnLoadMore) },
        onAction = viewModel::onAction,
    )
}

@Composable
fun HomeScreen(
    state: HomeState,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onAction: (HomeAction) -> Unit = {},
) {
    val menuScope = rememberVideoMenuScope(onOpenChannel = onOpenChannel)
    HomeContent(
        state = state,
        menuScope = menuScope,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        onAction = onAction,
    )
}

@Composable
internal fun HomeContent(
    state: HomeState,
    menuScope: VideoMenuScope,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onAction: (HomeAction) -> Unit = {},
) {
    val keptInContinue = if (state.hideContinueWatching) {
        emptySet()
    } else {
        state.videos.filterNot(menuScope::isHiddenFromContinue).mapTo(mutableSetOf()) { it.url }
    }
    val recommender = state.recommender.withContinueRow(keptInContinue)
    val visibleVideos = state.videos.filterNot(menuScope::isHidden)
    menuScope.TrackProgress(visibleVideos)
    val continueWatching = if (state.hideContinueWatching || recommender.hasContinueRow()) {
        emptyList()
    } else {
        state.continueWatching
    }
    val showRecommendations = !state.hideHomeRecommendations
    val preparing = showRecommendations && recommender.preparing
    when {
        state.isLoading && state.videos.isEmpty() && continueWatching.isEmpty() -> VideoGridSkeleton()
        state.errorMessage != null && state.videos.isEmpty() && continueWatching.isEmpty() -> AnimatedError(
            message = state.errorMessage,
            requestId = state.errorRequestId,
            onRetry = onRetry,
        )
        continueWatching.isEmpty() && !preparing && (!showRecommendations || visibleVideos.isEmpty()) -> HomeEmptyState(menuScope.familyListOnly)
        else -> PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRetry,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 280.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                if (recommender.showWelcome) {
                    item(key = "home-welcome", span = { GridItemSpan(maxLineSpan) }) {
                        HomeWelcomeCard(
                            onEnable = { onAction(HomeAction.EnableRecommendations) },
                            onLater = { onAction(HomeAction.DismissWelcome) },
                        )
                    }
                }
                if (continueWatching.isNotEmpty()) {
                    item(key = "continue-watching", span = { GridItemSpan(maxLineSpan) }) {
                        ContinueWatchingSection(
                            items = continueWatching,
                            menuScope = menuScope,
                            onPlayVideo = onPlayVideo,
                            onOpenChannel = onOpenChannel,
                        )
                    }
                }
                if (preparing) {
                    item(key = "home-preparing", span = { GridItemSpan(maxLineSpan) }) { HomePreparingBanner() }
                }
                if (showRecommendations && recommender.personalized && state.feedKind == HomeFeedKind.Recommended) {
                    item(key = "home-layout", span = { GridItemSpan(maxLineSpan) }) {
                        HomeLayoutToggle(layout = state.layout, onLayout = { onAction(HomeAction.SetLayout(it)) })
                    }
                    if (state.layout == HomeLayout.Grid) {
                        recommendedGrid(recommender, visibleVideos, menuScope, onPlayVideo, onOpenChannel, onAction)
                    } else {
                        recommendedRows(recommender, visibleVideos, menuScope, onPlayVideo, onOpenChannel, onAction)
                    }
                    item(key = "home-page-feedback", span = { GridItemSpan(maxLineSpan) }) {
                        HomePageFeedback(
                            verdict = recommender.pageVerdict,
                            reason = recommender.pageReason,
                            onRate = { good -> onAction(HomeAction.RatePage(good)) },
                            onReason = { reason -> onAction(HomeAction.ChoosePageReason(reason)) },
                            onSend = { comment -> onAction(HomeAction.SendPageVerdict(comment)) },
                        )
                    }
                    item(key = "home-pagination", span = { GridItemSpan(maxLineSpan) }) {
                        LazyPaginationFooter(
                            continuationKey = state.nextCursor,
                            isLoading = state.isLoadingMore,
                            hasError = state.loadMoreError,
                            onLoadMore = onLoadMore,
                        )
                    }
                } else if (showRecommendations) {
                    item(key = "home-header", span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(
                            text = stringResource(
                                when (state.feedKind) {
                                    HomeFeedKind.Recommended -> R.string.home_section_recommended
                                    HomeFeedKind.Trending -> R.string.home_section_trending
                                },
                            ),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    if ((state.isLoading || preparing) && visibleVideos.isEmpty()) {
                        items(HOME_SKELETON_SLOTS, key = { "home-skeleton-$it" }) {
                            VideoCardSkeleton()
                        }
                    }
                    items(
                        visibleVideos,
                        key = { "home-${it.url}" },
                        contentType = { "home-video" },
                    ) { video ->
                        VideoCard(
                            video = video,
                            onClick = { onPlayVideo(video.url) },
                            onChannelClick = { onOpenChannel(video.uploaderUrl) },
                            onMenuAction = { action -> menuScope.onAction(action, video) },
                            menuItemState = menuScope.stateFor(video),
                        )
                    }
                    item(key = "home-pagination", span = { GridItemSpan(maxLineSpan) }) {
                        LazyPaginationFooter(
                            continuationKey = state.nextCursor,
                            isLoading = state.isLoadingMore,
                            hasError = state.loadMoreError,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeEmptyState(familyListOnly: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (familyListOnly) R.string.family_list_home_empty else R.string.home_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val HOME_SKELETON_SLOTS = (0 until 6).toList()
