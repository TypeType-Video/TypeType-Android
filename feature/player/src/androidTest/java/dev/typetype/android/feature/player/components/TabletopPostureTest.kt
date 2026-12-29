package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TabletopPostureTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pictureStaysAboveTheFoldAndControlsUnderIt() {
        show(TabletopFold(topPx = 120, bottomPx = 140, settled = true) { 1f })

        val picture = composeRule.onNodeWithTag("picture").fetchSemanticsNode().boundsInRoot
        val controls = composeRule.onNodeWithTag("controls").fetchSemanticsNode().boundsInRoot
        assertEquals(0f, picture.top)
        assertEquals(120f, picture.bottom)
        assertEquals(140f, controls.top)
    }

    @Test
    fun flatScreenGivesEverythingTheWholeHeight() {
        show(TabletopFold(topPx = 120, bottomPx = 140, settled = false) { 0f })

        val picture = composeRule.onNodeWithTag("picture").fetchSemanticsNode().boundsInRoot
        val controls = composeRule.onNodeWithTag("controls").fetchSemanticsNode().boundsInRoot
        assertEquals(picture, controls)
        assertEquals(0f, picture.top)
    }

    private fun show(fold: TabletopFold) {
        composeRule.setContent {
            Box(Modifier.requiredSize(300.dp)) {
                Box(Modifier.aboveFold(fold).testTag("picture"))
                Box(Modifier.underFold(fold).fillMaxSize().testTag("controls"))
            }
        }
    }
}
