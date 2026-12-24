package dev.typetype.android.feature.settings.storage

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.download.DownloadFailure
import dev.typetype.android.domain.download.DownloadItem
import dev.typetype.android.domain.download.DownloadMediaMode
import dev.typetype.android.domain.download.DownloadSelection
import dev.typetype.android.domain.download.DownloadStage
import dev.typetype.android.domain.download.DownloadStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DownloadsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private val cancelled = mutableListOf<String>()
    private val retried = mutableListOf<String>()
    private val removed = mutableListOf<String>()

    @Test
    fun aFinishedFileSaysWhatItWeighsAndPlaysFromItsLine() {
        show(item("film", "Spring", DownloadStatus.Successful, sizeBytes = 2L * 1024 * 1024 * 1024))

        composeRule.onNodeWithText("1 file", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("play without a connection", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("720p", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Spring").performClick()

        assertEquals(listOf("film"), opened)
    }

    @Test
    fun removingAFinishedFileAsksFirst() {
        show(item("film", "Spring", DownloadStatus.Successful))

        composeRule.onNodeWithContentDescription("Remove").performClick()
        assertEquals(emptyList<String>(), removed)
        composeRule.onNodeWithText("Remove this file from the device?").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").performClick()

        assertEquals(listOf("film"), removed)
    }

    @Test
    fun aDownloadOnItsWayShowsHowFarItIsAndCanBeCancelled() {
        show(item("film", "Spring", DownloadStatus.Running, percent = 42, stage = DownloadStage.Downloading))

        composeRule.onNodeWithText("Downloading 42%").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Cancel").performClick()

        assertEquals(listOf("film"), cancelled)
    }

    @Test
    fun aFailedDownloadSaysWhyAndLeavesWithoutAQuestion() {
        show(item("film", "Spring", DownloadStatus.Failed, failure = DownloadFailure.Network))

        composeRule.onNodeWithText("Network connection failed").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retry").performClick()
        composeRule.onNodeWithContentDescription("Remove").performClick()

        assertEquals(listOf("film"), retried)
        assertEquals(listOf("film"), removed)
    }

    @Test
    fun withoutDownloadsThePageSaysHowToGetOne() {
        show()

        composeRule.onNodeWithText("No downloads yet").assertIsDisplayed()
        composeRule.onNodeWithText("The menu of a video offers Download.", substring = true).assertIsDisplayed()
    }

    private fun show(vararg downloads: DownloadItem) {
        composeRule.setContent {
            TypeTypeTheme {
                StorageSettingsScreen(
                    downloads = downloads.toList(),
                    snackbarHostState = SnackbarHostState(),
                    onNavigateBack = {},
                    onOpenDownload = { opened += it },
                    onCancelDownload = { cancelled += it },
                    onRetryDownload = { retried += it },
                    onRemoveDownload = { removed += it },
                )
            }
        }
    }

    private fun item(
        id: String,
        title: String,
        status: DownloadStatus,
        percent: Int? = null,
        stage: DownloadStage? = null,
        failure: DownloadFailure? = null,
        sizeBytes: Long? = null,
    ) = DownloadItem(
        requestId = id,
        systemDownloadId = 1L,
        title = title,
        fileName = "$title.mp4",
        selection = DownloadSelection(DownloadMediaMode.Video, maxHeight = 720),
        status = status,
        progressPercent = percent,
        stage = stage,
        failure = failure,
        createdAtMillis = 0L,
        sizeBytes = sizeBytes,
    )
}
