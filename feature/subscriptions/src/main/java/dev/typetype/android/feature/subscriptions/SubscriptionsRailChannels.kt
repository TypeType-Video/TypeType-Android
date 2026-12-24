package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.subscriptions.SubscriptionSummary
import dev.typetype.android.domain.subscriptions.canonicalChannelUrl

internal data class RailChannel(val channel: SubscriptionSummary, val fresh: Boolean)

/**
 * The followed channels in the order of the rail: those with a recent video not opened yet come first, the latest
 * first, then the others as the list gives them. Read from the feed already on screen, nothing is asked for.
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
        val window = if (millis.isDateOnly()) DATED_FRESH_MILLIS else FRESH_MILLIS
        val recent = video.isLive || nowMillis - millis in 0L..window
        if (!recent || isWatched(video)) continue
        // A channel followed by its handle comes back in the feed under its long address: the name ties the two.
        for (key in listOf(canonicalChannelUrl(video.uploaderUrl), nameKey(video.uploaderName))) {
            if (millis > (latestFresh[key] ?: Long.MIN_VALUE)) latestFresh[key] = millis
        }
    }
    fun SubscriptionSummary.freshAt(): Long? = latestFresh[canonicalChannelUrl(channelUrl)] ?: latestFresh[nameKey(name)]
    val (fresh, quiet) = channels.partition { it.freshAt() != null }
    return fresh.sortedByDescending { it.freshAt() }.map { RailChannel(it, fresh = true) } +
        quiet.map { RailChannel(it, fresh = false) }
}

/** Some sources date a video by its day only, sent as midnight UTC. */
internal fun Long.isDateOnly(): Boolean = this > 0L && this % DAY_MILLIS == 0L

private fun nameKey(name: String): String = "name:" + name.trim().lowercase()

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
private const val FRESH_MILLIS = DAY_MILLIS
private const val DATED_FRESH_MILLIS = 2L * DAY_MILLIS
