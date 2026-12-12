package dev.typetype.android.domain.publicplaylist

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.search.SearchPlaylist
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PublicPlaylistQueuePagesTest {
    private val requests = mutableListOf<String?>()
    private val repository = object : PublicPlaylistRepository {
        override suspend fun load(url: String, nextPage: String?): Result<PublicPlaylistPage> {
            requests += nextPage
            val next = if (nextPage == "page2") "page3" else null
            return Result.success(PublicPlaylistPage(playlist, listOf(video("$nextPage-video")), next))
        }
    }

    @Test
    fun aFullyLoadedPlaylistHasNoMorePages() {
        assertNull(repository.queuePages("list", cursor = null))
    }

    @Test
    fun eachPageCarriesTheCursorOfTheNextOne() = runBlocking {
        val second = repository.queuePages("list", "page2")?.next()?.getOrNull()
        val third = second?.more?.next()?.getOrNull()

        assertEquals(listOf("page2-video"), second?.entries?.map { it.videoUrl })
        assertEquals(listOf("page3-video"), third?.entries?.map { it.videoUrl })
        assertNull(third?.more)
        assertEquals(listOf("page2", "page3"), requests)
    }

    private val playlist = SearchPlaylist("list", "List", "list", "", "", 2L, "")

    private fun video(url: String) = Video(
        id = url,
        url = url,
        title = url,
        thumbnailUrl = "",
        uploaderName = "",
        uploaderUrl = "",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 1L,
        isLive = false,
        viewCount = 0L,
        uploadedAtMillis = 0L,
        isShortFormContent = false,
        shortDescription = null,
    )
}
