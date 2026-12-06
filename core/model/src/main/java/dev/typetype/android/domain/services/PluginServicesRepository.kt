package dev.typetype.android.domain.services

interface PluginServicesRepository {
    suspend fun searchable(): Result<List<PluginService>>
}
