package dev.typetype.android.data.services

import dev.typetype.android.domain.services.PluginService
import dev.typetype.android.domain.services.PluginServicesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class EffectiveServiceTest {
    @Test
    fun `keeps a plugin the instance still offers`() = runBlocking {
        assertEquals(1000, repository(Result.success(listOf(PEERTUBE))).effectiveService(1000))
    }

    @Test
    fun `falls back to YouTube when the plugin is gone`() = runBlocking {
        assertEquals(0, repository(Result.success(emptyList())).effectiveService(1000))
    }

    @Test
    fun `keeps the saved plugin when the list cannot be read`() = runBlocking {
        assertEquals(1000, repository(Result.failure(IllegalStateException())).effectiveService(1000))
    }

    @Test
    fun `leaves built-in services alone`() = runBlocking {
        assertEquals(6, repository(Result.success(emptyList())).effectiveService(6))
    }

    private fun repository(result: Result<List<PluginService>>) = object : PluginServicesRepository {
        override suspend fun searchable(): Result<List<PluginService>> = result
    }

    private companion object {
        val PEERTUBE = PluginService(1000, "PeerTube", null)
    }
}
