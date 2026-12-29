package dev.typetype.android.core.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatsTest {
    @Test
    fun `durations read the same for short and long videos`() {
        assertEquals("0:05", Formats.duration(5))
        assertEquals("1:02", Formats.duration(62))
        assertEquals("1:01:01", Formats.duration(3_661))
        assertEquals("0:00", Formats.duration(-4))
        assertEquals("7:44", Formats.durationOfMillis(464_900))
    }
}
