package dev.typetype.android.data.twitch

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.typetype.android.domain.twitch.TwitchLanguageSettings
import dev.typetype.android.domain.twitch.sanitizeTwitchLanguages
import dev.typetype.android.domain.twitch.twitchLanguagesOf
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class TwitchLanguageStore internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val deviceLanguages: () -> List<String>,
) : TwitchLanguageSettings {
    @Inject
    constructor(dataStore: DataStore<Preferences>) : this(
        dataStore,
        { twitchLanguagesOf(listOf(Locale.getDefault().toLanguageTag())) },
    )

    // Until someone chooses, the lives are those of the language the phone speaks, not of every language at once.
    override val languages: Flow<List<String>> = dataStore.data
        .map { prefs -> prefs[KEY]?.let { sanitizeTwitchLanguages(it.split(',')) } ?: deviceLanguages() }
        .distinctUntilChanged()

    // "Every language" is written down as an empty choice: asking for all is not the same as never having chosen.
    override suspend fun setLanguages(languages: List<String>) {
        val chosen = sanitizeTwitchLanguages(languages)
        dataStore.edit { prefs -> prefs[KEY] = chosen.joinToString(",") }
    }

    private companion object {
        val KEY = stringPreferencesKey("twitch_languages")
    }
}
