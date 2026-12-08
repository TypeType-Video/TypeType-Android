package dev.typetype.android.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasuredBandwidthTest {
    @Test
    fun `the starting guess does not count`() {
        val measured = MeasuredBandwidth()
        measured.add(generation = 1, sampleElapsedMs = 0, sampleBytes = 0, bitrateEstimate = 2_400_000)
        measured.add(generation = 1, sampleElapsedMs = 300, sampleBytes = 100_000, bitrateEstimate = 610_000)

        assertNull(measured.bitsPerSecond(1))
    }

    @Test
    fun `an estimate counts after two seconds of transfers`() {
        val measured = MeasuredBandwidth()
        measured.add(generation = 1, sampleElapsedMs = 1_200, sampleBytes = 200_000, bitrateEstimate = 610_000)
        measured.add(generation = 1, sampleElapsedMs = 900, sampleBytes = 200_000, bitrateEstimate = 4_000_000)

        assertEquals(4_000_000L, measured.bitsPerSecond(1))
    }

    @Test
    fun `an estimate counts after 512 KiB of transfers`() {
        val measured = MeasuredBandwidth()
        measured.add(generation = 1, sampleElapsedMs = 50, sampleBytes = 600_000, bitrateEstimate = 90_000_000)

        assertEquals(90_000_000L, measured.bitsPerSecond(1))
    }

    @Test
    fun `a new network starts over`() {
        val measured = MeasuredBandwidth()
        measured.add(generation = 1, sampleElapsedMs = 50, sampleBytes = 600_000, bitrateEstimate = 90_000_000)

        assertNull(measured.bitsPerSecond(2))
        measured.add(generation = 2, sampleElapsedMs = 300, sampleBytes = 100_000, bitrateEstimate = 610_000)
        assertNull(measured.bitsPerSecond(2))
    }
}
