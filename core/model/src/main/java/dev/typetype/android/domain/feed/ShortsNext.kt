package dev.typetype.android.domain.feed

/** What became of a Short once it left the screen. Loops count in [watchedSeconds]. */
data class ShortPlayed(
    val url: String,
    val title: String,
    val channelUrl: String,
    val durationSeconds: Double,
    val watchedSeconds: Double,
    val notInterested: Boolean = false,
)

/**
 * Asks for the Shorts that follow what was just [played]. [earlier] is the rest of the visit, told again only while the
 * server keeps nothing of it, and [pending] the Shorts already in hand.
 */
data class ShortsRequest(
    val limit: Int,
    val played: List<ShortPlayed> = emptyList(),
    val earlier: List<ShortPlayed> = emptyList(),
    val pending: List<String> = emptyList(),
    val continuation: ShortsContinuation? = null,
)

/** [continuation] only comes from a server that gives everyone the same list, page after page. */
data class ShortsNext(
    val videos: List<Video>,
    val hasMore: Boolean,
    val preparing: Boolean = false,
    val kept: Boolean = true,
    val continuation: ShortsContinuation? = null,
)
