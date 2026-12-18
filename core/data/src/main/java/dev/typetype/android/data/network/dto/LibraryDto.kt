package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class HistoryItemDto(
    val id: String,
    val url: String,
    val title: String,
    val thumbnail: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatar: String = "",
    val duration: Long,
    val progress: Long,
    val watchedAt: Long,
    val hiddenFromContinue: Boolean = false,
)

@Serializable
data class FavoriteItemDto(
    val videoUrl: String,
    val favoritedAt: Long,
    val title: String = "",
    val thumbnail: String = "",
    val duration: Long = 0L,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatar: String = "",
    val viewCount: Long = 0L,
)

@Serializable
data class WatchLaterItemDto(
    val url: String,
    val title: String,
    val thumbnail: String,
    val duration: Long,
    val addedAt: Long,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatar: String = "",
    val viewCount: Long = 0L,
)

@Serializable
data class PlaylistVideoDto(
    val id: String,
    val url: String,
    val title: String,
    val thumbnail: String,
    val duration: Long,
    val position: Int,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatar: String = "",
    val viewCount: Long = 0L,
)

@Serializable
data class PlaylistDto(
    val id: String,
    val name: String,
    val description: String = "",
    val videos: List<PlaylistVideoDto> = emptyList(),
    val videoCount: Int = videos.size,
    val createdAt: Long,
)

@Serializable
data class SavedPublicPlaylistDto(
    val id: String,
    val publicPlaylistId: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val uploaderName: String,
    val streamCount: Long,
    val playlistType: String,
    val savedAt: Long,
)

@Serializable
data class SavePublicPlaylistRequest(
    val url: String,
)
