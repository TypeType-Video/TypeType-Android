package dev.typetype.android.data.remote

import dev.typetype.android.data.network.dto.RemoteCommandBody
import dev.typetype.android.data.network.dto.RemoteTvDto
import dev.typetype.android.data.network.dto.RemoteVideoDto
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteKey
import dev.typetype.android.domain.remote.RemoteQueuedVideo
import dev.typetype.android.domain.remote.RemoteTvScreen
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteControlMappingTest {
    @Test
    fun eventsAreReadLineByLine() {
        val parser = RemoteSseParser()
        val lines = listOf(": keep-alive", "", "event: state", "data: {\"deviceId\":\"tv-1\"}", "", "event: gone", "data: {}", "")
        val events = lines.mapNotNull(parser::accept)
        assertEquals(listOf("state" to "{\"deviceId\":\"tv-1\"}", "gone" to "{}"), events)
    }

    @Test
    fun commandsGoOutWithTheServerFields() {
        assertEquals("key", RemoteCommand.Press(RemoteKey.Down).toBody().kind)
        assertEquals("down", RemoteCommand.Press(RemoteKey.Down).toBody().key)
        assertEquals(-10_000L, RemoteCommand.Skip(-10_000).toBody().skipMs)
        assertEquals(42_000L, RemoteCommand.Seek(42_000).toBody().positionMs)
        assertEquals("lofi", RemoteCommand.Type("lofi").toBody().text)
        assertEquals("Chambre", RemoteCommand.Rename("Chambre").toBody().name)
        assertEquals("https://www.youtube.com/watch?v=x", RemoteCommand.Open("https://www.youtube.com/watch?v=x").toBody().url)
        assertNull(RemoteCommand.Open("https://www.youtube.com/watch?v=x").toBody().positionMs)
        assertEquals(150_000L, RemoteCommand.Open("https://www.youtube.com/watch?v=x", 150_000).toBody().positionMs)
        assertEquals("wake", RemoteCommand.Wake.toBody().kind)
    }

    @Test
    fun aQueuedVideoGoesOutAsTheServerReadsIt() {
        val json = Json { explicitNulls = false; encodeDefaults = true }
        val video = RemoteQueuedVideo("https://www.youtube.com/watch?v=x", "Long video", "Someone", "https://i.ytimg.com/vi/x/hq.jpg", 5400)
        assertEquals(
            """{"kind":"queue_next","video":{"url":"https://www.youtube.com/watch?v=x","title":"Long video","channel":"Someone",""" +
                """"thumbnail":"https://i.ytimg.com/vi/x/hq.jpg","durationSeconds":5400}}""",
            json.encodeToString(RemoteCommandBody.serializer(), RemoteCommand.Queue(video, next = true).toBody()),
        )
        assertEquals("queue", RemoteCommand.Queue(video, next = false).toBody().kind)
    }

    @Test
    fun aTvReadsItsScreenAndVideo() {
        val tv = RemoteTvDto(
            deviceId = "tv-1",
            name = "",
            screen = "player",
            video = RemoteVideoDto(url = "https://www.youtube.com/watch?v=x", title = "A video", thumbnail = ""),
            positionMs = 5_000,
            durationMs = 60_000,
            playing = true,
        ).toDomain()
        assertEquals("tv-1", tv.name)
        assertEquals(RemoteTvScreen.Player, tv.screen)
        assertEquals("A video", tv.video?.title)
        assertNull(tv.video?.thumbnailUrl)
        assertEquals(RemoteTvScreen.Home, RemoteTvDto(deviceId = "tv-2", screen = "somewhere-new").toDomain().screen)
        assertNull(RemoteTvDto(deviceId = "tv-3", video = RemoteVideoDto()).toDomain().video)
    }
}
