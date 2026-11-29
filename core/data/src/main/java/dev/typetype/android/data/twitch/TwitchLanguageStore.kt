package dev.typetype.android.data.twitch

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.typetype.android.domain.twitch.TwitchLanguageSettings
import dev.typetype.android.domain.twitch.sanitizeTwitchLanguages
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class TwitchLanguageStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : TwitchLanguageSettings {
    override val languages: Flow<List<String>> = dataStore.data
        .map { prefs -> sanitizeTwitchLanguages(prefs[KEY].orEmpty().split(',')) }
        .distinctUntilChanged()

    override suspend fun setLanguages(languages: List<String>) {
        val chosen = sanitizeTwitchLanguages(languages)
        dataStore.edit { prefs ->
            if (chosen.isEmpty()) prefs.remove(KEY) else prefs[KEY] = chosen.joinToString(",")
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("twitch_languages")
    }
}
