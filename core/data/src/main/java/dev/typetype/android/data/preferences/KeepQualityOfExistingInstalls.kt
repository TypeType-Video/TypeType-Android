package dev.typetype.android.data.preferences

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

internal val KEY_PLAYER_DEFAULT_QUALITY = stringPreferencesKey("player_default_quality")
private val KEY_DEFAULT_QUALITY_CHECKED = booleanPreferencesKey("player_default_quality_checked")

// Auto became the default quality in 1.15. An install that already has preferences and never chose a quality was
// playing in 1080p; it keeps 1080p, and only new installs start on Auto. The marker makes this run once per install.
internal object KeepQualityOfExistingInstalls : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData[KEY_DEFAULT_QUALITY_CHECKED] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val next = currentData.toMutablePreferences()
        if (currentData.asMap().isNotEmpty() && KEY_PLAYER_DEFAULT_QUALITY !in currentData) {
            next[KEY_PLAYER_DEFAULT_QUALITY] = "1080p"
        }
        next[KEY_DEFAULT_QUALITY_CHECKED] = true
        return next.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}
