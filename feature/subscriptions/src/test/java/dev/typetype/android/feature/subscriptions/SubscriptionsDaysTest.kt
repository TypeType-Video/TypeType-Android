package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.subscriptions.SubscriptionSummary
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionsDaysTest {
    @Test
    fun aDayOpensWithItsLatestVideo() {
        val entries = listOf(video("a", at(24, 20)), video("b", at(24, 8)), video("c", at(23, 23))).byDay(ZoneOffset.UTC)

        assertEquals(
            listOf("day 2026-12-24", "a large", "b line", "day 2026-12-23", "c large"),
            entries.map(::describe),
        )
    }

    @Test
    fun aVideoSlightlyOutOfPlaceDoesNotNameADayTwice() {
        val entries = listOf(video("a", at(23, 9)), video("b", at(24, 1)), video("c", at(23, 7))).byDay(ZoneOffset.UTC)

        assertEquals(listOf("day 2026-12-23", "a large", "b line", "c line"), entries.map(::describe))
    }

    @Test
    fun aLiveWithoutADateSitsAboveTheFirstDay() {
        val entries = listOf(video("live", 0L, live = true), video("a", at(24, 8))).byDay(ZoneOffset.UTC)

        assertEquals(listOf("live large", "day 2026-12-24", "a large"), entries.map(::describe))
    }

    @Test
    fun channelsWithAnUnopenedVideoOfTheLastDayLeadTheRail() {
        val now = at(24, 12)
        val rail = railChannels(
            channels = listOf(channel("old"), channel("seen"), channel("morning"), channel("live"), channel("night")),
            videos = listOf(
                video("o", at(21, 12), channel = "old"),
                video("s", at(24, 11), channel = "seen"),
                video("m", at(24, 9), channel = "morning"),
                video("l", 0L, live = true, channel = "live"),
                video("n", at(23, 22), channel = "night"),
            ),
            isWatched = { it.id == "s" },
            nowMillis = now,
        )

        assertEquals(listOf("live", "morning", "night"), rail.filter { it.fresh }.map { it.channel.name })
        assertEquals(listOf("old", "seen"), rail.filterNot { it.fresh }.map { it.channel.name })
    }

    @Test
    fun aVideoDatedByItsDayKeepsThatDayWestOfGreenwich() {
        val entries = listOf(video("a", at(24, 0))).byDay(ZoneId.of("America/Los_Angeles"))

        assertEquals(listOf("day 2026-12-24", "a large"), entries.map(::describe))
    }

    @Test
    fun aChannelFollowedByItsHandleIsMatchedByItsName() {
        val followed = SubscriptionSummary("https://www.video.example/@handle", "Handle", "", 0L)
        val rail = railChannels(
            channels = listOf(channel("old"), followed),
            videos = listOf(video("v", at(24, 9), channel = "Handle")),
            isWatched = { false },
            nowMillis = at(24, 12),
        )

        assertEquals(listOf("Handle"), rail.filter { it.fresh }.map { it.channel.name })
    }

    private fun describe(entry: FeedEntry): String = when (entry) {
        is FeedEntry.Day -> "day ${entry.date}"
        is FeedEntry.Item -> "${entry.video.id} ${if (entry.opensDay) "large" else "line"}"
    }

    private fun at(day: Int, hour: Int): Long =
        LocalDate.of(2026, 12, day).atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun channel(name: String) = SubscriptionSummary("https://www.video.example/channel/$name/", name, "", 0L)

    private fun video(id: String, millis: Long, live: Boolean = false, channel: String = "c") = Video(
        id = id,
        url = "https://video.example/$id",
        title = id,
        thumbnailUrl = "",
        uploaderName = channel,
        uploaderUrl = "https://video.example/channel/$channel",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 60L,
        isLive = live,
        viewCount = 1L,
        uploadedAtMillis = millis,
        isShortFormContent = false,
        shortDescription = null,
    )
}
