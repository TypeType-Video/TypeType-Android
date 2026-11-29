package dev.typetype.android.data.twitch

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.typetype.android.domain.twitch.toggleTwitchLanguage
import dev.typetype.android.domain.twitch.twitchLanguageQuery
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TwitchLanguageStoreTest {
    @Test
    fun theChoiceIsKeptInTheWebOrderWithoutUnknownCodes() = runBlocking {
        val directory = Files.createTempDirectory("twitch-languages").toFile()
        val job = Job()
        val file = File(directory, "languages.preferences_pb")
        val store = TwitchLanguageStore(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file })
        assertEquals(emptyList<String>(), store.languages.first())
        store.setLanguages(listOf("FR", "KLINGON", "DE"))
        assertEquals(listOf("DE", "FR"), store.languages.first())
        store.setLanguages(emptyList())
        assertEquals(emptyList<String>(), store.languages.first())
        job.cancelAndJoin()
        directory.deleteRecursively()
        Unit
    }

    @Test
    fun theQueryIsTheChosenCodesInLowerCase() {
        assertNull(twitchLanguageQuery(emptyList()))
        assertEquals("de", twitchLanguageQuery(listOf("DE")))
        assertEquals("en,zh_hk,other", twitchLanguageQuery(listOf("EN", "ZH_HK", "OTHER")))
    }

    @Test
    fun aToggleAddsInTheWebOrderAndRemovesAgain() {
        val chosen = toggleTwitchLanguage(toggleTwitchLanguage(emptyList(), "FR"), "DE")
        assertEquals(listOf("DE", "FR"), chosen)
        assertEquals(listOf("FR"), toggleTwitchLanguage(chosen, "DE"))
    }
}
