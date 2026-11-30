package dev.typetype.android.services

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeBoostGainTest {
    @Test
    fun gainBecomesMillibelsUpToThreeTimes() {
        assertEquals(0, VolumeBoostGain.millibels(1f))
        assertEquals(602, VolumeBoostGain.millibels(2f))
        assertEquals(954, VolumeBoostGain.millibels(3f))
    }

    @Test
    fun gainOutsideTheRangeIsClamped() {
        assertEquals(0, VolumeBoostGain.millibels(0.4f))
        assertEquals(954, VolumeBoostGain.millibels(5f))
    }
}
