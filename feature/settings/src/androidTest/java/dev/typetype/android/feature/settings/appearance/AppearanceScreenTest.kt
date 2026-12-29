package dev.typetype.android.feature.settings.appearance

import android.os.Build
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.preferences.AccentColor
import dev.typetype.android.domain.preferences.AppPreferences
import dev.typetype.android.domain.preferences.AppearancePersonality
import dev.typetype.android.domain.preferences.AppearanceTheme
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class AppearanceScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun accentCellsExposeTheirLabelSelectionAndAction() {
        val selected = AtomicReference<AppearanceAction>()
        composeRule.setContent {
            TypeTypeTheme {
                AppearanceScreen(
                    state = AppPreferences(accentColor = AccentColor.Blue),
                    onAction = selected::set,
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onAllNodes(hasScrollAction())[0].performScrollToIndex(9)
        composeRule.onNode(isSelectable() and hasText("Blue"))
            .assertIsSelected()
            .assertHasClickAction()
        composeRule.onNode(isSelectable() and hasText("Red"))
            .assertIsNotSelected()
            .performClick()

        assertEquals(AppearanceAction.SelectAccent(AccentColor.Red), selected.get())
    }

    @Test
    fun komiColorThemesExposeAllChoices() {
        val selected = AtomicReference<AppearanceAction>()
        composeRule.setContent {
            TypeTypeTheme {
                AppearanceScreen(
                    state = AppPreferences(),
                    onAction = selected::set,
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onAllNodes(hasScrollAction())[0].performScrollToIndex(4)
        // The typography group, now in sight on the same screen, also has a "TypeType" choice.
        composeRule.onAllNodesWithText("TypeType").onFirst().assertIsDisplayed()
        listOf("Dynamic", "Nord", "Cream", "Forest", "Plum").forEach { name ->
            composeRule.onNodeWithText(name).assertIsDisplayed()
        }
        composeRule.onNodeWithText("Forest").performClick()

        assertEquals(AppearanceAction.SelectTheme(AppearanceTheme.Forest), selected.get())
    }

    @Test
    fun accentCellsAreDisabledWhenDynamicColorsAreActive() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)

        composeRule.setContent {
            TypeTypeTheme {
                AppearanceScreen(
                    state = AppPreferences(appearanceTheme = AppearanceTheme.Dynamic),
                    onAction = {},
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onAllNodes(hasScrollAction())[0].performScrollToIndex(9)
        composeRule.onNode(isSelectable() and hasText("Red"))
            .assertIsNotEnabled()
    }

    @Test
    fun accentCellsRemainEnabledForMangaDynamicTheme() {
        composeRule.setContent {
            TypeTypeTheme {
                AppearanceScreen(
                    state = AppPreferences(
                        appearancePersonality = AppearancePersonality.Manga,
                        appearanceTheme = AppearanceTheme.Dynamic,
                    ),
                    onAction = {},
                    onNavigateBack = {},
                )
            }
        }

        val accentCell = isSelectable() and hasText("Red")
        composeRule.onAllNodes(hasScrollAction())[0].performScrollToNode(accentCell)
        composeRule.onNode(accentCell).assertIsEnabled()
    }
}
