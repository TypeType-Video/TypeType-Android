package dev.typetype.android.feature.live

import dev.typetype.android.domain.library.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Test

class UnfinishedBroadcastsTest {
    @Test
    fun onlyPastBroadcastsOfTwitchAreKeptInTheirOrder() {
        val begun = listOf(
            item("https://www.twitch.tv/videos/2"),
            item("https://www.youtube.com/watch?v=aaaaaaaaaaa"),
            item("https://clips.twitch.tv/SomeClip"),
            item("https://www.twitch.tv/videos/1"),
        )

        assertEquals(
            listOf("https://www.twitch.tv/videos/2", "https://www.twitch.tv/videos/1"),
            unfinishedBroadcasts(begun).map { it.url },
        )
    }

    private fun item(url: String) = HistoryItem(
        id = url, url = url, title = "", thumbnailUrl = "", channelName = "", durationSeconds = 100, progressSeconds = 50, watchedAtMillis = 1,
    )
}
