package dev.typetype.android.domain.twitch

import dev.typetype.android.domain.livechat.ChatEmote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmoteDraftTest {
    private val emotes = listOf("EZ", "Clap").associateWith { ChatEmote(it, "u/$it") }

    @Test
    fun aWordIsAnEmoteOnceASpaceClosesIt() {
        assertEquals(listOf(3 to 5, 6 to 10), EmoteDraft.words("gg EZ Clap wp", emotes).map { it.start to it.end })
        assertEquals(emptyList<EmoteWord>(), EmoteDraft.words("gg EZ", emotes))
        assertEquals(emptyList<EmoteWord>(), EmoteDraft.words("EZgg ", emotes))
    }

    @Test
    fun anEmoteIsErasedAtOnceAndTheRestLetterByLetter() {
        assertEquals(EmoteInsertion("gg ", 3), EmoteDraft.eraseWhole("gg EZ ", "gg EZ", emotes))
        assertEquals(EmoteInsertion("gg wp", 3), EmoteDraft.eraseWhole("gg EZ wp", "gg E wp", emotes))
        assertNull(EmoteDraft.eraseWhole("gg EZ ", "g EZ ", emotes))
        assertNull(EmoteDraft.eraseWhole("gg EZ wp", "gg EZ w", emotes))
        assertNull(EmoteDraft.eraseWhole("gg EZ ", "gg EZ a", emotes))
    }
}
