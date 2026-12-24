package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.subscriptions.SubscriptionSummary

internal data class RailChannel(val channel: SubscriptionSummary, val fresh: Boolean)

/**
 * The followed channels in the order of the rail: those with a video of the last day not opened yet come first, the
 * latest first, then the others as the list gives them. Read from the feed already on screen, nothing is asked for.
 */
internal fun railChannels(
    channels: List<SubscriptionSummary>,
    videos: List<Video>,
    isWatched: (Video) -> Boolean,
    nowMillis: Long,
): List<RailChannel> {
    val latestFresh = HashMap<String, Long>()
    for (video in videos) {
        val millis = if (video.isLive) nowMillis else video.publishedMillis()
        val recent = video.isLive || nowMillis - millis in 0L..FRESH_MILLIS
        if (!recent || isWatched(video)) continue
        val key = channelKey(video.uploaderUrl)
        if (millis > (latestFresh[key] ?: Long.MIN_VALUE)) latestFresh[key] = millis
    }
    val (fresh, quiet) = channels.partition { channelKey(it.channelUrl) in latestFresh }
    return fresh.sortedByDescending { latestFresh[channelKey(it.channelUrl)] }.map { RailChannel(it, fresh = true) } +
        quiet.map { RailChannel(it, fresh = false) }
}

private fun channelKey(url: String): String = url.trimEnd('/').substringAfter("://").removePrefix("www.").lowercase()

private const val FRESH_MILLIS = 24L * 60L * 60L * 1000L
