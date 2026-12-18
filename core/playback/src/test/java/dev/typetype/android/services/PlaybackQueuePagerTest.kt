package dev.typetype.android.services

import dev.typetype.android.domain.playback.PlaybackQueueEntry
import dev.typetype.android.domain.playback.PlaybackQueuePage
import dev.typetype.android.domain.playback.PlaybackQueuePageSource
import dev.typetype.android.domain.playback.PlaybackQueueState
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQueuePagerTest {
    private val queue = MutableStateFlow(PlaybackQueueState())
    private val pager = PlaybackQueuePager(CoroutineScope(Dispatchers.Unconfined), queue) { transform ->
        transform(queue.value)?.let { queue.value = it }
    }
    private var loads = 0

    @Test
    fun theNextPageWaitsUntilTenVideosAreLeft() {
        pager.reset(pages(listOf(urls("b", 30)), failFirst = false), shuffle = false)
        queue.value = state(urls("a", 20), currentIndex = 0)
        assertEquals(0, loads)

        queue.value = queue.value.copy(currentIndex = 10)

        assertEquals(1, loads)
        assertEquals(50, queue.value.entries.size)
        assertEquals(10, queue.value.currentIndex)
    }

    @Test
    fun theLastPageEndsTheLoading() {
        pager.reset(pages(listOf(urls("b", 2)), failFirst = false), shuffle = false)
        queue.value = state(urls("a", 2), currentIndex = 0)
        queue.value = queue.value.copy(currentIndex = 3)

        assertEquals(1, loads)
        assertEquals(4, queue.value.entries.size)
    }

    @Test
    fun aFailedPageIsAskedAgainOnTheNextVideo() {
        pager.reset(pages(listOf(urls("b", 2)), failFirst = true), shuffle = false)
        queue.value = state(urls("a", 3), currentIndex = 0)
        assertEquals(3, queue.value.entries.size)

        queue.value = queue.value.copy(currentIndex = 1)

        assertEquals(2, loads)
        assertEquals(5, queue.value.entries.size)
    }

    @Test
    fun aClearedQueueForgetsThePlaylist() {
        pager.reset(pages(listOf(urls("b", 2)), failFirst = false), shuffle = false)
        queue.value = PlaybackQueueState(title = "other")
        queue.value = state(urls("c", 2), currentIndex = 0)

        assertEquals(0, loads)
    }

    private fun pages(remaining: List<List<String>>, failFirst: Boolean): PlaybackQueuePageSource? {
        if (remaining.isEmpty()) return null
        var failing = failFirst
        return PlaybackQueuePageSource {
            loads += 1
            if (failing) {
                failing = false
                Result.failure(IOException("offline"))
            } else {
                val entries = remaining.first().map(::entry)
                Result.success(PlaybackQueuePage(entries, pages(remaining.drop(1), failFirst = false)))
            }
        }
    }

    private fun state(urls: List<String>, currentIndex: Int) =
        PlaybackQueueState(title = "list", entries = urls.map(::entry), currentIndex = currentIndex)

    private fun urls(prefix: String, count: Int) = (1..count).map { "$prefix$it" }

    private fun entry(url: String) =
        PlaybackQueueEntry(videoUrl = url, title = url, thumbnailUrl = "", durationSeconds = 1L, channelName = "")
}
