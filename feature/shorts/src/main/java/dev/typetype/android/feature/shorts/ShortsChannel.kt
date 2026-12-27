package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.stream.Stream

/** Whose Short it is. YouTube lists many Shorts without it: only the video itself tells. */
data class ShortsChannel(
    val name: String,
    val url: String,
    val avatarUrl: String,
)

internal fun Stream.shortsChannel() = ShortsChannel(uploaderName, uploaderUrl, uploaderAvatarUrl)

internal fun Map<String, ShortsChannel>.learning(videoUrl: String, channel: ShortsChannel): Map<String, ShortsChannel> {
    val known = this[videoUrl]
    return this + (
        videoUrl to ShortsChannel(
            name = channel.name.ifBlank { known?.name.orEmpty() },
            url = channel.url.ifBlank { known?.url.orEmpty() },
            avatarUrl = channel.avatarUrl.ifBlank { known?.avatarUrl.orEmpty() },
        )
    )
}

internal fun Video.completedBy(channel: ShortsChannel?): Video = if (channel == null) this else copy(
    uploaderName = uploaderName.ifBlank { channel.name },
    uploaderUrl = uploaderUrl.ifBlank { channel.url },
    uploaderAvatarUrl = uploaderAvatarUrl.ifBlank { channel.avatarUrl },
)
