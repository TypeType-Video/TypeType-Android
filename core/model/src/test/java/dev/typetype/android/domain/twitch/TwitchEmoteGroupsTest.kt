package dev.typetype.android.domain.twitch

import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.livechat.EmoteProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TwitchEmoteGroupsTest {
    private val account = listOf(
        ChatEmote("Kappa", "t/kappa", provider = EmoteProvider.Twitch),
        ChatEmote("spaceHi", "t/hi", provider = EmoteProvider.Twitch, ofChannel = true),
    )
    private val thirdParty = listOf(
        ChatEmote("peepoHat", "7/hat", provider = EmoteProvider.SevenTv, ofChannel = true),
        ChatEmote("EZ", "7/ez", provider = EmoteProvider.SevenTv),
        ChatEmote("RainTime", "7/rain", zeroWidth = true, provider = EmoteProvider.SevenTv),
        ChatEmote("Kappa", "b/kappa", provider = EmoteProvider.BetterTtv),
    )

    @Test
    fun eachTabHoldsItsEmotesAndAnEmptyOneIsLeftOut() {
        val groups = TwitchEmoteGroups.of(TwitchEmoteGroups.known(account, thirdParty), recentNames = listOf("EZ", "Unknown"))

        assertEquals(listOf(EmoteTab.Recent, EmoteTab.Channel, EmoteTab.Twitch, EmoteTab.SevenTv), groups.keys.toList())
        assertEquals(listOf("EZ"), groups.names(EmoteTab.Recent))
        assertEquals(listOf("spaceHi", "peepoHat"), groups.names(EmoteTab.Channel))
        assertEquals(listOf("Kappa"), groups.names(EmoteTab.Twitch))
        assertEquals(listOf("peepoHat", "EZ"), groups.names(EmoteTab.SevenTv))
    }

    @Test
    fun anEmoteEntersTheMessageAsAWordOfItsOwn() {
        assertEquals(EmoteInsertion("EZ ", 3), TwitchEmoteGroups.insert("", 0, 0, "EZ"))
        assertEquals(EmoteInsertion("gg EZ ", 6), TwitchEmoteGroups.insert("gg", 2, 2, "EZ"))
        assertEquals(EmoteInsertion("gg EZ wp", 5), TwitchEmoteGroups.insert("gg wp", 2, 2, "EZ"))
        assertNull(TwitchEmoteGroups.insert("a".repeat(499), 499, 499, "EZ"))
    }

    @Test
    fun aSearchPutsTheNamesThatBeginWithItFirst() {
        val known = TwitchEmoteGroups.known(account, thirdParty).values

        assertEquals(listOf("peepoHat", "Kappa", "spaceHi"), TwitchEmoteGroups.search(known, "P").map { it.name })
        assertEquals(emptyList<ChatEmote>(), TwitchEmoteGroups.search(known, " "))
    }

    private fun Map<EmoteTab, List<ChatEmote>>.names(tab: EmoteTab) = getValue(tab).map { it.name }
}
