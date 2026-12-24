package dev.typetype.android.feature.subscriptions

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.domain.feed.Video
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

internal sealed interface FeedEntry {
    data class Day(val date: LocalDate) : FeedEntry

    /** [opensDay] marks the latest video of a day, the one that gets the large image. */
    data class Item(val video: Video, val opensDay: Boolean) : FeedEntry
}

internal fun Video.publishedMillis(): Long = publishedAtMillis?.takeIf { it > 0L } ?: uploadedAtMillis

/**
 * Cuts the feed by day. The server sorts by date but a premiere or a late correction can sit a little out of place:
 * a new day opens only when a video is older than the day on screen, so no day is named twice.
 */
internal fun List<Video>.byDay(zone: ZoneId = ZoneId.systemDefault()): List<FeedEntry> {
    val entries = ArrayList<FeedEntry>(size + DAYS_HINT)
    var current: LocalDate? = null
    var opens = true
    for (video in this) {
        val millis = video.publishedMillis()
        // A day sent as midnight UTC is that day everywhere: read in the zone of the phone it would slip to the eve.
        val date = when {
            millis <= 0L -> null
            millis.isDateOnly() -> Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            else -> Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        }
        if (date != null && (current == null || date.isBefore(current))) {
            current = date
            opens = true
            entries += FeedEntry.Day(date)
        }
        entries += FeedEntry.Item(video, opens)
        opens = false
    }
    return entries
}

@Composable
internal fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> stringResource(R.string.subscriptions_day_today)
    today.minusDays(1) -> stringResource(R.string.subscriptions_day_yesterday)
    else -> remember(date, today.year) { longDay(date, sameYear = date.year == today.year, Locale.getDefault()) }
}

internal fun longDay(date: LocalDate, sameYear: Boolean, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, if (sameYear) "EEEEdMMMM" else "EEEEdMMMMy")
    return DateTimeFormatter.ofPattern(pattern, locale).format(date).replaceFirstChar { it.titlecase(locale) }
}

private const val DAYS_HINT = 8
