package dev.typetype.android.feature.settings.updates

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.appupdate.AppUpdateChannel
import dev.typetype.android.domain.appupdate.AppUpdateRelease
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppUpdateSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private var state by mutableStateOf(
        AppUpdateUiState(status = AppUpdateUiStatus.AVAILABLE, release = release(), sheetOpen = true),
    )

    private fun show() = compose.setContent {
        TypeTypeTheme {
            AppUpdateSheet(
                versionName = "1.15.0",
                state = state,
                actions = AppUpdateSheetActions(
                    onUpdate = { calls += "update" },
                    onIgnore = { calls += "ignore" },
                    onLater = { calls += "later" },
                    onCancel = { calls += "cancel" },
                    onIncludeBeta = { calls += "beta $it" },
                ),
            )
        }
    }

    @Test
    fun theSheetShowsBothVersionsAndOffersTheThreeChoices() {
        show()
        compose.onNodeWithText("v1.15.0").assertIsDisplayed()
        compose.onNodeWithText("v1.16.0").assertIsDisplayed()
        compose.onNodeWithText("Include beta versions").performClick()
        compose.onNodeWithText("Update").performClick()
        compose.onNodeWithText("Ignore").performClick()
        compose.waitForIdle()

        assertEquals(listOf("beta true", "update", "ignore"), calls)
    }

    @Test
    fun theDownloadShowsItsSpeedAndCanOnlyBeCancelled() {
        show()
        state = state.copy(
            status = AppUpdateUiStatus.DOWNLOADING,
            download = AppUpdateDownload(12_300_000, 45_600_000, 2_100_000),
        )
        compose.onNodeWithText("26%").assertIsDisplayed()
        compose.onNodeWithText("15 seconds left", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Later").assertDoesNotExist()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun theUpdateWaitsWhileAnotherChannelIsChecked() {
        state = state.copy(status = AppUpdateUiStatus.CHECKING)
        show()
        compose.onNodeWithText("Update").assertIsNotEnabled()
    }

    private fun release() = AppUpdateRelease(
        channel = AppUpdateChannel.GITHUB_STABLE,
        tagName = "v1.16.0",
        versionName = "1.16.0",
        versionCode = 11600,
        releaseNotes = "## New\n\n- See at once when your subscriptions have new videos",
        apkName = "app.apk",
        apkUrl = "https://example.test/app.apk",
        sha256 = "",
        apkSizeBytes = 45_600_000,
    )
}
