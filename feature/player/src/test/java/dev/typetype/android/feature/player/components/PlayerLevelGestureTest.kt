package dev.typetype.android.feature.player.components

import org.junit.Assert.assertEquals
import androidx.compose.ui.geometry.Offset
import dev.typetype.android.feature.player.state.DragMode
import org.junit.Test

class PlayerLevelGestureTest {
    @Test
    fun `ambiguous diagonal does not capture seek`() {
        assertEquals(DragMode.None, pickDragMode(Offset(30f, 25f), 100f, 300f))
        assertEquals(DragMode.Seek, pickDragMode(Offset(40f, 25f), 100f, 300f))
    }

    @Test
    fun `upward drag raises the level gradually`() {
        assertEquals(0.75f, adjustLevelFraction(0.5f, -150f, 600f), 0.001f)
    }

    @Test
    fun `level stays inside the supported range`() {
        assertEquals(1f, adjustLevelFraction(0.9f, -500f, 300f), 0.001f)
        assertEquals(0f, adjustLevelFraction(0.1f, 500f, 300f), 0.001f)
    }

    @Test
    fun `volume keeps rising past the system maximum up to three times`() {
        assertEquals(1.5f, adjustLevelFraction(1f, -300f, 600f, 3f), 0.001f)
        assertEquals(3f, adjustLevelFraction(2.8f, -600f, 600f, 3f), 0.001f)
        assertEquals(2f, adjustVolumeFraction(1f, -300f, 600f), 0.001f)
        assertEquals(0.5f, adjustVolumeFraction(1f, 300f, 600f), 0.001f)
        assertEquals(0.75f, adjustVolumeFraction(0.5f, -150f, 600f), 0.001f)
        assertEquals(1f, volumeBoostOf(0.6f), 0.001f)
        assertEquals(2.2f, volumeBoostOf(2.2f), 0.001f)
    }

    @Test
    fun `short drag range cannot divide by zero`() {
        assertEquals(0f, adjustLevelFraction(0.5f, 1f, 0f), 0.001f)
    }

    @Test
    fun `level drag range follows the smaller viewport side`() {
        assertEquals(300f, levelDragRangePx(400f, 500f), 0.001f)
        assertEquals(300f, levelDragRangePx(500f, 400f), 0.001f)
    }

    @Test
    fun `side gestures use PipePipe compatible thirds`() {
        assertEquals(DragMode.Brightness, pickDragMode(Offset(0f, -30f), 100f, 300f))
        assertEquals(DragMode.Volume, pickDragMode(Offset(0f, -30f), 250f, 300f))
        assertEquals(DragMode.FullscreenEnter, pickDragMode(Offset(0f, -30f), 150f, 300f))
    }

}
