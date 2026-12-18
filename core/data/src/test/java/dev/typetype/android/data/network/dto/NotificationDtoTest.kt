package dev.typetype.android.data.network.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDtoTest {
    @Test
    fun mapsServerPageAndNumericContinuation() {
        val page = NotificationsResponseDto(
            items = listOf(notification()),
            unreadCount = 4,
            nextpage = "3",
        ).toDomain()

        assertEquals(4, page.unreadCount)
        assertEquals(3, page.nextPage)
        assertEquals("video", page.items.single().video.id)
        assertEquals(123L, page.items.single().publishedAtMillis)
    }

    @Test
    fun rejectsMalformedServerContinuation() {
        val response = NotificationsResponseDto(
            items = emptyList(),
            unreadCount = 0,
            nextpage = "opaque",
        )

        assertThrows(IllegalArgumentException::class.java) {
            response.toDomain()
        }
    }

    @Test
    fun aTwitchLiveOpensItsChannelAndKeepsItsCategory() {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val item = json.decodeFromString(NotificationsResponseDto.serializer(), TWITCH_PAGE).toDomain().items.single()

        assertTrue(item.isTwitchLive)
        assertEquals("https://www.twitch.tv/runner", item.watchUrl)
        assertEquals("Speedrun", item.title)
        assertEquals("Celeste", item.liveCategory)
    }

    @Test
    fun clampsNegativeUnreadCount() {
        val page = NotificationsResponseDto(
            items = emptyList(),
            unreadCount = -4,
        ).toDomain()

        assertEquals(0, page.unreadCount)
    }

    private fun notification() = NotificationItemDto(
        type = "subscription_new_video",
        title = "Channel uploaded a new video",
        createdAt = 122L,
        publishedAt = 123L,
        channelUrl = "channel",
        channelName = "Channel",
        channelAvatarUrl = "avatar",
        video = VideoItem(
            id = "video",
            title = "Title",
            url = "video-url",
            thumbnailUrl = "thumbnail",
            uploaderName = "Channel",
            uploaderUrl = "channel",
            uploaderAvatarUrl = "avatar",
            duration = 42L,
            viewCount = 7L,
            uploadDate = "",
            uploaded = 123L,
            streamType = "VIDEO_STREAM",
            isShortFormContent = false,
            uploaderVerified = false,
        ),
    )

    private companion object {
        const val TWITCH_PAGE = """{"items":[{"id":"x","type":"twitch_live_started","title":"Speedrun","createdAt":2,
"publishedAt":1,"channelUrl":"https://www.twitch.tv/runner","channelName":"Runner","channelAvatarUrl":"https://a/r.png",
"serviceId":-1,"serviceName":"Twitch","read":false,"video":{"id":"","title":"","url":"","thumbnailUrl":"","uploaderName":"",
"uploaderUrl":"","uploaderAvatarUrl":"","duration":0,"viewCount":0,"uploadDate":"","uploaded":0,"streamType":"",
"isShortFormContent":false,"uploaderVerified":false,"shortDescription":null,"publishedAt":null,"isLive":false,
"isPostLive":false,"isLiveContent":false,"requiresMembership":false},
"live":{"streamId":"s1","login":"runner","category":"Celeste"}}],"unreadCount":1}"""
    }
}
