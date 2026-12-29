package dev.typetype.android.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.PlaylistCover
import dev.typetype.android.core.ui.components.PlaylistVideoCard
import dev.typetype.android.core.ui.components.StayAtTop
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.library.PlaylistVideo

/**
 * The whole library on one page: each shelf is a row to browse sideways, in the order the person chose, and its title
 * opens the full page of that shelf. An empty shelf is not drawn.
 */
@Composable
internal fun LibraryShelves(
    state: LibraryState,
    history: LazyPagingItems<HistoryItem>,
    tabs: List<LibraryTab>,
    watchedUrls: Set<String>,
    onOpenShelf: (LibraryTab) -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenPublicPlaylist: (String) -> Unit,
) {
    val recent = (0 until minOf(history.itemCount, SHELF_LIMIT)).mapNotNull(history::peek)
    val shown = tabs.filter { tab ->
        when (tab) {
            LibraryTab.History -> recent.isNotEmpty()
            LibraryTab.Favorites -> state.favorites.isNotEmpty()
            LibraryTab.WatchLater -> state.watchLater.isNotEmpty()
            LibraryTab.Playlists -> state.playlists.isNotEmpty()
            LibraryTab.SavedPlaylists -> state.savedPlaylists.isNotEmpty()
        }
    }
    if (shown.isEmpty()) {
        if (!state.isLoading) EmptyState(title = stringResource(R.string.library_empty_history))
        return
    }
    val listState = rememberLazyListState()
    // The history can arrive a moment after the other shelves; it takes its place at the top instead of above the screen.
    listState.StayAtTop(shown.first())
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        shown.forEach { tab ->
            item(key = "title-${tab.name}", contentType = "title") { ShelfTitle(tab, onOpenShelf) }
            item(key = "shelf-${tab.name}", contentType = tab) {
                LazyRow(contentPadding = PaddingValues(horizontal = Space.xs)) {
                    when (tab) {
                        LibraryTab.History -> videos(recent.map(HistoryItem::asPlaylistVideo), watchedUrls, onPlayVideo)
                        LibraryTab.Favorites -> videos(state.favorites.take(SHELF_LIMIT), watchedUrls, onPlayVideo)
                        LibraryTab.WatchLater -> videos(state.watchLater.take(SHELF_LIMIT), watchedUrls, onPlayVideo)
                        LibraryTab.Playlists -> items(state.playlists.take(SHELF_LIMIT), key = { it.id }) { playlist ->
                            ShelfPlaylist(
                                title = playlist.name,
                                coverUrl = playlist.videos.firstOrNull()?.thumbnailUrl,
                                count = playlist.videoCount,
                                onClick = { onOpenPlaylist(playlist.id) },
                            )
                        }
                        LibraryTab.SavedPlaylists ->
                            items(state.savedPlaylists.take(SHELF_LIMIT), key = { it.id }) { playlist ->
                                ShelfPlaylist(
                                    title = playlist.title,
                                    coverUrl = playlist.thumbnailUrl,
                                    count = playlist.streamCount.toInt(),
                                    onClick = { onOpenPublicPlaylist(playlist.url) },
                                )
                            }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.videos(videos: List<PlaylistVideo>, watchedUrls: Set<String>, onPlayVideo: (String) -> Unit) {
    items(videos, key = { it.id }, contentType = { "video" }) { video ->
        PlaylistVideoCard(
            video = video,
            onClick = { onPlayVideo(video.url) },
            onLongPress = {},
            isWatched = video.url in watchedUrls,
            format = VideoCardFormat.Small,
            modifier = Modifier.width(SHELF_CARD_WIDTH),
        )
    }
}

@Composable
private fun ShelfTitle(tab: LibraryTab, onOpenShelf: (LibraryTab) -> Unit) {
    val label = libraryTabLabel(tab)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(R.string.library_shelf_open, label),
                role = Role.Button,
            ) { onOpenShelf(tab) }
            .padding(start = Space.edge, end = Space.md, top = Space.md, bottom = Space.xs)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.library_shelf_see_all),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShelfPlaylist(title: String, coverUrl: String?, count: Int, onClick: () -> Unit) {
    PlaylistCover(
        title = title,
        coverUrl = coverUrl,
        caption = pluralStringResource(R.plurals.playlist_card_video_count, count, count),
        onClick = onClick,
        modifier = Modifier.width(SHELF_CARD_WIDTH),
    )
}

internal fun HistoryItem.asPlaylistVideo() = PlaylistVideo(
    id = id,
    url = url,
    title = title,
    thumbnailUrl = thumbnailUrl,
    durationSeconds = durationSeconds,
    position = 0,
    channelName = channelName,
    channelUrl = channelUrl,
    channelAvatarUrl = channelAvatarUrl,
    viewCount = 0L,
)

private const val SHELF_LIMIT = 10
private val SHELF_CARD_WIDTH = 204.dp
