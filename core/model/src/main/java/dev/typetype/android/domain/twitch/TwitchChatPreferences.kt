package dev.typetype.android.domain.twitch

import kotlinx.coroutines.flow.Flow

/** What the phone remembers of the Twitch chat; none of it leaves the device. */
interface TwitchChatPreferences {
    val recentEmotes: Flow<List<String>>
    val chatBesideVideo: Flow<Boolean>

    suspend fun noteEmote(name: String)
    suspend fun setChatBesideVideo(shown: Boolean)
}
