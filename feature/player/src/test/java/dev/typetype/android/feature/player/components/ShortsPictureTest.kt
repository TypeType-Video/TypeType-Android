package dev.typetype.android.feature.player.components

import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsPictureTest {
    @Test
    fun aTallPhoneKeepsThePictureOnItsWholePage() {
        assertTrue(shortsCropLoss(1080, 2050) < SHORTS_CROP_LIMIT)
        assertEquals(IntSize(1080, 2050), shortsPictureSize(1080, 2050))
    }

    @Test
    fun aWidePageShowsThePictureWholeBetweenTwoMargins() {
        assertTrue(shortsCropLoss(800, 1140) > SHORTS_CROP_LIMIT)
        assertEquals(IntSize(641, 1140), shortsPictureSize(800, 1140))
    }

    @Test
    fun aVeryNarrowPageShowsThePictureWholeOnItsWidth() {
        assertEquals(IntSize(540, 960), shortsPictureSize(540, 1400))
    }

    @Test
    fun theFloatingWindowHasTheShapeOfThePicture() {
        assertEquals(IntSize(270, 480), shortsPictureSize(270, 480))
    }

    @Test
    fun aPageNotMeasuredYetCutsNothing() {
        assertEquals(0f, shortsCropLoss(0, 0), 0f)
    }
}
