package dev.typetype.android.feature.channel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.RequestIdRow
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
        androidx.compose.material3.Scaffold(
            topBar = {
                ChannelTopBar(
                    state = state,
                    searchExpanded = false,
                    onSearchExpandedChange = {},
                    onNavigateBack = onNavigateBack,
                    onAction = onAction,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_MIN_WIDTH_DP

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "channel-header") {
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
        item(span = { GridItemSpan(maxLineSpan) }, key = "channel-header-action") { headerAction(channel) }
        if (state.errorMessage != null && !state.loadMoreError) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "channel-error") {
                ChannelInlineError(state.errorMessage, state.errorRequestId)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }, key = "channel-controls") {
            ChannelDiscoveryControls(
                state = state,
                searchExpanded = searchExpanded,
                onSearchExpandedChange = onSearchExpandedChange,
                onAction = onAction,
            )
        }
        if (state.isLoading) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "channel-refreshing") {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        when {
            state.tab == ChannelTab.Posts -> channelPostsItems(state = posts, actions = postActions, onPlayVideo = onPlayVideo)
            state.tab.playlistKind != null -> channelPlaylistItems(state, onOpenPodcast, onOpenPlaylist, onAction)
            else -> channelVideoItems(state, visibleVideos, wide, menuScope, onPlayVideo, onAction)
        }
    }
}

@Composable
private fun ChannelInlineError(message: String, requestId: String?) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        requestId?.let { RequestIdRow(requestId = it) }
    }
}

private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
