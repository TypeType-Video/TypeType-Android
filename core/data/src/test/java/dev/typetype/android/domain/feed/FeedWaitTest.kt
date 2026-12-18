package dev.typetype.android.domain.feed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedWaitTest {
    private fun wait(elapsed: Long, remaining: Long, held: Boolean = false) = FeedWait(187, elapsed, remaining, held)

    @Test
    fun aShortWaitKeepsItsGreyCards() {
        assertFalse(wait(elapsed = 1_000, remaining = 30_000).isLong)
        assertFalse(wait(elapsed = 4_000, remaining = 1_000).isLong)
    }

    @Test
    fun aWaitThatLastsIsLong() {
        assertTrue(wait(elapsed = 3_000, remaining = 20_000).isLong)
        assertTrue(wait(elapsed = 5_000, remaining = 0).isLong)
    }

    @Test
    fun aRefusalIsToldAtOnce() {
        assertTrue(wait(elapsed = 0, remaining = 0, held = true).isLong)
    }

    @Test
    fun theTimeLeftIsRoundedUpToFiveSeconds() {
        assertEquals(25, wait(elapsed = 3_000, remaining = 20_001).secondsLeft)
        assertEquals(20, wait(elapsed = 3_000, remaining = 20_000).secondsLeft)
        assertEquals(0, wait(elapsed = 3_000, remaining = 0).secondsLeft)
    }
}
