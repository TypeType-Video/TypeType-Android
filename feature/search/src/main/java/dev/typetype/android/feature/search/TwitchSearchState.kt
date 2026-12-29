package dev.typetype.android.feature.search

import dev.typetype.android.R
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.domain.twitch.TwitchChannel

enum class TwitchSearchKind(val labelRes: Int) {
    Channels(R.string.search_filter_label_channels),
    Lives(R.string.twitch_search_lives),
    Categories(R.string.twitch_search_categories),
}

/** What one tab holds: only the list of its own kind is ever filled. */
data class TwitchSearchPage(
    val channels: List<TwitchChannel> = emptyList(),
    val lives: List<Video> = emptyList(),
    val categories: List<TwitchCategory> = emptyList(),
    val cursor: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreError: Boolean = false,
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
) {
    val size: Int get() = channels.size + lives.size + categories.size
}

data class TwitchSearchState(
    val query: String = "",
    val kind: TwitchSearchKind = TwitchSearchKind.Channels,
    val pages: Map<TwitchSearchKind, TwitchSearchPage> = emptyMap(),
) {
    val page: TwitchSearchPage get() = pages[kind] ?: TwitchSearchPage(isLoading = true)

    internal fun with(kind: TwitchSearchKind, page: TwitchSearchPage) = copy(pages = pages + (kind to page))
}

/** Twitch repeats results from one page to the next; a page that only repeats is the end. */
internal fun TwitchSearchPage.followedBy(next: TwitchSearchPage): TwitchSearchPage {
    val merged = TwitchSearchPage(
        channels = (channels + next.channels).distinctBy(TwitchChannel::login),
        lives = (lives + next.lives).distinctBy(Video::url),
        categories = (categories + next.categories).distinctBy(TwitchCategory::slug),
    )
    return merged.copy(cursor = next.cursor.takeIf { merged.size > size })
}
