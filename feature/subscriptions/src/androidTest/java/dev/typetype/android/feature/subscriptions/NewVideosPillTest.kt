package dev.typetype.android.feature.subscriptions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.typetype.android.domain.feed.Video
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NewVideosPillTest {
    @get:Rule
    val compose = createComposeRule()

    private val grid = LazyGridState()
    private var videos by mutableStateOf((1..30).map { video("old-$it") })

    private fun show() = compose.setContent {
        Box {
            NewVideosAbove(grid, videos)
            LazyVerticalGrid(GridCells.Fixed(1), state = grid) {
                items(videos, key = { it.id }) { Text(it.id, Modifier.height(200.dp)) }
            }
        }
    }

    private fun receiveTwoVideos() {
        videos = listOf(video("new-1"), video("new-2")) + videos
        compose.waitForIdle()
    }

    @Test
    fun aReaderFurtherDownKeepsTheirPlaceAndThePillLeadsToTheTop() {
        show()
        compose.runOnIdle { grid.requestScrollToItem(10) }
        compose.waitForIdle()
        compose.onNodeWithText("2 new videos").assertDoesNotExist()
        receiveTwoVideos()

        compose.onNodeWithText("old-11").assertIsDisplayed()
        compose.onNodeWithText("2 new videos").performClick()
        compose.waitForIdle()

        assertEquals(0, grid.firstVisibleItemIndex)
        compose.onNodeWithText("new-1").assertIsDisplayed()
        compose.onNodeWithText("2 new videos").assertDoesNotExist()
    }

    @Test
    fun aReaderAtTheTopWithTheNewVideosAboveIsTold() {
        show()
        receiveTwoVideos()

        compose.onNodeWithText("old-1").assertIsDisplayed()
        compose.onNodeWithText("2 new videos").assertIsDisplayed()
    }

    private fun video(id: String) = Video(
        id = id,
        url = "https://video.example/$id",
        title = id,
        thumbnailUrl = "",
        uploaderName = "Channel",
        uploaderUrl = "https://video.example/channel",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 60L,
        isLive = false,
        viewCount = 1L,
        uploadedAtMillis = 1L,
        isShortFormContent = false,
        shortDescription = null,
    )
}
