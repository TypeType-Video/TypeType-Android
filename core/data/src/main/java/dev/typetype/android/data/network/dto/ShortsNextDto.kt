package dev.typetype.android.data.network.dto

import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.ShortsRequest
import kotlinx.serialization.Serializable

@Serializable
data class ShortPlayedDto(
    val url: String,
    val title: String,
    val channelUrl: String,
    val duration: Double,
    val watched: Double,
    val notInterested: Boolean = false,
)

@Serializable
data class ShortsNextRequestDto(
    val limit: Int,
    val played: List<ShortPlayedDto>,
    val earlier: List<ShortPlayedDto>,
    val pending: List<String>,
)

@Serializable
data class ShortsNextResponseDto(
    val items: List<VideoItem> = emptyList(),
    val hasMore: Boolean = false,
    val preparing: Boolean = false,
    val kept: Boolean = true,
)

internal fun ShortsRequest.toDto() = ShortsNextRequestDto(limit, played.map { it.toDto() }, earlier.map { it.toDto() }, pending)

private fun ShortPlayed.toDto() = ShortPlayedDto(url, title, channelUrl, durationSeconds, watchedSeconds, notInterested)
