package dev.typetype.android.domain.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoTierTest {
    @Test
    fun `a wide film is named after its width`() {
        assertEquals(2160, videoTier(3840, 1608))
        assertEquals(1440, videoTier(2560, 1072))
        assertEquals(1080, videoTier(2048, 858))
        assertEquals(1080, videoTier(1920, 804))
        assertEquals(720, videoTier(1280, 536))
        assertEquals(480, videoTier(854, 358))
    }

    @Test
    fun `a standard or tall picture is named after its short side`() {
        assertEquals(2160, videoTier(3840, 2160))
        assertEquals(1080, videoTier(1080, 1920))
        assertEquals(1080, videoTier(1440, 1080))
        assertEquals(720, videoTier(960, 720))
    }

    @Test
    fun `an unknown width keeps the height`() {
        assertEquals(1080, videoTier(0, 1080))
        assertEquals(0, videoTier(0, 0))
    }
}
