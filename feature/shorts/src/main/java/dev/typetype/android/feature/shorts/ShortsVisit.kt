package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.ShortsContinuation
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.ShortsRequest
import dev.typetype.android.domain.feed.Video

/** What the next request has to tell: the Shorts watched since the last one, and the whole visit while nothing is kept. */
internal class ShortsVisit {
    private var played = emptyList<ShortPlayed>()
    private var earlier = emptyList<ShortPlayed>()
    private var kept = true
    private var continuation: ShortsContinuation? = null

    fun restart() {
        continuation = null
    }

    fun left(short: ShortPlayed) {
        played = played + short
    }

    fun request(held: List<Video>) = ShortsRequest(
        limit = if (held.isEmpty()) FIRST_PAGE else NEXT_PAGE,
        played = played,
        earlier = earlier,
        pending = held.takeLast(PENDING_MOST).map(Video::url),
        continuation = continuation,
    )

    fun answered(request: ShortsRequest, next: ShortsNext) {
        told(request.played, next.kept)
        continuation = next.continuation
    }

    /**
     * What to tell when the visit may end here, or null: nothing new, or nothing that would be kept. It is taken out at
     * once, since leaving the screen can say so twice, and [notParted] puts it back.
     */
    fun parting(): ShortsRequest? {
        if (played.isEmpty() || !kept || continuation != null) return null
        return ShortsRequest(limit = 1, played = played).also { played = emptyList() }
    }

    fun notParted(request: ShortsRequest) {
        played = request.played + played
    }

    private fun told(shorts: List<ShortPlayed>, remembered: Boolean) {
        played = played.drop(shorts.size)
        kept = remembered
        if (!remembered) earlier = (earlier + shorts).takeLast(EARLIER_MOST)
    }

    private companion object {
        const val FIRST_PAGE = 10
        const val NEXT_PAGE = 6
        const val PENDING_MOST = 40
        const val EARLIER_MOST = 300
    }
}
