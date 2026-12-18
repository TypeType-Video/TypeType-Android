package dev.typetype.android.domain.notifications

import dev.typetype.android.domain.feed.Video

data class NotificationItem(
    val type: String,
    val title: String,
    val createdAtMillis: Long,
    val publishedAtMillis: Long,
    val channelUrl: String,
    val channelName: String,
    val channelAvatarUrl: String,
    val video: Video,
    val serviceId: Int = UNKNOWN_SERVICE_ID,
    val liveCategory: String? = null,
) {
    val isTwitchLive: Boolean get() = type == TWITCH_LIVE_NOTIFICATION

    val watchUrl: String get() = if (isTwitchLive) channelUrl else video.url
}

const val UNKNOWN_SERVICE_ID = -1
const val TWITCH_LIVE_NOTIFICATION = "twitch_live_started"

data class NotificationsPage(
    val items: List<NotificationItem>,
    val unreadCount: Int,
    val nextPage: Int?,
)

data class NotificationBadge(
    val isAvailable: Boolean = false,
    val unreadCount: Int = 0,
)
