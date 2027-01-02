package dev.typetype.android.domain.twitch

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.livechat.ChatEmote

/** [refused]: Twitch took its access back, the account has to be linked again and nothing works with it until then. */
data class TwitchAccountStatus(val linked: Boolean, val name: String?, val refused: Boolean = false)

data class TwitchLinkCode(
    val deviceCode: String,
    val userCode: String,
    val activationUrl: String,
    val intervalSeconds: Int,
    val expiresInSeconds: Int,
)

sealed interface TwitchLinkPoll {
    data object Pending : TwitchLinkPoll

    data object SlowDown : TwitchLinkPoll

    data class Linked(val name: String) : TwitchLinkPoll
}

// Twitch device code login: the app shows a code, the viewer confirms it on twitch.tv/activate.
interface TwitchAccountRepository {
    suspend fun status(): Result<TwitchAccountStatus>

    suspend fun start(): Result<TwitchLinkCode>

    suspend fun poll(deviceCode: String): Result<TwitchLinkPoll>

    suspend fun unlink(): Result<Unit>

    /** The followed channels that are live, each with its live. */
    suspend fun followedLives(cursor: String? = null): Result<TwitchPage<TwitchChannel>>

    suspend fun followedVideos(cursor: String? = null): Result<TwitchPage<Video>>

    suspend fun followedChannels(cursor: String? = null): Result<TwitchPage<TwitchChannel>>

    suspend fun isFollowing(login: String): Result<Boolean>

    suspend fun setFollowing(login: String, follow: Boolean): Result<Unit>

    /** The Twitch emotes the linked account may use in this channel. */
    suspend fun emotes(login: String): Result<List<ChatEmote>>

    suspend fun sendChat(login: String, message: String): Result<Unit>

    suspend fun votePoll(pollId: String, choiceId: String): Result<Unit>
}
