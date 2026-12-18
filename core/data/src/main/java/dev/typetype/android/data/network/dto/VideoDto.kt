package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class VideoItem(
    val id: String,
    val title: String,
    val url: String,
    val thumbnailUrl: String,
    val uploaderName: String,
    val uploaderUrl: String,
    val uploaderAvatarUrl: String,
    val duration: Long,
    val viewCount: Long,
    val uploadDate: String,
    val uploaded: Long,
    val streamType: String,
    val isShortFormContent: Boolean,
    val uploaderVerified: Boolean,
    val shortDescription: String? = null,
    val publishedAt: Long? = null,
    val isLive: Boolean = false,
    val isPostLive: Boolean = false,
    val isLiveContent: Boolean = false,
    val requiresMembership: Boolean = false,
)

@Serializable
data class HomeRecommendationsResponse(
    val items: List<VideoItem> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val algorithm: String? = null,
    val preparing: Boolean? = null,
    val rows: List<HomeRecommendationRowDto>? = null,
)

@Serializable
data class HomeRecommendationRowDto(
    val id: String,
    val title: String,
    val reason: String = "",
    val reasonRef: String? = null,
    val videoUrls: List<String> = emptyList(),
)

@Serializable
data class SubscriptionFeedResponse(
    val videos: List<VideoItem> = emptyList(),
    val nextpage: String? = null,
    val generation: Long? = null,
    val generatedAt: Long? = null,
    val refreshing: Boolean? = null,
    val code: String? = null,
    val retryAfterMs: Long? = null,
    val progress: SubscriptionFeedProgress? = null,
)

@Serializable
data class SubscriptionFeedProgress(
    val channels: Int = 0,
    val elapsedMs: Long = 0,
    val remainingMs: Long = 0,
    val held: Boolean = false,
)
