package dev.typetype.android.feature.home

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.VideoCardSkeleton
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope

/**
 * The home without the recommender. Trends are a ranking, read as a list with its places. Plain recommendations are a
 * feed that breathes: one large image, then a few lines. On a wide screen the grid already gives the rhythm.
 */
internal fun LazyGridScope.homeFeed(
    kind: HomeFeedKind,
    videos: List<Video>,
    loading: Boolean,
    wide: Boolean,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
) {
    val ranked = kind == HomeFeedKind.Trending
    item(key = "home-header", span = { GridItemSpan(maxLineSpan) }) {
        // Until the first videos are there nothing says which of the two the page is: the line stays empty, not wrong.
        HomeShelfHeader(
            title = when {
                loading && videos.isEmpty() -> ""
                ranked -> stringResource(R.string.home_section_trending)
                else -> stringResource(R.string.home_section_recommended)
            },
        )
    }
    if (loading && videos.isEmpty()) {
        items(HOME_SKELETON_SLOTS, key = { "home-skeleton-$it" }) {
            VideoCardSkeleton(if (wide && !ranked) VideoCardFormat.Large else VideoCardFormat.Row)
        }
    }
    itemsIndexed(
        items = videos,
        key = { _, video -> "home-${video.url}" },
        contentType = { index, _ -> feedFormat(index, ranked, wide) },
    ) { index, video ->
        VideoCard(
            video = video,
            format = feedFormat(index, ranked, wide),
            rank = (index + 1).takeIf { ranked },
            onClick = { onPlayVideo(video.url) },
            onChannelClick = { onOpenChannel(video.uploaderUrl) },
            onMenuAction = { action -> menuScope.onAction(action, video) },
            menuItemState = menuScope.stateFor(video),
        )
    }
}

private fun feedFormat(index: Int, ranked: Boolean, wide: Boolean): VideoCardFormat = when {
    ranked -> VideoCardFormat.Row
    wide || index % BREATH == 0 -> VideoCardFormat.Large
    else -> VideoCardFormat.Row
}

private const val BREATH = 5
private val HOME_SKELETON_SLOTS = (0 until 6).toList()
