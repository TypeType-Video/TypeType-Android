package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.SubscriptionsPage
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionsWatchTest {
    private val asked = mutableListOf<Long>()
    private val accepted = mutableListOf<Long>()
    private var answer: () -> Result<SubscriptionsPage> = { Result.success(page(1, refreshing = false)) }
    private var busy = false

    private fun page(generation: Long, refreshing: Boolean) =
        SubscriptionsPage(emptyList(), null, generation, generatedAtMillis = 1, refreshing = refreshing)

    private fun TestScope.watch() = SubscriptionsWatch({ currentTime }) {
        asked += currentTime
        answer()
    }

    private fun TestScope.show(watch: SubscriptionsWatch) = backgroundScope.launch {
        watch.run { page ->
            if (!busy) accepted += page.generation
            !busy
        }
    }

    @Test
    fun aFeedServerRefreshesIsAskedUntilItIsDone() = runTest {
        val watch = watch()
        watch.answered(refreshing = true)
        answer = { Result.success(page(asked.size.toLong(), refreshing = asked.size < 3)) }
        show(watch)
        advanceTimeBy(60_000)
        runCurrent()

        assertEquals(listOf(2_000L, 4_000L, 6_000L), asked)
        assertEquals(listOf(1L, 2L, 3L), accepted)
    }

    @Test
    fun aFreshFeedIsAskedAgainAfterTwelveMinutes() = runTest {
        val watch = watch()
        watch.answered(refreshing = false)
        show(watch)
        advanceTimeBy(25 * 60_000L)
        runCurrent()

        assertEquals(listOf(720_000L, 1_440_000L), asked)
    }

    @Test
    fun comingBackAsksAtOnce() = runTest {
        val watch = watch()
        watch.answered(refreshing = false)
        advanceTimeBy(8 * 60 * 60_000L)
        show(watch)
        runCurrent()

        assertEquals(1, asked.size)
    }

    @Test
    fun aPageThatComesWhileTheListLoadsIsAskedAgain() = runTest {
        val watch = watch()
        watch.answered(refreshing = true)
        busy = true
        show(watch)
        advanceTimeBy(2_001)
        busy = false
        advanceTimeBy(2_000)
        runCurrent()

        assertEquals(listOf(2_000L, 4_000L), asked)
        assertEquals(listOf(1L), accepted)
    }

    @Test
    fun aFailureWaitsForTheNextCheck() = runTest {
        val watch = watch()
        watch.answered(refreshing = true)
        answer = { Result.failure(IOException("down")) }
        show(watch)
        advanceTimeBy(10 * 60_000L)
        runCurrent()

        assertEquals(1, asked.size)
    }
}
