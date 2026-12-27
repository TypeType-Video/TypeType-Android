package dev.typetype.android.data.twitch

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.typetype.android.data.network.dto.TwitchChatAssetsDto
import dev.typetype.android.data.network.dto.TwitchThirdPartyEmoteDto
import dev.typetype.android.data.network.dto.TwitchUserEmoteDto
import dev.typetype.android.data.network.dto.TwitchUserEmotesDto
import dev.typetype.android.domain.livechat.EmoteProvider
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TwitchChatStoreTest {
    @Test
    fun theLastEmoteComesFirstAndOnlyOnce() = withStore { store ->
        listOf("EZ", "Kappa", "EZ").forEach { store.noteEmote(it) }
        assertEquals(listOf("EZ", "Kappa"), store.recentEmotes.first())
    }

    @Test
    fun theChatStaysBesideTheVideoUntilItIsHidden() = withStore { store ->
        assertEquals(true, store.chatBesideVideo.first())
        store.setChatBesideVideo(false)
        assertEquals(false, store.chatBesideVideo.first())
    }

    @Test
    fun anEmoteKeepsItsServiceAndWhetherItIsTheChannelsOwn() {
        val assets = mergeChatAssets(
            channel = TwitchChatAssetsDto(emotes = listOf(TwitchThirdPartyEmoteDto("hat", "7/hat", provider = "7tv"))),
            global = TwitchChatAssetsDto(emotes = listOf(TwitchThirdPartyEmoteDto("EZ", "b/ez", provider = "bttv"))),
        ).emotes
        assertEquals(EmoteProvider.SevenTv to true, assets.getValue("hat").let { it.provider to it.ofChannel })
        assertEquals(EmoteProvider.BetterTtv to false, assets.getValue("EZ").let { it.provider to it.ofChannel })

        val account = TwitchUserEmotesDto(
            channelId = "7",
            emotes = listOf(TwitchUserEmoteDto("1", "spaceHi", "7"), TwitchUserEmoteDto("2", "Kappa", "0")),
        ).toEmotes()
        assertEquals(listOf(true, false), account.map { it.ofChannel })
    }

    private fun withStore(block: suspend (TwitchChatStore) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("twitch-chat").toFile()
        val job = Job()
        val file = File(directory, "chat.preferences_pb")
        block(TwitchChatStore(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }))
        job.cancelAndJoin()
        directory.deleteRecursively()
        Unit
    }
}
