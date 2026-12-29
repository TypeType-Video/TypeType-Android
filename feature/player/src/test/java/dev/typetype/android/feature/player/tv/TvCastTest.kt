package dev.typetype.android.feature.player.tv

import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvScreen
import dev.typetype.android.domain.remote.RemoteTvVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvCastTest {
    private val video = "https://www.youtube.com/watch?v=sent"
    private val other = "https://www.youtube.com/watch?v=other"

    private fun tv(url: String? = null, playing: Boolean = true) = RemoteTv(
        deviceId = "tv-salon-0001",
        name = "Salon",
        screen = if (url == null) RemoteTvScreen.Home else RemoteTvScreen.Player,
        video = url?.let { RemoteTvVideo(it, "A video", "Someone", null) },
        positionMs = if (url == null) 0 else 60_000,
        durationMs = if (url == null) 0 else 600_000,
        playing = playing,
    )

    private fun opening(tv: RemoteTv = tv()) = TvCast(video, tv, startedAt = 0, before = tv.video?.url, positionMs = 30_000)

    @Test
    fun theVideoTheTvIsLeavingIsNotTheOneItWasSent() {
        val waiting = opening(tv(other)).after(tv(other), 500)
        assertNull(waiting.showing)
        assertEquals(30_000L, waiting.positionMs)
        assertEquals(video, waiting.after(tv(video), 900).showing)
        assertEquals("https://youtu.be/sent", waiting.after(tv("https://youtu.be/sent"), 900).showing)
    }

    @Test
    fun aTvThatOpensOnItsLastVideoStillGetsToTheOneItWasSent() {
        val onTheOldOne = opening().after(tv(other), 500)
        val between = onTheOldOne.after(tv().copy(screen = RemoteTvScreen.Player), 900)
        assertTrue(between.playing)
        assertEquals(video, between.after(tv(video), 1_400).showing)
    }

    @Test
    fun itEndsWhereTheVideoWasOnceTheTvMovesOn() {
        val playing = opening().after(tv(video), 10_000)
        val ended = playing.after(tv(other), 15_000)
        assertEquals(TvCastEnd.Stopped, ended.ended)
        assertEquals(65_000L, ended.position(99_000))
        assertEquals(TvCastEnd.Stopped, playing.after(tv(), 15_000).ended)
        assertEquals(ended, ended.after(tv(video), 16_000))
    }

    @Test
    fun thePlaceMovesBetweenTwoReportsAndStopsWithTheTv() {
        val playing = opening().after(tv(video), 10_000)
        assertTrue(playing.playing)
        assertEquals(64_000L, playing.position(14_000))
        assertEquals(600_000L, playing.position(10_000_000))
        assertEquals(60_000L, playing.after(tv(video, playing = false), 20_000).position(90_000))
    }

    @Test
    fun aCommandShowsBeforeTheTvReportsIt() {
        val playing = opening().after(tv(video), 10_000)
        assertEquals(62_000L, playing.commanded(RemoteCommand.Pause, 12_000).position(50_000))
        assertEquals(0L, playing.commanded(RemoteCommand.Skip(-90_000), 10_000).position(10_000))
        assertEquals(301_000L, playing.commanded(RemoteCommand.Seek(300_000), 12_000).position(13_000))
        assertEquals(playing, playing.commanded(RemoteCommand.Wake, 12_000))
    }
}
