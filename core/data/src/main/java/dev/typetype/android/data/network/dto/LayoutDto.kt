package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LayoutDto(val items: List<LayoutItemDto> = emptyList())

@Serializable
data class LayoutItemDto(val id: String, val visible: Boolean)
