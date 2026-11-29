package dev.typetype.android.feature.live

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveLanguageNameTest {
    @Test
    fun languagesAreNamedInTheLanguageOfThePhone() {
        assertEquals("German", languageName("DE", Locale.ENGLISH, "Other"))
        assertEquals("Allemand", languageName("DE", Locale.FRENCH, "Autre"))
        assertEquals("Other", languageName("OTHER", Locale.ENGLISH, "Other"))
    }
}
