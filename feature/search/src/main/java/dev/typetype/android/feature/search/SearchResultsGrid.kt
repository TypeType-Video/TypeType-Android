package dev.typetype.android.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.feature.menu.rememberVideoMenuScope

@Composable
fun SearchResultsGrid(
    state: SearchState,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onSearchSuggestion: (String) -> Unit,
    onLoadMore: () -> Unit,
    onClearFilters: () -> Unit,
) {
    SearchResultsContent(
        state = state,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onOpenPlaylist = onOpenPlaylist,
        onSearchSuggestion = onSearchSuggestion,
        onLoadMore = onLoadMore,
        onClearFilters = onClearFilters,
        menuScope = rememberVideoMenuScope(onOpenChannel),
    )
}

@Composable
internal fun SearchResultsContent(
    state: SearchState,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onSearchSuggestion: (String) -> Unit,
    onLoadMore: () -> Unit,
    menuScope: VideoMenuScope,
    onClearFilters: () -> Unit = {},
) {
    val videos = state.results.filterNot(menuScope::isHidden)
    menuScope.TrackProgress(videos)
    val channels = state.channels.filterNot { it.url in menuScope.blockedChannelUrls }
    val hasResults = videos.isNotEmpty() || channels.isNotEmpty() || state.playlists.isNotEmpty()
    if (!hasResults) {
        val filtered = state.selectedContentFilter != null || state.selectedFilters.isNotEmpty()
        EmptyState(
            title = if (menuScope.familyListOnly) {
                stringResource(R.string.family_list_no_results)
            } else {
                stringResource(R.string.search_no_results, state.query)
            },
            actionLabel = stringResource(R.string.search_filters_reset).takeIf { filtered },
            onAction = onClearFilters,
        )
        return
    }

    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_MIN_WIDTH_DP
    // Playlists sit on one shelf so they never push the videos off the first screen; alone, they are the list.
    val playlistShelf = state.playlists.isNotEmpty() && videos.isNotEmpty()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        state.searchSuggestion?.takeIf(String::isNotBlank)?.let { suggestion ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "search-suggestion") {
                SearchSuggestionLine(
                    suggestion = suggestion,
                    isCorrected = state.isCorrectedSearch,
                    onClick = { onSearchSuggestion(suggestion) },
                )
            }
        }
        items(channels, key = { "channel-${it.url}" }, contentType = { "channel" }) { channel ->
            SearchChannelCard(channel = channel, onClick = { onOpenChannel(channel.url) })
        }
        if (playlistShelf) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "playlists-title", contentType = "title") {
                SectionTitle(stringResource(R.string.search_section_playlists))
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "playlists-shelf", contentType = "shelf") {
                LazyRow(
                    modifier = Modifier.bleed(Space.edge),
                    contentPadding = PaddingValues(horizontal = Space.edge - Space.lg),
                ) {
                    items(state.playlists, key = { it.url }) { playlist ->
                        SearchPlaylistCover(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.url) },
                            modifier = Modifier.width(SHELF_CARD_WIDTH),
                        )
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "videos-title", contentType = "title") {
                SectionTitle(stringResource(R.string.search_section_videos))
            }
        } else {
            items(state.playlists, key = { "playlist-${it.url}" }, contentType = { "playlist" }) { playlist ->
                SearchPlaylistCard(playlist = playlist, onClick = { onOpenPlaylist(playlist.url) })
            }
        }
        items(videos, key = { "video-${it.url}" }, contentType = { "video" }) { video ->
            VideoCard(
                video = video,
                format = if (wide) VideoCardFormat.Large else VideoCardFormat.Row,
                onClick = { onPlayVideo(video.url) },
                onChannelClick = { onOpenChannel(video.uploaderUrl) },
                onMenuAction = { action -> menuScope.onAction(action, video) },
                menuItemState = menuScope.stateFor(video),
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }, key = "search-pagination") {
            SearchPaginationFooter(
                cursor = state.nextPage,
                isLoading = state.isLoadingMore,
                hasError = state.loadMoreError,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = Space.sm).semantics { heading() },
    )
}

@Composable
private fun SearchSuggestionLine(
    suggestion: String,
    isCorrected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = stringResource(
            if (isCorrected) R.string.search_showing_results_for else R.string.search_did_you_mean,
            suggestion,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = if (isCorrected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(if (isCorrected) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .heightIn(min = 48.dp)
            .wrapContentHeight()
            .padding(vertical = Space.xs),
    )
}

@Composable
private fun SearchPaginationFooter(
    cursor: String?,
    isLoading: Boolean,
    hasError: Boolean,
    onLoadMore: () -> Unit,
) {
    LazyPaginationFooter(
        continuationKey = cursor,
        isLoading = isLoading,
        hasError = hasError,
        onLoadMore = onLoadMore,
    )
}

private val SHELF_CARD_WIDTH = 204.dp
private const val WIDE_SCREEN_MIN_WIDTH_DP = 600
