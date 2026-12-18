package dev.typetype.android.data.subscriptions

import dev.typetype.android.data.network.dto.SubscriptionGroupDto
import dev.typetype.android.data.network.dto.SubscriptionGroupHiddenRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionGroupContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `a group kept out of All says so`() {
        val group = json.decodeFromString<SubscriptionGroupDto>(
            """{"id":"g","name":"Daily","channelCount":3,"hiddenFromAll":true,"createdAt":1,"updatedAt":2}""",
        )
        assertTrue(group.hiddenFromAll)
    }

    @Test
    fun `an older server without the flag shows the group in All`() {
        assertFalse(json.decodeFromString<SubscriptionGroupDto>("""{"id":"g","name":"Daily"}""").hiddenFromAll)
    }

    @Test
    fun `hiding sends only the flag`() {
        assertEquals("""{"hiddenFromAll":true}""", json.encodeToString(SubscriptionGroupHiddenRequest(true)))
    }
}
