package dev.typetype.android.data.layouts

import dev.typetype.android.domain.library.LibrarySectionSetting
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryLayoutEncodingTest {
    @Test
    fun `round trips the saved sections`() {
        val sections = listOf(LibrarySectionSetting("watch-later", true), LibrarySectionSetting("history", false))
        assertEquals(sections, decodeSections(encodeSections(sections)))
    }

    @Test
    fun `reads nothing from an empty or broken value`() {
        assertEquals(emptyList<LibrarySectionSetting>(), decodeSections(""))
        assertEquals(emptyList<LibrarySectionSetting>(), decodeSections("history,:1"))
    }
}
