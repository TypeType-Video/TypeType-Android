package dev.typetype.android.data.twitch

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.typetype.android.domain.twitch.toggleTwitchLanguage
import dev.typetype.android.domain.twitch.twitchLanguageQuery
import dev.typetype.android.domain.twitch.twitchLanguagesOf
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
    fun theChoiceIsKeptInTheWebOrderWithoutUnknownCodes() = withStore { store ->
        store.setLanguages(listOf("FR", "KLINGON", "DE"))
        assertEquals(listOf("DE", "FR"), store.languages.first())
    }

    @Test
    fun beforeAnyChoiceTheLivesAreInTheLanguageOfThePhone() = withStore { store ->
        assertEquals(listOf("FR"), store.languages.first())
    }

    @Test
    fun everyLanguageOnceAskedForStaysEveryLanguage() = withStore { store ->
        store.setLanguages(emptyList())
        assertEquals(emptyList<String>(), store.languages.first())
    }

    @Test
    fun thePhoneLanguagesBecomeTwitchCodes() {
        assertEquals(listOf("FR"), twitchLanguagesOf(listOf("fr-FR")))
        assertEquals(listOf("EN", "ZH_HK"), twitchLanguagesOf(listOf("zh-Hant-HK", "en-US")))
        assertEquals(listOf("NO"), twitchLanguagesOf(listOf("nb-NO")))
        assertEquals(emptyList<String>(), twitchLanguagesOf(listOf("tlh")))
    }

    private fun withStore(block: suspend (TwitchLanguageStore) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("twitch-languages").toFile()
        val job = Job()
        val file = File(directory, "languages.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }
        block(TwitchLanguageStore(dataStore) { listOf("FR") })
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
