package dev.typetype.android.domain.twitch

data class TwitchLiveAlerts(val enabled: Boolean, val mutedChannels: Set<String>) {
    fun alertsFor(login: String): Boolean = enabled && login.lowercase() !in mutedChannels
}

// The server watches the channels the linked Twitch account follows and tells when one goes live.
interface TwitchLiveAlertsRepository {
    suspend fun settings(): Result<TwitchLiveAlerts>

    suspend fun setEnabled(enabled: Boolean): Result<Unit>

    suspend fun setChannel(login: String, enabled: Boolean): Result<Unit>
}
