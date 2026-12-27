package dev.typetype.android.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchServiceSelectorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf(SearchState())
    private var chosen = -1

    @Test
    fun selectingAServiceReportsItsAccountId() {
        show()

        composeRule.onNodeWithContentDescription("NicoNico").performClick()

        assertEquals(6, chosen)
    }

    @Test
    fun twitchIsOfferedOnlyWhereTheServerHasIt() {
        show()
        composeRule.onNodeWithContentDescription("Twitch").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("YouTube").assertIsSelected()

        state = state.copy(twitchAvailable = true)
        composeRule.onNodeWithContentDescription("Twitch").performClick()

        composeRule.onNodeWithContentDescription("Twitch").assertIsSelected()
        composeRule.onNodeWithContentDescription("YouTube").assertIsNotSelected()
    }

    private fun show() = composeRule.setContent {
        TypeTypeTheme {
            SearchServiceSelector(
                state = state,
                onServiceSelect = { chosen = it },
                onTwitchSelect = { state = state.copy(onTwitch = true) },
            )
        }
    }
}
