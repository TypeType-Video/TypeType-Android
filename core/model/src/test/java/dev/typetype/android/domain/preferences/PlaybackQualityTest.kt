package dev.typetype.android.domain.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQualityTest {
    @Test
    fun `auto keeps the highest quality on unmetered networks`() {
        assertEquals(
            "2160p",
            effectivePlaybackQualityCap(
                defaultQuality = "auto",
                mobileDataQuality = "1080p",
                isMetered = false,
            ),
        )
    }

    @Test
    fun `auto uses the mobile cap on metered networks`() {
        assertEquals(
            "1080p",
            effectivePlaybackQualityCap(
                defaultQuality = "auto",
                mobileDataQuality = "1080p",
                isMetered = true,
            ),
        )
    }

    @Test
    fun `a lower default quality stays below the mobile cap`() {
        assertEquals(
            "720p",
            effectivePlaybackQualityCap(
                defaultQuality = "720p",
                mobileDataQuality = "1080p",
                isMetered = true,
            ),
        )
    }

    @Test
    fun `a higher default quality is capped on mobile`() {
        assertEquals(
            "1080p",
            effectivePlaybackQualityCap(
                defaultQuality = "2160p",
                mobileDataQuality = "1080p",
                isMetered = true,
            ),
        )
    }

    @Test
    fun `quality names accept hdr suffixes`() {
        assertEquals("1440p", normalizePlaybackQuality("1440p HDR"))
    }

    @Test
    fun `auto follows the measured speed`() {
        assertEquals("1080p", autoCap(measured = 8_000_000L))
        assertEquals("720p", autoCap(measured = 4_000_000L))
        assertEquals("360p", autoCap(measured = 900_000L))
        assertEquals("2160p", autoCap(measured = 40_000_000L))
    }

    @Test
    fun `auto keeps the screen cap until a speed is measured`() {
        assertEquals("2160p", autoCap(measured = null))
        assertEquals("2160p", autoCap(measured = 0L))
    }

    @Test
    fun `a chosen quality ignores the measured speed`() {
        assertEquals(
            "1440p",
            effectivePlaybackQualityCap("1440p", "1080p", isMetered = false, measuredBitsPerSecond = 2_000_000L),
        )
    }

    @Test
    fun `the mobile cap still applies under a fast measured speed`() {
        assertEquals(
            "720p",
            effectivePlaybackQualityCap("auto", "720p", isMetered = true, measuredBitsPerSecond = 40_000_000L),
        )
    }

    private fun autoCap(measured: Long?): String =
        effectivePlaybackQualityCap("auto", "1080p", isMetered = false, measuredBitsPerSecond = measured)
}
