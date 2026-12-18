package dev.typetype.android.feature.settings.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateDownloadPaceTest {
    private var now = 1_000L
    private val pace = AppUpdateDownloadPace { now }

    private fun after(millis: Long, bytes: Long): AppUpdateDownload? {
        now += millis
        return pace.next(bytes, TOTAL)
    }

    @Test
    fun theSpeedComesAfterHalfASecondAndGivesTheTimeLeft() {
        assertNull(after(0, 0)?.bytesPerSecond)
        val download = after(500, 1_000_000)

        assertEquals(2_000_000L, download?.bytesPerSecond)
        assertEquals(4L, download?.secondsLeft)
        assertEquals(0.1f, download?.fraction)
    }

    @Test
    fun aResumedDownloadDoesNotCountWhatWasAlreadyThere() {
        after(0, 5_000_000)

        assertEquals(1_000_000L, after(1_000, 6_000_000)?.bytesPerSecond)
    }

    @Test
    fun aSuddenChangeOfSpeedIsSmoothed() {
        after(0, 0)
        after(500, 1_000_000)

        assertEquals(1_400_000L, after(500, 1_000_000)?.bytesPerSecond)
    }

    @Test
    fun updatesAreSpacedOutButTheEndIsAlwaysShown() {
        assertNotNull(after(0, 0))
        assertNull(after(50, 100))
        assertNotNull(after(200, 200))
        assertNotNull(after(1, TOTAL))
    }

    private companion object {
        const val TOTAL = 10_000_000L
    }
}
