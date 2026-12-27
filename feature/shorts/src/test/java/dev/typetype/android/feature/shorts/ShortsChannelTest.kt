package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.Video
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortsChannelTest {
    @Test
    fun aShortListedWithoutItsChannelTakesItFromTheVideo() {
        val channels = emptyMap<String, ShortsChannel>().learning("a", ShortsChannel("Pets", "channel/pets", "face"))

        val completed = short(name = "", avatar = "").completedBy(channels["a"])
        assertEquals("Pets", completed.uploaderName)
        assertEquals("channel/pets", completed.uploaderUrl)
        assertEquals("face", completed.uploaderAvatarUrl)
    }

    @Test
    fun whatTheListSaysStays() {
        val short = short(name = "Listed", avatar = "listed face").copy(uploaderUrl = "channel/listed")
        assertEquals(short, short.completedBy(ShortsChannel("Other", "channel/other", "other face")))
        assertEquals(short, short.completedBy(null))
    }

    @Test
    fun aLaterAnswerCompletesTheFirstOneAndErasesNothing() {
        val channels = emptyMap<String, ShortsChannel>()
            .learning("a", ShortsChannel("Pets", "channel/pets", ""))
            .learning("a", ShortsChannel("", "", "face"))
        assertEquals(ShortsChannel("Pets", "channel/pets", "face"), channels["a"])
    }

    private fun short(name: String, avatar: String) = Video(
        id = "a",
        url = "a",
        title = "Short",
        thumbnailUrl = "",
        uploaderName = name,
        uploaderUrl = "",
        uploaderAvatarUrl = avatar,
        uploaderVerified = false,
        durationSeconds = 20,
        isLive = false,
        viewCount = 1,
        uploadedAtMillis = 0,
        isShortFormContent = true,
        shortDescription = null,
    )
}
