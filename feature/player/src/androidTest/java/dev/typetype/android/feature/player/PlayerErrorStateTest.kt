package dev.typetype.android.feature.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.feature.player.error.StreamErrorClass
import dev.typetype.android.feature.player.error.StreamErrorKind
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlayerErrorStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun expiredAuthenticationExplainsRecoveryAndOpensAccounts() {
        val openedAccounts = AtomicBoolean(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    ErrorState(
                        classification = StreamErrorClass(
                            kind = StreamErrorKind.AuthenticationExpired,
                            rawMessage = null,
                            requestId = "request-auth",
                        ),
                        onNavigateBack = {},
                        onRetry = {},
                        onOpenAccounts = { openedAccounts.set(true) },
                        onOpenLinkedAccounts = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(
            "Your session expired. Open accounts to sign in again or start a new guest session.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Request request-auth").assertIsDisplayed()
        composeRule.onNodeWithText("Open accounts").assertIsDisplayed().performClick()

        assertTrue(openedAccounts.get())
    }

    @Test
    fun terminalPreparationFailureOffersFreshSessionRetry() {
        val retried = AtomicBoolean(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    ErrorState(
                        classification = StreamErrorClass(
                            kind = StreamErrorKind.SabrPreparationFailed,
                            rawMessage = null,
                            requestId = "request-playback",
                        ),
                        onNavigateBack = {},
                        onRetry = { retried.set(true) },
                        onOpenAccounts = {},
                        onOpenLinkedAccounts = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(
            "The server could not prepare this video. Retry to start a fresh playback session.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Request request-playback").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed().performClick()

        assertTrue(retried.get())
    }

    @Test
    fun videoNeedingAGoogleAccountOpensLinkedAccounts() {
        val opened = AtomicBoolean(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    ErrorState(
                        classification = StreamErrorClass(
                            kind = StreamErrorKind.YouTubeSessionRequired,
                            rawMessage = null,
                            youtubeUrl = "https://www.youtube.com/watch?v=abc",
                            youtubeLoginAvailable = true,
                        ),
                        onNavigateBack = {},
                        onRetry = {},
                        onOpenAccounts = {},
                        onOpenLinkedAccounts = { opened.set(true) },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Connect YouTube").assertIsDisplayed().performClick()

        assertTrue(opened.get())
    }

    @Test
    fun videoYoutubeBlocksOffersItsYoutubePageInsteadOfRetry() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    ErrorState(
                        classification = StreamErrorClass(
                            kind = StreamErrorKind.AgeRestricted,
                            rawMessage = null,
                            youtubeUrl = "https://www.youtube.com/watch?v=abc",
                            youtubeLoginAvailable = false,
                        ),
                        onNavigateBack = {},
                        onRetry = {},
                        onOpenAccounts = {},
                        onOpenLinkedAccounts = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Watch on YouTube").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertDoesNotExist()
    }
}
