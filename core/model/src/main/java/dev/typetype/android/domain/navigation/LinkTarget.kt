package dev.typetype.android.domain.navigation

import dev.typetype.android.domain.twitch.TwitchUrls

enum class ChannelSection { Live, Playlists, Posts }

sealed interface LinkTarget {
    data class Video(val url: String, val startMillis: Long? = null) : LinkTarget

    data class Channel(val url: String, val section: ChannelSection? = null) : LinkTarget

    data class Playlist(val url: String) : LinkTarget

    data class Search(val query: String, val service: Int) : LinkTarget

    data class TwitchSearch(val query: String) : LinkTarget

    data class TwitchCategory(val slug: String) : LinkTarget

    // A b23.tv share link: only the server follows it to the real page.
    data class ShortLink(val code: String) : LinkTarget
}

val LinkTarget.needsTwitch: Boolean
    get() = when (this) {
        is LinkTarget.TwitchSearch, is LinkTarget.TwitchCategory -> true
        is LinkTarget.Channel -> TwitchUrls.parse(url) != null
        is LinkTarget.Video -> TwitchUrls.parse(url) != null
        else -> false
    }

internal const val YOUTUBE_SERVICE = 0
internal const val BILIBILI_SERVICE = 5
internal const val NICONICO_SERVICE = 6

internal fun searchFor(term: String?, service: Int): LinkTarget? = searchTerm(term)?.let { LinkTarget.Search(it, service) }

internal fun searchTerm(term: String?): String? = term?.trim()?.take(MAX_TERM)?.ifEmpty { null }

private const val MAX_TERM = 100
