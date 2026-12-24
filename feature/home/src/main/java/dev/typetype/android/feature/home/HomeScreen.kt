package dev.typetype.android.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.core.ui.theme.Space
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.VideoGridSkeleton
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.TopBarExtras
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
    TopBarExtras(
        beside = {
            HomeServiceChoice(
                service = state.defaultService,
                plugins = state.pluginServices,
                onOpen = { viewModel.onAction(HomeAction.LoadServices) },
                onChoose = { viewModel.onAction(HomeAction.SetService(it)) },
            )
        },
        actions = {
            if (state.showsShelves) {
                HomeLayoutButton(state.layout) { viewModel.onAction(HomeAction.SetLayout(it)) }
            }
        },
    )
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
    // With the recommender, the server says which begun videos are worth going back to; without it, the history does.
    val continueWatching = when {
        state.hideContinueWatching -> emptyList()
        recommender.hasContinueRow() -> {
            val begun = recommender.continuedUrls()
            visibleVideos.filter { it.url in begun }.map { video ->
                ResumeEntry(video, menuScope.stateFor(video, HiddenPlace.Continue).progressFraction)
            }
        }
        else -> state.continueWatching.map { it.asResumeEntry() }
    }
    val showRecommendations = !state.hideHomeRecommendations
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_MIN_WIDTH_DP
    var asking by remember { mutableStateOf<Video?>(null) }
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
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = Space.edge, vertical = Space.lg),
                horizontalArrangement = Arrangement.spacedBy(Space.lg),
                verticalArrangement = Arrangement.spacedBy(Space.lg),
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
                        HomeResume(entries = continueWatching, menuScope = menuScope, onPlayVideo = onPlayVideo)
                    }
                }
                if (preparing) {
                    item(key = "home-preparing", span = { GridItemSpan(maxLineSpan) }) { HomePreparingBanner() }
                }
                if (showRecommendations && recommender.personalized && state.feedKind == HomeFeedKind.Recommended) {
                    if (state.layout == HomeLayout.Grid) {
                        recommendedGrid(
                            recommender, visibleVideos, menuScope, onPlayVideo, onOpenChannel, onAction,
                            onRefused = { asking = it },
                        )
                    } else {
                        recommendedRows(
                            recommender, visibleVideos, menuScope, onPlayVideo, onOpenChannel, onAction,
                            onRefused = { asking = it },
                        )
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
                    homeFeed(
                        kind = state.feedKind,
                        videos = visibleVideos,
                        loading = state.isLoading || preparing,
                        wide = wide,
                        menuScope = menuScope,
                        onPlayVideo = onPlayVideo,
                        onOpenChannel = onOpenChannel,
                    )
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
    RefusalReason(asking, recommender, onAction, onDone = { asking = null })
}

@Composable
private fun RefusalReason(video: Video?, recommender: HomeRecommenderState, onAction: (HomeAction) -> Unit, onDone: () -> Unit) {
    val refusal = video?.let { recommender.refused[it.url] } ?: return
    RefusalReasonSheet(
        chosen = refusal.reason,
        onExplain = { reason -> onAction(HomeAction.ExplainRefusal(video, reason)) },
        onDismiss = onDone,
    )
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

private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
