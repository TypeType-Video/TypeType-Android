package dev.typetype.android.feature.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.RequestIdRow
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.windowWidthDp
import dev.typetype.android.domain.channel.Channel
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.menu.rememberVideoMenuScope

@Composable
fun ChannelRoute(
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPodcast: (podcastUrl: String) -> Unit = {},
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    viewModel: ChannelViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChannelScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onOpenPodcast = onOpenPodcast,
        onOpenPlaylist = onOpenPlaylist,
        onAction = viewModel::onAction,
    )
}

@Composable
fun ChannelScreen(
    state: ChannelState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPodcast: (podcastUrl: String) -> Unit,
    onOpenPlaylist: (playlistUrl: String) -> Unit,
    onAction: (ChannelAction) -> Unit,
) {
    if (state.channel == null) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            ChannelBackButton(onNavigateBack)
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (state.isLoading) {
                    FullScreenLoader()
                } else if (state.errorMessage != null) {
                    AnimatedError(
                        message = state.errorMessage,
                        requestId = state.errorRequestId,
                        onRetry = { onAction(ChannelAction.OnRefresh) },
                    )
                }
            }
        }
    } else {
        ChannelContent(
            state = state,
            onNavigateBack = onNavigateBack,
            onPlayVideo = onPlayVideo,
            onOpenPodcast = onOpenPodcast,
            onOpenPlaylist = onOpenPlaylist,
            onAction = onAction,
        )
    }
}

@Composable
private fun ChannelContent(
    state: ChannelState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPodcast: (podcastUrl: String) -> Unit,
    onOpenPlaylist: (playlistUrl: String) -> Unit,
    onAction: (ChannelAction) -> Unit,
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val (posts, postActions) = rememberChannelPosts(active = state.tab == ChannelTab.Posts)
    ChannelContentGrid(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onOpenPodcast = onOpenPodcast,
        onOpenPlaylist = onOpenPlaylist,
        onAction = onAction,
        searchExpanded = searchExpanded,
        onSearchExpandedChange = { searchExpanded = it },
        menuScope = rememberVideoMenuScope(onOpenChannel = {}),
        posts = posts,
        postActions = postActions,
        headerAction = { ChannelAllowButton(it) },
    )
}

@Composable
internal fun ChannelContentGrid(
    state: ChannelState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenPodcast: (podcastUrl: String) -> Unit,
    onOpenPlaylist: (playlistUrl: String) -> Unit,
    onAction: (ChannelAction) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    menuScope: VideoMenuScope,
    modifier: Modifier = Modifier,
    posts: ChannelPostsState = ChannelPostsState(),
    postActions: ChannelPostsActions = ChannelPostsActions(),
    headerAction: @Composable (Channel) -> Unit = {},
) {
    val channel = requireNotNull(state.channel)
    val visibleVideos = channel.videos.filterNot(menuScope::isHidden)
    menuScope.TrackProgress(visibleVideos)
    val gridState = rememberLazyGridState()
    val tabsScroll = rememberScrollState()
    val wide = windowWidthDp() >= WIDE_SCREEN_MIN_WIDTH_DP
    val showsError = state.errorMessage != null && !state.loadMoreError
    val filtersOpen = searchExpanded && state.tab == ChannelTab.Videos
    val sectionTabs: @Composable () -> Unit = {
        ChannelSectionTabs(state, tabsScroll, filtersOpen, onSearchExpandedChange, onAction)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
            horizontalArrangement = Arrangement.spacedBy(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "channel-header") {
                // The moderators' button rides in the same item: an item of its own, empty for everyone else, still took its gap.
                Column {
                    Box(Modifier.bleed(Space.edge)) {
                        ChannelHeader(
                            channel = channel,
                            isSubscribed = state.isSubscribed,
                            subscribeInFlight = state.subscribeInFlight,
                            notificationsAvailable = state.notificationsAvailable,
                            notificationsEnabled = state.notificationsEnabled,
                            notificationsInFlight = state.notificationsInFlight,
                            onToggleSubscribe = { onAction(ChannelAction.OnToggleSubscribe) },
                            onToggleNotifications = { onAction(ChannelAction.OnToggleNotifications) },
                            onNavigateBack = onNavigateBack,
                        )
                    }
                    headerAction(channel)
                }
            }
            if (showsError) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "channel-error") {
                    ChannelInlineError(state.errorMessage.orEmpty(), state.errorRequestId)
                }
            }
            if (state.supportsYouTubeDiscovery) {
                item(span = { GridItemSpan(maxLineSpan) }, key = TABS_KEY) {
                    Box(Modifier.bleed(Space.edge)) { sectionTabs() }
                }
            }
            if (filtersOpen) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "channel-filters") {
                    ChannelVideoFilters(state, onAction) { onSearchExpandedChange(false) }
                }
            }
            if (state.appliedSearch.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "channel-search-summary") {
                    ChannelSearchSummary(state.appliedSearch) { onAction(ChannelAction.OnClearSearch) }
                }
            }
            if (state.isLoading) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "channel-refreshing") {
                    val refreshing = stringResource(R.string.state_loading)
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp).semantics { contentDescription = refreshing },
                    )
                }
            }
            when {
                state.tab == ChannelTab.Posts -> channelPostsItems(posts, postActions, onPlayVideo)
                state.tab.playlistKind != null -> channelPlaylistItems(state, onOpenPodcast, onOpenPlaylist, onAction)
                else -> channelVideoItems(state, visibleVideos, wide, menuScope, onPlayVideo, onAction)
            }
        }
        if (state.supportsYouTubeDiscovery) {
            PinnedSectionTabs(gridState, tabsIndex = if (showsError) 3 else 2, sectionTabs)
        }
    }
}

/**
 * The tabs stay at the top once the list has carried them there. The pinned copy appears exactly where the one in the
 * list arrives, just under the status bar, so the eye sees a single row that stops.
 */
@Composable
private fun PinnedSectionTabs(gridState: LazyGridState, tabsIndex: Int, sectionTabs: @Composable () -> Unit) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarPx = with(LocalDensity.current) { statusBar.roundToPx() }
    val pinned by remember(statusBarPx, tabsIndex) {
        derivedStateOf {
            val inList = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == TABS_KEY }
            if (inList != null) inList.offset.y <= statusBarPx else gridState.firstVisibleItemIndex > tabsIndex
        }
    }
    if (pinned) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = statusBar)) {
            sectionTabs()
        }
    }
}

@Composable
private fun ChannelInlineError(message: String, requestId: String?) {
    Column(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.sm)) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        requestId?.let { RequestIdRow(requestId = it) }
    }
}

private const val TABS_KEY = "channel-tabs"
private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
