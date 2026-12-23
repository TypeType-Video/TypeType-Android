package dev.typetype.android.data.network.dto

import dev.typetype.android.domain.feed.Video

/** A list as the screens show it: a grid stops the app when two of its videos share an identity. */
fun List<VideoItem>.toDomainVideos(): List<Video> = map { it.toDomainVideo() }.distinctBy { it.url }

fun VideoItem.toDomainVideo(): Video = Video(
    id = id.ifBlank { url },
    url = url,
    title = title,
    thumbnailUrl = thumbnailUrl,
    uploaderName = uploaderName,
    uploaderUrl = uploaderUrl,
    uploaderAvatarUrl = uploaderAvatarUrl,
    uploaderVerified = uploaderVerified,
    durationSeconds = duration,
    isLive = isLive || streamType == "live_stream" || streamType == "audio_live_stream",
    viewCount = viewCount,
    uploadedAtMillis = uploaded,
    isShortFormContent = isShortFormContent,
    shortDescription = shortDescription,
    publishedAtMillis = publishedAt,
    isPostLive = isPostLive || streamType == "post_live_stream" ||
        streamType == "post_live_audio_stream",
    isLiveContent = isLiveContent,
    requiresMembership = requiresMembership,
)
