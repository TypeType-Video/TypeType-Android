package dev.typetype.android.feature.channel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.search.SearchPlaylistCard

/**
 * The videos of a channel: on a phone the first one large, the latest by default, then lines; on a wide screen a grid.
 * No card repeats the name of the channel the page already carries.
 */
internal fun LazyGridScope.channelVideoItems(
    state: ChannelState,
    videos: List<Video>,
    wide: Boolean,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onAction: (ChannelAction) -> Unit,
) {
    itemsIndexed(
        items = videos,
        key = { _, video -> video.url },
        contentType = { index, _ -> if (wide || index == 0) "large" else "row" },
    ) { index, video ->
        VideoCard(
            video = video,
            format = if (wide || index == 0) VideoCardFormat.Large else VideoCardFormat.Row,
            onClick = { onPlayVideo(video.url) },
            onMenuAction = { action -> menuScope.onAction(action, video) },
            menuItemState = menuScope.stateFor(video),
            showChannel = false,
        )
    }
    if (videos.isEmpty() && !state.isLoading) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyState(
                title = stringResource(
                    if (state.tab == ChannelTab.Live) R.string.channel_no_live else R.string.channel_no_videos,
                ),
            )
        }
    }
    item(span = { GridItemSpan(maxLineSpan) }, key = "channel-pagination") {
        LazyPaginationFooter(
            continuationKey = state.nextPage,
            isLoading = state.isLoadingMore,
            hasError = state.loadMoreError,
            onLoadMore = { onAction(ChannelAction.OnLoadMore) },
        )
    }
}

/** Playlists or courses as lines. The channel's podcasts open the playlists: they are playlists of episodes. */
internal fun LazyGridScope.channelPlaylistItems(
    state: ChannelState,
    onOpenPodcast: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onAction: (ChannelAction) -> Unit,
) {
    val courses = state.tab == ChannelTab.Courses
    if (!courses && state.podcasts.isNotEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "channel-podcasts") {
            Box(Modifier.bleed(Space.edge)) { ChannelPodcastsSection(state.podcasts, onOpenPodcast) }
        }
    }
    if (state.playlistsLoading && state.playlists.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(Space.xl), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    } else if (state.playlistsErrorMessage != null && state.playlists.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            AnimatedError(
                message = state.playlistsErrorMessage,
                requestId = state.playlistsErrorRequestId,
                onRetry = { onAction(ChannelAction.OnRefresh) },
            )
        }
    }
    items(
        items = state.playlists,
        key = { "channel-playlist-${it.url}" },
        contentType = { "channel-playlist" },
    ) { playlist ->
        SearchPlaylistCard(playlist = playlist, onClick = { onOpenPlaylist(playlist.url) })
    }
    if (state.playlistsLoaded && state.playlists.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyState(
                title = stringResource(if (courses) R.string.channel_no_courses else R.string.channel_no_playlists),
            )
        }
    }
    item(span = { GridItemSpan(maxLineSpan) }, key = "channel-playlists-pagination") {
        LazyPaginationFooter(
            continuationKey = state.playlistsNextPage,
            isLoading = state.playlistsLoadingMore,
            hasError = state.playlistsLoadMoreError,
            onLoadMore = { onAction(ChannelAction.OnLoadMorePlaylists) },
        )
    }
}
