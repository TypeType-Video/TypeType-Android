package dev.typetype.android.feature.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteClockTest {
    @Test
    fun positionsReadLikeAPlayer() {
        assertEquals("0:00", clock(0))
        assertEquals("0:09", clock(9_999))
        assertEquals("7:44", clock(464_166))
        assertEquals("1:02:03", clock(3_723_000))
        assertEquals("0:00", clock(-5_000))
    }
}
