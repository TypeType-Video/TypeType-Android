package dev.typetype.android.domain.library

import dev.typetype.android.domain.feed.Video

data class HistoryItem(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val channelName: String,
    val channelUrl: String = "",
    val channelAvatarUrl: String = "",
    val durationSeconds: Long,
    val progressSeconds: Long,
    val watchedAtMillis: Long,
)

val HistoryItem.progressFraction: Float
    get() = if (durationSeconds > 0L) (progressSeconds / durationSeconds.toFloat()).coerceIn(0f, 1f) else 0f

fun HistoryItem.asVideo() = Video(
    id = id,
    url = url,
    title = title,
    thumbnailUrl = thumbnailUrl,
    uploaderName = channelName,
    uploaderUrl = channelUrl,
    uploaderAvatarUrl = channelAvatarUrl,
    uploaderVerified = false,
    durationSeconds = durationSeconds,
    isLive = false,
    viewCount = 0L,
    uploadedAtMillis = 0L,
    isShortFormContent = false,
    shortDescription = null,
)

data class WatchLaterItem(
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val addedAtMillis: Long,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatarUrl: String = "",
    val viewCount: Long = 0L,
)

data class FavoriteItem(
    val videoUrl: String,
    val favoritedAtMillis: Long,
    val title: String = "",
    val thumbnailUrl: String = "",
    val durationSeconds: Long = 0L,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatarUrl: String = "",
    val viewCount: Long = 0L,
)

data class PlaylistVideo(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val position: Int,
    val channelName: String = "",
    val channelUrl: String = "",
    val channelAvatarUrl: String = "",
    val viewCount: Long = 0L,
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val videos: List<PlaylistVideo>,
    val createdAtMillis: Long,
    val videoCount: Int = videos.size,
)
