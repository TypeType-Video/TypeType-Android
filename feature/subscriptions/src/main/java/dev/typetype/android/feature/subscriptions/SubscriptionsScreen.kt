package dev.typetype.android.feature.subscriptions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.TopBarExtras
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.subscriptions.SubscriptionSummary
import dev.typetype.android.feature.library.LibrarySyncStatusBar
import dev.typetype.android.feature.menu.rememberVideoMenuScope
import dev.typetype.android.feature.subscriptions.groups.ChannelGroupsSheet
import dev.typetype.android.feature.subscriptions.groups.ManageGroupsSheet
import dev.typetype.android.feature.subscriptions.groups.SubscriptionGroupFilter
import dev.typetype.android.feature.subscriptions.groups.SubscriptionGroupsViewModel

@Composable
fun SubscriptionsRoute(
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    viewModel: SubscriptionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val groups: SubscriptionGroupsViewModel = hiltViewModel()
    var editedChannel by remember { mutableStateOf<SubscriptionSummary?>(null) }
    var managingGroups by rememberSaveable { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watchForNewVideos() }
    }
    LaunchedEffect(groups) {
        groups.feedChanges.collect { viewModel.onAction(SubscriptionsAction.OnGroupsChanged) }
    }
    val onChannels = state.selectedTab == SubscriptionsTab.Channels
    val show = { tab: SubscriptionsTab -> viewModel.onAction(SubscriptionsAction.OnTabSelect(tab)) }
    // The list of channels opens from the first circle of the rail; here the button only leads back to the videos.
    TopBarExtras(actions = { if (onChannels) ChannelsButton(selected = true) { show(SubscriptionsTab.Videos) } })
    BackHandler(enabled = onChannels) { show(SubscriptionsTab.Videos) }
    SubscriptionsScreen(
        state = state,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onRetry = { viewModel.onAction(SubscriptionsAction.OnRefresh) },
        onRetrySync = { viewModel.onAction(SubscriptionsAction.OnRetrySync) },
        onLoadMore = { viewModel.onAction(SubscriptionsAction.OnLoadMore) },
        onManageGroups = { managingGroups = true },
        onShowChannels = { show(SubscriptionsTab.Channels) },
        feedFilter = {
            SubscriptionGroupFilter(
                selection = state.feedSelection,
                onSelect = { viewModel.onAction(SubscriptionsAction.OnSelectFeed(it)) },
                onManage = { managingGroups = true },
                viewModel = groups,
            )
        },
        onEditChannelGroups = {
            editedChannel = it
            groups.editChannel(it.channelUrl)
        },
    )
    if (managingGroups) ManageGroupsSheet(viewModel = groups, onDismiss = { managingGroups = false })
    editedChannel?.let { channel ->
        ChannelGroupsSheet(channelName = channel.name, viewModel = groups, onDismiss = {
            editedChannel = null
            groups.editChannel(null)
        })
    }
}

@Composable
fun SubscriptionsScreen(
    state: SubscriptionsState,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onRetry: () -> Unit,
    onRetrySync: () -> Unit,
    onLoadMore: () -> Unit,
    onManageGroups: () -> Unit = {},
    onShowChannels: () -> Unit = {},
    feedFilter: @Composable () -> Unit = {},
    onEditChannelGroups: ((SubscriptionSummary) -> Unit)? = null,
) {
    val menuScope = rememberVideoMenuScope(onOpenChannel = onOpenChannel)
    val visibleVideos = state.videos.filterNot(menuScope::isHiddenFromSubscriptions)
    menuScope.TrackProgress(visibleVideos)
    val railState = rememberLazyListState()
    val rail = remember(state.channels, visibleVideos, menuScope.watchedUrls) {
        railChannels(
            channels = state.channels,
            videos = visibleVideos,
            isWatched = { menuScope.stateFor(it).isWatched },
            nowMillis = System.currentTimeMillis(),
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        LibrarySyncStatusBar(
            isRefreshing = false,
            errorMessage = state.syncErrorMessage,
            requestId = state.syncRequestId,
            pendingWriteCount = state.pendingWriteCount,
            failedWriteCount = state.failedWriteCount,
            onRetry = onRetrySync,
        )
        SubscriptionsFeedStatusBar(
            isRefreshing = state.isLoading,
            errorMessage = state.errorMessage,
            requestId = state.errorRequestId,
            hasContent = state.videos.isNotEmpty(),
            onRetry = onRetry,
        )
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.videos.isNotEmpty(),
            onRefresh = onRetry,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            if (state.selectedTab == SubscriptionsTab.Channels) {
                Column(Modifier.fillMaxSize()) {
                    ChannelsHeader(state.channels.size, onManageGroups)
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        SubscriptionChannelsGrid(
                            channels = state.channels,
                            isLoading = state.isLoading,
                            onOpenChannel = onOpenChannel,
                            onEditGroups = onEditChannelGroups,
                        )
                    }
                }
            } else {
                SubscriptionsContent(
                    state = state,
                    visibleVideos = visibleVideos,
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    onRetry = onRetry,
                    onLoadMore = onLoadMore,
                    menuScope = menuScope,
                    onShowChannels = onShowChannels,
                    header = {
                        Column {
                            if (rail.isNotEmpty()) SubscriptionsChannelRail(rail, railState, onOpenChannel, onShowChannels)
                            feedFilter()
                        }
                    },
                )
            }
        }
    }
}

/** Opens the list of every followed channel, and closes it again: the same button, lit while the list is up. */
@Composable
private fun ChannelsButton(selected: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { this.selected = selected }) {
        Icon(
            imageVector = Icons.Outlined.People,
            contentDescription = stringResource(R.string.subscriptions_channels_all),
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChannelsHeader(channelCount: Int, onManageGroups: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Space.edge, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = pluralStringResource(R.plurals.subscriptions_channel_count, channelCount, channelCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onManageGroups) { Text(stringResource(R.string.subscription_groups_title)) }
    }
}
