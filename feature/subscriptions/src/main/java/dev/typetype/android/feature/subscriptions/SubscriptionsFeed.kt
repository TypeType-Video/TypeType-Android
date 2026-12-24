package dev.typetype.android.feature.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.StayAtTop
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.subscriptions.SubscriptionFeedSelection
import dev.typetype.android.feature.menu.VideoMenuScope
import java.time.LocalDate

/**
 * The feed of the followed channels, cut by day. On a phone the latest video of a day gets the large image and the
 * rest of that day reads as lines; a wide screen already has a grid. [header] rides at the top of the list.
 */
@Composable
internal fun SubscriptionsContent(
    state: SubscriptionsState,
    visibleVideos: List<Video>,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    menuScope: VideoMenuScope,
    header: @Composable () -> Unit = {},
    onShowChannels: () -> Unit = {},
) {
    when {
        state.isLoading && state.videos.isEmpty() -> WithHeader(header) {
            val wait = state.wait?.takeIf { it.isLong }
            if (wait != null) SubscriptionsWaiting(wait, state.channels) else SubscriptionsLoadingGrid()
        }
        state.errorMessage != null && state.videos.isEmpty() -> WithHeader(header) {
            AnimatedError(message = state.errorMessage, requestId = state.errorRequestId, onRetry = onRetry)
        }
        visibleVideos.isEmpty() && !state.isLoading -> WithHeader(header) {
            if (state.feedSelection == SubscriptionFeedSelection.All) {
                EmptyState(
                    title = stringResource(R.string.subscriptions_empty_title),
                    message = stringResource(R.string.subscriptions_empty_description),
                )
            } else {
                EmptyState(
                    title = stringResource(R.string.subscriptions_group_empty_title),
                    message = stringResource(R.string.subscriptions_group_empty_description),
                    actionLabel = stringResource(R.string.subscriptions_channels_all),
                    onAction = onShowChannels,
                )
            }
        }
        else -> SubscriptionsFeed(state, visibleVideos, onPlayVideo, onOpenChannel, onLoadMore, menuScope, header)
    }
}

@Composable
private fun WithHeader(header: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        header()
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

@Composable
private fun SubscriptionsFeed(
    state: SubscriptionsState,
    visibleVideos: List<Video>,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onLoadMore: () -> Unit,
    menuScope: VideoMenuScope,
    header: @Composable () -> Unit,
) {
    val gridState = rememberLazyGridState()
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_MIN_WIDTH_DP
    val entries = remember(visibleVideos) { visibleVideos.byDay() }
    val today = remember(visibleVideos) { LocalDate.now() }
    if (state.showsNewVideosAtTop) gridState.StayAtTop(visibleVideos.firstOrNull()?.id)
    NewVideosAbove(gridState, visibleVideos)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        item(key = "subscriptions-header", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            Box(Modifier.bleed(Space.edge)) { header() }
        }
        items(
            items = entries,
            key = { entry ->
                when (entry) {
                    is FeedEntry.Day -> "day-${entry.date}"
                    is FeedEntry.Item -> entry.video.url
                }
            },
            span = { entry -> if (entry is FeedEntry.Day) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            contentType = { entry ->
                when (entry) {
                    is FeedEntry.Day -> "day"
                    is FeedEntry.Item -> if (wide || entry.opensDay) "large" else "row"
                }
            },
        ) { entry ->
            when (entry) {
                is FeedEntry.Day -> DayHeader(dayLabel(entry.date, today))
                is FeedEntry.Item -> VideoCard(
                    video = entry.video,
                    format = if (wide || entry.opensDay) VideoCardFormat.Large else VideoCardFormat.Row,
                    onClick = { onPlayVideo(entry.video.url) },
                    onChannelClick = { onOpenChannel(entry.video.uploaderUrl) },
                    onMenuAction = { action -> menuScope.onAction(action, entry.video) },
                    menuItemState = menuScope.stateFor(entry.video, listedIn = HiddenPlace.Subscriptions),
                )
            }
        }
        item(key = "subscriptions-pagination", span = { GridItemSpan(maxLineSpan) }) {
            LazyPaginationFooter(
                continuationKey = state.videos.size.takeIf { state.hasMore },
                isLoading = state.isLoadingMore,
                hasError = state.loadMoreError,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun DayHeader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = Space.sm).semantics { heading() },
    )
}

private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
