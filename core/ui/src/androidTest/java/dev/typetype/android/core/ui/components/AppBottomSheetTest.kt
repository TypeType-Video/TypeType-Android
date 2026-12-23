package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class AppBottomSheetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aSheetNearlyAsTallAsTheScreenClosesWithOneSwipeDown() {
        var open by mutableStateOf(true)
        var statusBar = 0
        compose.setContent {
            val density = LocalDensity.current
            statusBar = WindowInsets.statusBars.getTop(density)
            val navigationBar = WindowInsets.navigationBars.getBottom(density)
            val height = LocalWindowInfo.current.containerSize.height - navigationBar - statusBar / 2
            if (open) {
                AppBottomSheet(
                    onDismissRequest = { open = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    dragHandle = null,
                ) {
                    Column(Modifier.testTag("menu").verticalScroll(rememberScrollState())) {
                        Box(Modifier.fillMaxWidth().height(with(density) { height.toDp() }))
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("the test needs a status bar", statusBar > 0)

        compose.onNodeWithTag("menu").performTouchInput {
            swipe(center, center.copy(y = center.y + 160.dp.toPx()), durationMillis = 350)
        }
        compose.waitForIdle()

        assertEquals(false, open)
    }
}
