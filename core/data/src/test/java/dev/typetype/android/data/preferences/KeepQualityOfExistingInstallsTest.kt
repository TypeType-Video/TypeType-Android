package dev.typetype.android.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class KeepQualityOfExistingInstallsTest {
    private val otherSetting = booleanPreferencesKey("player_autoplay")

    @Test
    fun `an existing install keeps 1080p`() = runBlocking {
        val migrated = KeepQualityOfExistingInstalls.migrate(preferencesOf(otherSetting to true))

        assertEquals("1080p", migrated[KEY_PLAYER_DEFAULT_QUALITY])
        assertFalse(KeepQualityOfExistingInstalls.shouldMigrate(migrated))
    }

    @Test
    fun `a new install starts on Auto and stays there`() = runBlocking {
        val first = KeepQualityOfExistingInstalls.migrate(emptyPreferences())
        val later = first.toMutablePreferences().apply { set(otherSetting, true) }.toPreferences()

        assertNull(first[KEY_PLAYER_DEFAULT_QUALITY])
        assertFalse(KeepQualityOfExistingInstalls.shouldMigrate(later))
    }

    @Test
    fun `a chosen quality is kept`() = runBlocking {
        val migrated = KeepQualityOfExistingInstalls.migrate(preferencesOf(KEY_PLAYER_DEFAULT_QUALITY to "720p"))

        assertEquals("720p", migrated[KEY_PLAYER_DEFAULT_QUALITY])
    }
}
