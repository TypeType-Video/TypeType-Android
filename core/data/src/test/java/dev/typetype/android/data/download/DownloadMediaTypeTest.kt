package dev.typetype.android.data.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadMediaTypeTest {
    @Test
    fun aVideoFileIsNamedAsAVideo() {
        assertEquals("video/mp4", downloadMediaTypeOf("Caminandes 3 - Llamigos.mp4"))
        assertEquals("video/webm", downloadMediaTypeOf("film.WEBM"))
    }

    @Test
    fun anAudioFileIsNamedAsAudio() {
        assertEquals("audio/mp4", downloadMediaTypeOf("score.v2.m4a"))
    }

    @Test
    fun anUnknownNameLeavesTheSystemDecide() {
        assertNull(downloadMediaTypeOf("Caminandes 3"))
        assertNull(downloadMediaTypeOf("notes.txt"))
    }
}
