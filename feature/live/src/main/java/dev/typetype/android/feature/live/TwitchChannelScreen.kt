package dev.typetype.android.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.VideoCardSkeleton
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.twitch.TwitchChannel

@Composable
fun TwitchChannelRouteScreen(viewModel: TwitchChannelViewModel, onPlayVideo: (String) -> Unit, onNavigateBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TwitchChannelContent(
        state,
        onPlayVideo,
        viewModel::select,
        viewModel::retry,
        viewModel::loadMore,
        viewModel::toggleFollow,
        viewModel::toggleLiveAlerts,
        onNavigateBack,
    )
}

@Composable
internal fun TwitchChannelContent(
    state: TwitchChannelState,
    onPlayVideo: (String) -> Unit,
    onSelect: (TwitchChannelTab) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleFollow: () -> Unit = {},
    onToggleLiveAlerts: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
) {
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_MIN_WIDTH_DP
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        // Always present, so the header arriving after the videos does not push the grid out of view.
        item(key = "channel-header", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.bleed(Space.edge)) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.padding(horizontal = Space.xs)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Box(Modifier.padding(horizontal = Space.edge)) {
                    state.channel?.let { ChannelHeader(it, state, onToggleFollow, onToggleLiveAlerts) }
                        ?: Spacer(Modifier.height(HEADER_HEIGHT))
                }
            }
        }
        item(key = "channel-tabs", span = { GridItemSpan(maxLineSpan) }) {
            SecondaryTabRow(
                selectedTabIndex = state.tab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                divider = {},
                modifier = Modifier.bleed(Space.edge),
            ) {
                Tab(selected = state.tab == TwitchChannelTab.Videos, onClick = { onSelect(TwitchChannelTab.Videos) },
                    text = { Text(stringResource(R.string.twitch_channel_videos)) })
                Tab(selected = state.tab == TwitchChannelTab.Clips, onClick = { onSelect(TwitchChannelTab.Clips) },
                    text = { Text(stringResource(R.string.twitch_channel_clips)) })
            }
        }
        when {
            state.isLoading -> items(SKELETONS, key = { "channel-skeleton-$it" }) {
                VideoCardSkeleton(if (wide) VideoCardFormat.Large else VideoCardFormat.Row)
            }
            state.errorMessage != null -> item(key = "channel-error", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedError(message = state.errorMessage, onRetry = onRetry)
            }
            state.videos.isEmpty() -> item(key = "channel-empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(title = stringResource(R.string.twitch_channel_empty))
            }
            // The first one large, as on any channel: the live when there is one, the latest broadcast otherwise.
            else -> itemsIndexed(
                items = state.videos,
                key = { _, video -> video.url },
                span = { index, _ -> GridItemSpan(if (index == 0) maxLineSpan else 1) },
                contentType = { _, _ -> "channel-video" },
            ) { index, video ->
                VideoCard(
                    video = video,
                    format = if (index == 0 || wide) VideoCardFormat.Large else VideoCardFormat.Row,
                    showChannel = false,
                    onClick = { onPlayVideo(video.url) },
                )
            }
        }
        item(key = "channel-pagination", span = { GridItemSpan(maxLineSpan) }) {
            LazyPaginationFooter(state.cursor, state.isLoadingMore, state.loadMoreError, onLoadMore)
        }
    }
}

@Composable
private fun ChannelHeader(
    channel: TwitchChannel,
    state: TwitchChannelState,
    onToggleFollow: () -> Unit,
    onToggleLiveAlerts: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(
                imageUrl = channel.avatarUrl,
                fallbackLetter = channel.displayName.take(1),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = channel.displayName,
                    style = MaterialTheme.typography.contentTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    pluralStringResource(R.plurals.twitch_channel_followers, channel.followers.toInt().coerceAtLeast(0), Formats.count(channel.followers)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.followable) {
                val alerts = state.liveAlerts
                if (state.following && alerts != null) LiveAlertsBell(alerts, onToggleLiveAlerts)
                FollowButton(state.following, onToggleFollow)
            }
        }
        if (channel.description.isNotBlank()) {
            Text(
                text = channel.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** One filled button to follow; once followed it steps back, with a tick. */
@Composable
private fun FollowButton(following: Boolean, onClick: () -> Unit) {
    if (following) {
        FilledTonalButton(onClick = onClick, contentPadding = PaddingValues(horizontal = Space.lg)) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.twitch_channel_following), modifier = Modifier.padding(start = Space.sm))
        }
    } else {
        Button(onClick = onClick, contentPadding = PaddingValues(horizontal = Space.xl)) {
            Text(stringResource(R.string.twitch_channel_follow))
        }
    }
}

@Composable
private fun LiveAlertsBell(on: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (on) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
            contentDescription = stringResource(if (on) R.string.twitch_live_bell_off else R.string.twitch_live_bell_on),
        )
    }
}

private const val SKELETONS = 6
private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
private val HEADER_HEIGHT = 64.dp
