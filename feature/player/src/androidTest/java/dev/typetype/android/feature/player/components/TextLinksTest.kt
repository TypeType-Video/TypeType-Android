package dev.typetype.android.feature.player.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.paging.PagingData
import dev.typetype.android.core.ui.links.LinkOpener
import dev.typetype.android.core.ui.links.LocalLinkOpener
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.domain.comments.CommentSearchPage
import dev.typetype.android.domain.comments.CommentsPage
import dev.typetype.android.domain.comments.CommentsRepository
import dev.typetype.android.domain.navigation.LinkTarget
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TextLinksTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private var dismissed = false

    @Test
    fun aLinkOfTheDescriptionGoesToTheAppFirst() {
        show(inside = true) {
            DescriptionSection(
                title = "Test video",
                viewCount = 1,
                releaseDateMillis = 0,
                description = "Live on twitch.tv/somechannel",
                videoUrl = VIDEO,
                onTimestampClick = {},
            )
        }
        composeRule.onNodeWithText("Test video").performClick()
        composeRule.onNodeWithText("twitch.tv", substring = true).performFirstLinkClick()
        assertEquals(listOf("https://twitch.tv/somechannel"), opened)
    }

    @Test
    fun aCommentLinkOpenedInTheAppClosesTheComments() {
        show(inside = true) { Comments() }
        clickCommentLink()
        assertEquals(listOf("https://youtu.be/aaaaaaaaaaa"), opened)
        assertTrue(dismissed)
    }

    @Test
    fun aCommentLinkThatLeavesTheAppKeepsTheComments() {
        show(inside = false) { Comments() }
        clickCommentLink()
        assertFalse(dismissed)
    }

    private fun clickCommentLink() {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText("Better one", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Better one", substring = true).performFirstLinkClick()
        composeRule.waitForIdle()
    }

    private fun show(inside: Boolean, content: @Composable () -> Unit) {
        val opener = object : LinkOpener {
            override fun open(link: String): Boolean {
                opened += link
                return inside
            }

            override fun open(target: LinkTarget) = Unit
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalLinkOpener provides opener) { MaterialTheme { content() } }
        }
    }

    @Composable
    private fun Comments() = CommentsSheet(
        pagingFlow = flowOf(PagingData.from(listOf(COMMENT))),
        videoUrl = VIDEO,
        commentsRepository = NoComments,
        onDismiss = { dismissed = true },
        onTimestampClick = {},
    )

    private object NoComments : CommentsRepository {
        private fun <T> none() = Result.failure<T>(IllegalStateException())
        override suspend fun loadPage(videoUrl: String, nextpage: String?): Result<CommentsPage> = none()
        override suspend fun loadReplies(videoUrl: String, repliesPage: String): Result<CommentsPage> = none()
        override suspend fun searchComments(videoUrl: String, query: String, cursor: String?): Result<CommentSearchPage> = none()
        override suspend fun translate(text: String, language: String): Result<String> = none()
        override suspend fun loadVoiceReplyAudio(voiceReplyUrl: String): Result<ByteArray> = none()
    }

    private companion object {
        const val VIDEO = "https://www.youtube.com/watch?v=test"
        val COMMENT = Comment(
            id = "1", text = "Better one: https://youtu.be/aaaaaaaaaaa", authorName = "Someone", authorAvatarUrl = "",
            likeCount = 0, textualLikeCount = "", publishedTime = "", isHeartedByUploader = false, isPinned = false,
            uploaderVerified = false, replyCount = 0,
        )
    }
}
