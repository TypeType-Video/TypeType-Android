package dev.typetype.android.data.twitch

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.typetype.android.domain.twitch.TwitchChatPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class TwitchChatStore @Inject constructor(private val dataStore: DataStore<Preferences>) : TwitchChatPreferences {
    override val recentEmotes: Flow<List<String>> = dataStore.data.map { it.recent() }.distinctUntilChanged()

    override val chatBesideVideo: Flow<Boolean> = dataStore.data.map { it[BESIDE] ?: true }.distinctUntilChanged()

    override suspend fun noteEmote(name: String) {
        dataStore.edit { prefs ->
            prefs[RECENT] = (listOf(name) + prefs.recent().filterNot { it == name }).take(MAX_RECENT).joinToString(SEPARATOR)
        }
    }

    override suspend fun setChatBesideVideo(shown: Boolean) {
        dataStore.edit { it[BESIDE] = shown }
    }

    private fun Preferences.recent(): List<String> = this[RECENT]?.split(SEPARATOR).orEmpty().filter { it.isNotBlank() }

    private companion object {
        val RECENT = stringPreferencesKey("twitch_recent_emotes")
        val BESIDE = booleanPreferencesKey("twitch_chat_beside_video")
        const val SEPARATOR = " "

        // More than a tab shows: those of another channel are kept aside until the viewer is back there.
        const val MAX_RECENT = 60
    }
}
