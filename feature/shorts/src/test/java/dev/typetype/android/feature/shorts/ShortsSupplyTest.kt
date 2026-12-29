package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.ShortsContinuation
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.Video
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShortsSupplyTest {
    private val state = MutableStateFlow(ShortsState())
    private val answers = ArrayDeque<Result<ShortsNext>>()
    private var asked = 0

    @Test
    fun aServerWithNothingForNowIsAskedAgainUntilTheFeedGoesOn() = runTest {
        val supply = supply()
        answers += page("a", "b", "c")
        repeat(3) { answers += page() }
        answers += page("d")
        supply.start()
        advanceUntilIdle()
        supply.more()
        runCurrent()
        assertTrue(state.value.isLoadingMore)
        assertTrue(state.value.hasMore)

        advanceUntilIdle()

        assertEquals(listOf("a", "b", "c", "d"), state.value.videos.map(Video::id))
        assertFalse(state.value.isLoadingMore)
        assertEquals(5, asked)
    }

    @Test
    fun aServerThatStaysEmptyIsAskedLessOften() = runTest {
        val supply = supply()
        answers += page("a")
        repeat(ShortsSupply.TRIES) { answers += page() }
        answers += page("b")
        supply.start()
        advanceUntilIdle()
        supply.more()
        advanceUntilIdle()
        assertTrue(state.value.hasMore)
        assertFalse(state.value.isLoadingMore)
        val before = asked

        supply.more()
        advanceTimeBy(ShortsSupply.DRY_MILLIS - 1)
        assertEquals(before, asked)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), state.value.videos.map(Video::id))
    }

    @Test
    fun aFailureStopsAskingAndTheNextRequestGoesOn() = runTest {
        val supply = supply()
        answers += page("a")
        answers += Result.failure(IOException())
        answers += page("b")
        supply.start()
        advanceUntilIdle()
        supply.more()
        advanceUntilIdle()
        assertTrue(state.value.loadMoreError)
        assertEquals(2, asked)

        supply.more()
        advanceUntilIdle()

        assertFalse(state.value.loadMoreError)
        assertEquals(listOf("a", "b"), state.value.videos.map(Video::id))
    }

    @Test
    fun anOlderServerGoesOnPastAPageAlreadySeenAndEnds() = runTest {
        val supply = supply()
        answers += Result.success(ShortsNext(listOf(video("a")), hasMore = true, continuation = ShortsContinuation.Subscriptions(1)))
        answers += Result.success(ShortsNext(listOf(video("a")), hasMore = true, continuation = ShortsContinuation.Subscriptions(2)))
        answers += Result.success(ShortsNext(listOf(video("b")), hasMore = false))
        supply.start()
        advanceUntilIdle()
        supply.more()
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), state.value.videos.map(Video::id))
        assertFalse(state.value.hasMore)
    }

    private fun TestScope.supply() = ShortsSupply(
        scope = CoroutineScope(coroutineContext),
        state = state,
        visit = ShortsVisit(),
        next = {
            asked++
            answers.removeFirst()
        },
        onAdded = {},
        onFailure = { state.update { it.copy(isLoadingMore = false, loadMoreError = true) } },
    )

    private fun page(vararg ids: String) = Result.success(ShortsNext(ids.map(::video), hasMore = true))

    private fun video(id: String) = Video(
        id = id, url = "https://www.youtube.com/shorts/$id", title = id, thumbnailUrl = "", uploaderName = "", uploaderUrl = "",
        uploaderAvatarUrl = "", uploaderVerified = false, durationSeconds = 20L, isLive = false, viewCount = 0L,
        uploadedAtMillis = 0L, isShortFormContent = true, shortDescription = null,
    )
}
