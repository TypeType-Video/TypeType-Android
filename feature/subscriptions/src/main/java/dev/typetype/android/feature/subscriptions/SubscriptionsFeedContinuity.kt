package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.Video

internal fun mergeSubscriptionFirstPage(
    loadedVideos: List<Video>,
    firstPage: List<Video>,
): List<Video> {
    val refreshedUrls = firstPage.mapTo(mutableSetOf()) { video -> video.url }
    return (firstPage + loadedVideos.filterNot { video -> video.url in refreshedUrls })
        .distinctBy { video -> video.url }
}

// How many videos arrived above the one that led the feed when the user was last at its top.
internal fun newVideosAbove(videos: List<Video>, leaderId: String?): Int =
    videos.indexOfFirst { it.id == leaderId }.coerceAtLeast(0)
