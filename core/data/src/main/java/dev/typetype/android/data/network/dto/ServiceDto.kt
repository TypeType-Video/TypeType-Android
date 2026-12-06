package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ServiceDto(
    val id: Int,
    val name: String = "",
    val kind: String = "",
    val capabilities: List<String> = emptyList(),
    val icon: String? = null,
    val available: Boolean = false,
)
