package dev.typetype.android.core.ui.richtext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InteractiveTextTest {

    @Test
    fun `normalizes proxied links to their public target`() {
        assertEquals(
            "https://example.com/watch?v=abc&list=def",
            normalizeExternalUrl(
                "https://beta.example/api/proxy?url=" +
                    "https%3A%2F%2Fexample.com%2Fwatch%3Fv%3Dabc%26list%3Ddef",
            ),
        )
    }

    @Test
    fun `does not unwrap unrelated url query parameters`() {
        val url = "https://example.com/redirect?url=https%3A%2F%2Fother.example"
        assertEquals(url, normalizeExternalUrl(url))
    }

    private fun links(text: String) = interactiveTextRanges(text).filterIsInstance<InteractiveTextRange.Url>().map { it.value }

    @Test
    fun `finds links of the supported sites written without their scheme`() {
        assertEquals(
            listOf("https://twitch.tv/somechannel", "https://youtu.be/dQw4w9WgXcQ", "https://ch.nicovideo.jp/name"),
            links("Live: twitch.tv/somechannel, youtu.be/dQw4w9WgXcQ and（ch.nicovideo.jp/name）"),
        )
        assertEquals(emptyList<String>(), links("mail me@twitch.tv/x, notyoutube.com/a, twitch.tv or and/or"))
    }

    @Test
    fun `finds video numbers written alone`() {
        assertEquals(
            listOf("https://www.nicovideo.jp/watch/sm9", "https://www.bilibili.com/video/BV1xx411c7mD"),
            links("前回→sm9 と BV1xx411c7mD"),
        )
        assertEquals(emptyList<String>(), links("AV1 codec, asm9, sm9x, so good"))
        assertEquals(listOf("https://www.nicovideo.jp/watch/sm9"), links("https://www.nicovideo.jp/watch/sm9"))
    }

    @Test
    fun `parses minute and hour timestamps`() {
        val ranges = interactiveTextRanges("Intro 0:42, topic 1:02:03 and long 90:00")
            .filterIsInstance<InteractiveTextRange.Timestamp>()

        assertEquals(listOf(42_000L, 3_723_000L, 5_400_000L), ranges.map { it.positionMillis })
    }

    @Test
    fun `does not parse timestamps inside urls`() {
        val ranges = interactiveTextRanges("Watch https://example.test/watch?t=1:23 then 2:34")

        assertEquals(1, ranges.filterIsInstance<InteractiveTextRange.Url>().size)
        assertEquals(
            listOf(154_000L),
            ranges.filterIsInstance<InteractiveTextRange.Timestamp>().map { it.positionMillis },
        )
    }

    @Test
    fun `normalizes browser links and removes punctuation`() {
        val url = interactiveTextRanges("Docs: www.example.test/help.")
            .filterIsInstance<InteractiveTextRange.Url>()
            .single()

        assertEquals("https://www.example.test/help", url.value)
        assertTrue(url.endExclusive < "Docs: www.example.test/help.".length)
    }
}
