package dev.typetype.android.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R

/**
 * The server sends filter names as raw keys ("sortby", "ccommons", "past hour"). The ones a person meets on YouTube
 * are worded here in their language; anything else keeps the server's own word, only tidied.
 */
@Composable
internal fun searchFilterLabel(raw: String): String {
    val tidy = prettifyFilterLabel(raw)
    return KNOWN_FILTER_LABELS[tidy.lowercase()]?.let { stringResource(it) } ?: tidy
}

internal fun prettifyFilterLabel(raw: String): String {
    val value = raw.substringAfter(':').trim().removePrefix("sort_")
    return value.split('_', ' ')
        .filter(String::isNotBlank)
        .joinToString(" ") { word -> word.lowercase().replaceFirstChar(Char::titlecase) }
}

private val KNOWN_FILTER_LABELS = mapOf(
    "videos" to R.string.search_filter_label_videos,
    "channels" to R.string.search_filter_label_channels,
    "playlists" to R.string.search_filter_label_playlists,
    "music songs" to R.string.search_filter_label_music_songs,
    "music videos" to R.string.search_filter_label_music_videos,
    "music albums" to R.string.search_filter_label_music_albums,
    "music playlists" to R.string.search_filter_label_music_playlists,
    "music artists" to R.string.search_filter_label_music_artists,
    "sortby" to R.string.search_filter_label_sort_by,
    "relevance" to R.string.search_filter_label_relevance,
    "rating" to R.string.search_filter_label_rating,
    "view" to R.string.search_filter_label_views,
    "upload date" to R.string.search_filter_label_upload_date,
    "all" to R.string.search_filter_all,
    "past hour" to R.string.search_filter_label_past_hour,
    "past day" to R.string.search_filter_label_past_day,
    "past week" to R.string.search_filter_label_past_week,
    "past month" to R.string.search_filter_label_past_month,
    "past year" to R.string.search_filter_label_past_year,
    "duration" to R.string.search_filter_label_duration,
    "short video" to R.string.search_filter_label_short,
    "long video" to R.string.search_filter_label_long,
    "features" to R.string.search_filter_label_features,
    "hd" to R.string.search_filter_label_hd,
    "subtitles" to R.string.search_filter_label_subtitles,
    "ccommons" to R.string.search_filter_label_creative_commons,
    "3d" to R.string.search_filter_label_3d,
    "live" to R.string.search_filter_label_live,
    "purchased" to R.string.search_filter_label_purchased,
    "4k" to R.string.search_filter_label_4k,
    "location" to R.string.search_filter_label_location,
    "hdr" to R.string.search_filter_label_hdr,
)
