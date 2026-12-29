package dev.typetype.android.feature.setup.addserver

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AddServerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun permanentDenialOffersAndroidSettings() {
        val settingsOpened = AtomicBoolean(false)
        composeRule.setContent {
            TypeTypeTheme {
                AddServerScreen(
                    state = AddServerState(
                        url = "http://192.168.1.20:8080",
                        localNetworkPermissionDenied = true,
                        localNetworkPermissionPermanentlyDenied = true,
                    ),
                    onAction = {},
                    onConnect = {},
                    onOpenAppSettings = { settingsOpened.set(true) },
                )
            }
        }

        composeRule.onNodeWithText("Open app settings").assertIsDisplayed().performClick()

        assertTrue(settingsOpened.get())
    }

    @Test
    fun remoteHttpRequiresExplicitUnencryptedTransportOptIn() {
        val action = AtomicReference<AddServerAction>()
        composeRule.setContent {
            TypeTypeTheme {
                AddServerScreen(
                    state = AddServerState(url = "http://video.example"),
                    onAction = action::set,
                    onConnect = {},
                    onOpenAppSettings = {},
                )
            }
        }

        composeRule.onNodeWithText("Allow unencrypted HTTP").assertIsDisplayed().performClick()

        assertEquals(AddServerAction.OnAllowCleartextHttpChange(true), action.get())
    }

    @Test
    fun aFoundInstanceIsNamedAndOffersTheGuestWayIn() {
        val action = AtomicReference<AddServerAction>()
        composeRule.setContent {
            TypeTypeTheme {
                AddServerScreen(
                    state = AddServerState(
                        url = "video.example",
                        found = FoundInstance("Salon", tagline = "Home videos", version = "1.25.0", guestAllowed = true),
                    ),
                    onAction = action::set,
                    onConnect = {},
                    onOpenAppSettings = {},
                    firstOpening = true,
                )
            }
        }

        composeRule.onNodeWithText("Welcome").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Instance found: Salon").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
        composeRule.onNodeWithText("Continue as guest").performClick()

        assertEquals(AddServerAction.OnContinueAsGuestClick, action.get())
    }

    @Test
    fun anInstanceWithoutGuestsOffersOnlyToContinue() {
        composeRule.setContent {
            TypeTypeTheme {
                AddServerScreen(
                    state = AddServerState(
                        url = "video.example",
                        found = FoundInstance("Salon", tagline = null, version = "1.25.0", guestAllowed = false),
                    ),
                    onAction = {},
                    onConnect = {},
                    onOpenAppSettings = {},
                )
            }
        }

        composeRule.onNodeWithText("Add an instance").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsDisplayed()
        composeRule.onNodeWithText("Continue as guest").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test
    fun anAddressThatDoesNotAnswerWhileTypingIsSaidWithoutAnError() {
        composeRule.setContent {
            TypeTypeTheme {
                AddServerScreen(
                    state = AddServerState(url = "video.example", notFound = true),
                    onAction = {},
                    onConnect = {},
                    onOpenAppSettings = {},
                )
            }
        }

        composeRule.onNodeWithText("No TypeType instance answers at this address.").assertIsDisplayed()
    }
}
