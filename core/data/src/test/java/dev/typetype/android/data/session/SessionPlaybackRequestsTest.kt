package dev.typetype.android.data.session

import dev.typetype.android.data.network.dto.SessionDeviceRequest
import dev.typetype.android.domain.session.ActivePlaybackSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPlaybackRequestsTest {
    private val device = SessionDeviceRequest("TypeType Android", "1.16.0", "device-1", "Phone", "android")
    private val json = Json {
        explicitNulls = false
        encodeDefaults = true
    }

    private fun snapshot(isLive: Boolean, durationMillis: Long?) = ActivePlaybackSnapshot(
        videoUrl = "https://www.twitch.tv/someone",
        title = "A live",
        thumbnailUrl = null,
        channelName = "Someone",
        positionMillis = -10L,
        durationMillis = durationMillis,
        isPaused = false,
        channelUrl = "https://www.twitch.tv/someone",
        isLive = isLive,
        playbackSpeed = 1.25f,
    )

    @Test
    fun `a live is reported with its channel and no duration`() {
        val request = snapshot(isLive = true, durationMillis = 60_000L).toRequest(device)
        val body = json.encodeToString(request)
        assertNull(request.durationMs)
        assertEquals(0L, request.positionMs)
        assertTrue(body.contains("\"isLive\":true"))
        assertTrue(body.contains("\"channelUrl\":\"https://www.twitch.tv/someone\""))
        assertTrue(body.contains("\"playbackSpeed\":1.25"))
        assertFalse(body.contains("durationMs"))
    }

    @Test
    fun `a video keeps its duration`() {
        val request = snapshot(isLive = false, durationMillis = 90_000L).toRequest(device)
        assertEquals(90_000L, request.durationMs)
        assertFalse(request.isLive)
        assertEquals("device-1", request.deviceId)
    }
}
