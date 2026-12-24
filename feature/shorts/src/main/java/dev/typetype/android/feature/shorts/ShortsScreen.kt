package dev.typetype.android.feature.shorts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.RequestIdRow
import dev.typetype.android.core.ui.components.VideoMenuAction
import dev.typetype.android.core.ui.components.VideoMenuItemState
import dev.typetype.android.core.ui.theme.OnVideoDisc
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.feed.shortIdentity
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortsScreen(
    state: ShortsState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    embeddedPlaybackEnabled: Boolean = false,
    playbackReady: Boolean = true,
    onActiveVideoChanged: (Video?) -> Unit = {},
    onUpcomingVideosChanged: suspend (List<Video>) -> Unit = {},
    statsForVideo: (Video) -> ShortsVideoStats = {
        ShortsVideoStats(it.viewCount.takeIf { count -> count >= 0L }, null)
    },
    embeddedPlayback: @Composable (Video, onAdvance: () -> Unit, onDoubleTap: (Offset) -> Unit) -> Unit = { _, _, _ -> },
    menuItemState: (Video) -> VideoMenuItemState = { VideoMenuItemState() },
    onMenuAction: (VideoMenuAction, Video) -> Unit = { _, _ -> },
    onShowComments: ((Video) -> Unit)? = null,
    onPlaybackOptions: (() -> Unit)? = null,
    commentsOpen: Boolean = false,
    onCopyTitle: (String) -> Unit = {},
    isSubscribed: (Video) -> Boolean = { false },
    subscriptionInFlight: (Video) -> Boolean = { false },
    onToggleSubscription: (Video) -> Unit = {},
) {
    when {
        state.isLoading && state.videos.isEmpty() -> ShortsAside(onNavigateBack) { FullScreenLoader() }
        state.errorMessage != null && state.videos.isEmpty() -> ShortsAside(onNavigateBack) {
            AnimatedError(message = state.errorMessage, requestId = state.errorRequestId, onRetry = onRefresh)
        }
        state.hidden -> ShortsAside(onNavigateBack) { EmptyState(title = stringResource(R.string.shorts_hidden)) }
        state.videos.isEmpty() -> ShortsAside(onNavigateBack) { EmptyState(title = stringResource(R.string.shorts_empty)) }
        else -> {
            val pagerState = rememberPagerState(pageCount = { state.videos.size })
            val scope = rememberCoroutineScope()
            // A Short that ends while its comments are read waits: the next one comes when the sheet closes.
            val readingComments by rememberUpdatedState(commentsOpen)
            var nextAfterComments by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(commentsOpen) {
                val next = nextAfterComments ?: return@LaunchedEffect
                if (commentsOpen) return@LaunchedEffect
                nextAfterComments = null
                if (pagerState.currentPage == next - 1) pagerState.animateScrollToPage(next)
            }
            val currentLoadMore by rememberUpdatedState(onLoadMore)
            val currentActiveVideoChanged by rememberUpdatedState(onActiveVideoChanged)
            val currentUpcomingVideosChanged by rememberUpdatedState(onUpcomingVideosChanged)
            LaunchedEffect(pagerState, state.videos.size, state.hasMore) {
                snapshotFlow { pagerState.settledPage }
                    .map { it >= state.videos.lastIndex - 3 }
                    .distinctUntilChanged()
                    .collect { nearEnd -> if (nearEnd && state.hasMore) currentLoadMore() }
            }
            LaunchedEffect(pagerState, state.videos) {
                snapshotFlow {
                    state.videos.getOrNull(pagerState.settledPage)
                }
                    .distinctUntilChanged()
                    .collect(currentActiveVideoChanged)
            }
            LaunchedEffect(pagerState, state.videos, playbackReady) {
                if (!playbackReady) return@LaunchedEffect
                snapshotFlow {
                    state.videos.drop(pagerState.settledPage + 1).take(SHORTS_PREFETCH_COUNT)
                }.distinctUntilChanged().collectLatest(currentUpcomingVideosChanged)
            }
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                VerticalPager(
                    state = pagerState,
                    key = { state.videos[it].shortIdentity() },
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize().testTag(SHORTS_PAGER_TAG),
                ) { page ->
                    val isSettledPage by remember(pagerState, page) {
                        derivedStateOf { page == pagerState.settledPage }
                    }
                    // The actions come with the page that takes the screen, without waiting for it to come to rest.
                    // Read where they are drawn, not here: this block must not run again in the middle of a swipe.
                    val isCurrentPage = remember(pagerState, page) {
                        derivedStateOf { page == pagerState.currentPage }
                    }
                    ShortPage(
                        video = state.videos[page],
                        isActive = embeddedPlaybackEnabled &&
                            isSettledPage,
                        showActions = { embeddedPlaybackEnabled && isCurrentPage.value },
                        embeddedPlaybackEnabled = embeddedPlaybackEnabled,
                        enhanceBranding = !embeddedPlaybackEnabled ||
                            isSettledPage && playbackReady,
                        overlayMotion = Modifier.graphicsLayer {
                            val pageOffset = (
                                pagerState.currentPage - page +
                                    pagerState.currentPageOffsetFraction
                                ).absoluteValue
                            alpha = shortsOverlayAlpha(pageOffset)
                            translationY = shortsOverlayTranslationY(pageOffset)
                        },
                        onPlayVideo = onPlayVideo,
                        onOpenChannel = onOpenChannel,
                        menuItemState = menuItemState(state.videos[page]),
                        stats = statsForVideo(state.videos[page]),
                        onMenuAction = { onMenuAction(it, state.videos[page]) },
                        onShowComments = onShowComments?.let { callback ->
                            { callback(state.videos[page]) }
                        },
                        onPlaybackOptions = onPlaybackOptions,
                        onCopyTitle = onCopyTitle,
                        isSubscribed = isSubscribed(state.videos[page]),
                        subscriptionInFlight = subscriptionInFlight(state.videos[page]),
                        onToggleSubscription = { onToggleSubscription(state.videos[page]) },
                        commentsOpen = commentsOpen,
                        embeddedPlayback = { onDoubleTap ->
                            embeddedPlayback(
                                state.videos[page],
                                {
                                    if (page < state.videos.lastIndex) {
                                        if (readingComments) nextAfterComments = page + 1
                                        else scope.launch { pagerState.animateScrollToPage(page + 1) }
                                    }
                                },
                                onDoubleTap,
                            )
                        },
                    )
                }
                FilledIconButton(
                    onClick = onNavigateBack,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = OnVideoDisc, contentColor = Color.White),
                    modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(Space.sm),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                    )
                }
                if (state.isLoadingMore) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(Space.lg).size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                }
                if (state.errorMessage != null || state.loadMoreError) {
                    ShortsInlineError(
                        message = state.errorMessage
                            ?: stringResource(R.string.shorts_load_more_failed),
                        requestId = state.errorRequestId,
                        onRetry = if (state.errorMessage != null) onRefresh else onLoadMore,
                        modifier = Modifier.align(Alignment.TopStart).padding(Space.md),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsInlineError(
    message: String,
    requestId: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.sm)) {
            Text(message, style = MaterialTheme.typography.bodySmall)
            requestId?.let { RequestIdRow(requestId = it) }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.state_retry))
            }
        }
    }
}

/** Shorts hide the tabs: every state that is not a video keeps a way back on screen. */
@Composable
private fun ShortsAside(onNavigateBack: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        content()
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(Space.sm),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.player_back))
        }
    }
}

const val SHORTS_PAGER_TAG = "shorts-pager"
private const val SHORTS_PREFETCH_COUNT = 2
