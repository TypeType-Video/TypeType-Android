package dev.typetype.android.feature.player.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PipShapeTest {
    @Test
    fun wideVideoKeepsItsShape() {
        assertEquals(16f / 9f, pipShape(1920, 1080, 1f), 0.001f)
    }

    @Test
    fun tallVideoGetsATallWindow() {
        assertEquals(9f / 16f, pipShape(1080, 1920, 1f), 0.001f)
    }

    @Test
    fun shapesAndroidRefusesAreBroughtBackInside() {
        assertEquals(1f / 2.39f, pipShape(1080, 3840, 1f), 0.001f)
        assertEquals(2.39f, pipShape(3840, 1080, 1f), 0.001f)
    }

    @Test
    fun unknownSizeFallsBackToWide() {
        assertEquals(16f / 9f, pipShape(0, 0, 1f), 0.001f)
    }
}
