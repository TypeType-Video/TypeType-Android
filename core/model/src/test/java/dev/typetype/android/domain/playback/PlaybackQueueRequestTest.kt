package dev.typetype.android.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackQueueRequestTest {
    @Test
    fun aTappedVideoStartsTheQueueAtItsPlace() {
        val state = PlaybackQueueRequest("list", entries("a", "b", "c"), startUrl = "b").toQueueState()

        assertEquals(listOf("a", "b", "c"), state?.entries?.map { it.videoUrl })
        assertEquals(1, state?.currentIndex)
        assertEquals("a", state?.previous?.videoUrl)
        assertEquals("c", state?.next?.videoUrl)
    }

    @Test
    fun playAllStartsAtTheFirstVideo() {
        val state = PlaybackQueueRequest("list", entries("", "a", "a", "b")).toQueueState()

        assertEquals(listOf("a", "b"), state?.entries?.map { it.videoUrl })
        assertEquals(0, state?.currentIndex)
    }

    @Test
    fun anEmptyPlaylistStartsNothing() {
        assertNull(PlaybackQueueRequest("list", entries("")).toQueueState())
    }

    @Test
    fun aNextPageAddsOnlyTheVideosNotQueuedYet() {
        val state = PlaybackQueueState(title = "list", entries = entries("a", "b"), currentIndex = 1)

        val appended = state.appendEntries(entries("b", "c", ""), shuffle = false)

        assertEquals(listOf("a", "b", "c"), appended?.entries?.map { it.videoUrl })
        assertEquals(1, appended?.currentIndex)
        assertNull(state.appendEntries(entries("a"), shuffle = false))
    }

    @Test
    fun aClearedQueueTakesNoPage() {
        assertNull(PlaybackQueueState().appendEntries(entries("a"), shuffle = false))
    }

    private fun entries(vararg urls: String) = urls.map { url ->
        PlaybackQueueEntry(videoUrl = url, title = url, thumbnailUrl = "", durationSeconds = 1L, channelName = "")
    }
}
