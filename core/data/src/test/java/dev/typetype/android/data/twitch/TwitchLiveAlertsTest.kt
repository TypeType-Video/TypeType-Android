package dev.typetype.android.data.twitch

import dev.typetype.android.data.network.dto.TwitchLiveAlertsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TwitchLiveAlertsTest {
    @Test
    fun theServerAnswerKeepsMutedChannelsInLowerCase() {
        val alerts = Json.decodeFromString(
            TwitchLiveAlertsDto.serializer(),
            """{"enabled":true,"mutedChannels":["Runner"]}""",
        ).toDomain()

        assertEquals(setOf("runner"), alerts.mutedChannels)
        assertFalse(alerts.alertsFor("RUNNER"))
        assertTrue(alerts.alertsFor("speedy"))
        assertFalse(alerts.copy(enabled = false).alertsFor("speedy"))
    }
}
