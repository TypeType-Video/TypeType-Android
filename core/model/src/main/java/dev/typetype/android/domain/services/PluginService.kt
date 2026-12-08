package dev.typetype.android.domain.services

data class PluginService(
    val serviceId: Int,
    val name: String,
    val iconUrl: String?,
) {
    companion object {
        const val FIRST_ID = 1000
    }
}
