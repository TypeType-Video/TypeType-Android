package dev.typetype.android.data.twitch

import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.network.TypeTypeApi
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.TwitchLiveAlertsDto
import dev.typetype.android.data.network.dto.TwitchLiveAlertsRequest
import dev.typetype.android.data.network.requireSuccessfulResponse
import dev.typetype.android.domain.twitch.TwitchLiveAlerts
import dev.typetype.android.domain.twitch.TwitchLiveAlertsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

@Singleton
class RemoteTwitchLiveAlertsRepository @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
) : TwitchLiveAlertsRepository {
    override suspend fun settings(): Result<TwitchLiveAlerts> = request { twitchLiveAlerts() }.map { response ->
        (response.body() ?: error("Empty Twitch live alerts response")).toDomain()
    }

    override suspend fun setEnabled(enabled: Boolean): Result<Unit> =
        request { setTwitchLiveAlerts(TwitchLiveAlertsRequest(enabled)) }.map { }

    override suspend fun setChannel(login: String, enabled: Boolean): Result<Unit> =
        request { setTwitchLiveChannelAlerts(login.lowercase(), TwitchLiveAlertsRequest(enabled)) }.map { }

    private suspend fun <T> request(block: suspend TypeTypeApi.() -> Response<T>): Result<Response<T>> = suspendRunCatching {
        val scope = activeAccountScope.require()
        val response = withContext(Dispatchers.IO) { apiHolder.require(scope).block() }
        activeAccountScope.verify(scope)
        response.requireSuccessfulResponse()
        response
    }
}

internal fun TwitchLiveAlertsDto.toDomain(): TwitchLiveAlerts =
    TwitchLiveAlerts(enabled = enabled, mutedChannels = mutedChannels.map(String::lowercase).toSet())
