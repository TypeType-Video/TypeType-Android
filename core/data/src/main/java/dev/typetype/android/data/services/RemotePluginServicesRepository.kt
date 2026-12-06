package dev.typetype.android.data.services

import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.ServiceDto
import dev.typetype.android.data.network.requireSuccessfulResponse
import dev.typetype.android.data.stream.resolveServerUrl
import dev.typetype.android.domain.server.ServerRepository
import dev.typetype.android.domain.services.PluginService
import dev.typetype.android.domain.services.PluginServicesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class RemotePluginServicesRepository @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
    private val serverRepository: ServerRepository,
) : PluginServicesRepository {
    private val mutex = Mutex()
    private var cached: CachedServices? = null

    override suspend fun searchable(): Result<List<PluginService>> = try {
        Result.success(load())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.failure(failure)
    }

    private suspend fun load(): List<PluginService> = mutex.withLock {
        val scope = activeAccountScope.require()
        val now = System.currentTimeMillis()
        cached?.takeIf { it.serverId == scope.serverId && now - it.storedAt < CACHE_TTL_MILLIS }
            ?.let { return@withLock it.services }
        val response = withContext(Dispatchers.IO) { apiHolder.require(scope).services() }
        response.requireSuccessfulResponse()
        val baseUrl = serverRepository.getServer(scope.serverId)?.baseUrl ?: error("Instance not found")
        val services = response.body().orEmpty().searchablePlugins(baseUrl)
        activeAccountScope.verify(scope)
        cached = CachedServices(scope.serverId, services, now)
        services
    }

    private data class CachedServices(
        val serverId: String,
        val services: List<PluginService>,
        val storedAt: Long,
    )

    private companion object {
        const val CACHE_TTL_MILLIS = 5 * 60 * 1_000L
    }
}

internal fun List<ServiceDto>.searchablePlugins(baseUrl: String): List<PluginService> =
    filter { it.kind == PLUGIN_KIND && it.available && SEARCH_CAPABILITY in it.capabilities && it.id >= PluginService.FIRST_ID }
        .map { PluginService(it.id, it.name, resolveServerUrl(baseUrl, it.icon)) }

private const val PLUGIN_KIND = "plugin"
private const val SEARCH_CAPABILITY = "search"
