package dev.typetype.android.domain.services

interface PluginServicesRepository {
    suspend fun searchable(): Result<List<PluginService>>

    suspend fun effectiveService(saved: Int): Int {
        if (saved < PluginService.FIRST_ID) return saved
        val offered = searchable().getOrNull() ?: return saved
        return if (offered.any { it.serviceId == saved }) saved else DEFAULT_SERVICE
    }

    private companion object {
        const val DEFAULT_SERVICE = 0
    }
}
