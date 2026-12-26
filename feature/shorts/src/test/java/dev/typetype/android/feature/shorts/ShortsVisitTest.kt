package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.ShortsContinuation
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.Video
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShortsVisitTest {
    private val visit = ShortsVisit()

    @Test
    fun whatWasWatchedIsToldOnceWhenItIsKept() {
        visit.left(played("a"))
        val first = visit.request(listOf(video("a"), video("b")))
        visit.left(played("b"))
        visit.answered(first, next(kept = true))

        assertEquals(listOf("a"), first.played.map(ShortPlayed::url))
        assertEquals(listOf("a", "b"), first.pending)
        val second = visit.request(emptyList())
        assertEquals(listOf("b"), second.played.map(ShortPlayed::url))
        assertEquals(emptyList<ShortPlayed>(), second.earlier)
    }

    @Test
    fun theWholeVisitIsToldAgainWhenNothingIsKept() {
        visit.left(played("a"))
        visit.answered(visit.request(emptyList()), next(kept = false))
        visit.left(played("b"))

        val second = visit.request(emptyList())
        assertEquals(listOf("a"), second.earlier.map(ShortPlayed::url))
        assertEquals(listOf("b"), second.played.map(ShortPlayed::url))
        assertNull(visit.parting())
    }

    @Test
    fun partingTellsWhatIsNewOnceAndKeepsItWhenItFails() {
        assertNull(visit.parting())
        visit.left(played("a"))
        val parting = requireNotNull(visit.parting())

        assertEquals(1, parting.limit)
        assertNull(visit.parting())

        visit.left(played("b"))
        visit.notParted(parting)
        assertEquals(listOf("a", "b"), visit.request(emptyList()).played.map(ShortPlayed::url))
    }

    @Test
    fun anOlderServerIsFollowedPageAfterPage() {
        visit.answered(visit.request(emptyList()), next(kept = true).copy(continuation = ShortsContinuation.Recommendations("2")))
        assertEquals(ShortsContinuation.Recommendations("2"), visit.request(emptyList()).continuation)
        visit.restart()
        assertNull(visit.request(emptyList()).continuation)
    }

    @Test
    fun loopsCountAndJumpsDoNot() {
        val count = ShortsWatchCount()
        assertNull(count.played(video("a")))
        listOf(0L, 1_000L, 2_000L, 0L, 1_000L, 9_000L, 9_500L).forEach { count.at(it, 10_000L) }

        val played = requireNotNull(count.played(video("a")))
        assertEquals(3.7, played.watchedSeconds, 0.01)
        assertEquals(10.0, played.durationSeconds, 0.0)
    }

    private fun next(kept: Boolean) = ShortsNext(emptyList(), hasMore = true, kept = kept)

    private fun played(url: String) = ShortPlayed(url, url, "", 20.0, 20.0)

    private fun video(url: String) = Video(
        id = url, url = url, title = url, thumbnailUrl = "", uploaderName = "", uploaderUrl = "", uploaderAvatarUrl = "",
        uploaderVerified = false, durationSeconds = 20L, isLive = false, viewCount = 0L, uploadedAtMillis = 0L,
        isShortFormContent = true, shortDescription = null,
    )
}
