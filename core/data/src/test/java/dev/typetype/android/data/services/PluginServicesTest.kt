package dev.typetype.android.data.services

import dev.typetype.android.data.network.dto.ServiceDto
import dev.typetype.android.domain.services.PluginService
import org.junit.Assert.assertEquals
import org.junit.Test

class PluginServicesTest {
    @Test
    fun `keeps only plugin services that are running and can search`() {
        val services = listOf(
            ServiceDto(id = 0, name = "YouTube", kind = "builtin", capabilities = listOf("search"), available = true),
            ServiceDto(id = 1000, name = "PeerTube", kind = "plugin", capabilities = listOf("search", "video"), available = true),
            ServiceDto(id = 1001, name = "Paused", kind = "plugin", capabilities = listOf("search"), available = false),
            ServiceDto(id = 1002, name = "Videos only", kind = "plugin", capabilities = listOf("video"), available = true),
        )

        assertEquals(
            listOf(PluginService(1000, "PeerTube", null)),
            services.searchablePlugins("https://instance.example/api/"),
        )
    }

    @Test
    fun `resolves the plugin icon on the instance`() {
        val services = listOf(
            ServiceDto(1000, "PeerTube", "plugin", listOf("search"), "/plugins/icons/1000?v=3", true),
        )

        assertEquals(
            "https://instance.example/api/plugins/icons/1000?v=3",
            services.searchablePlugins("https://instance.example/api/").single().iconUrl,
        )
    }
}
