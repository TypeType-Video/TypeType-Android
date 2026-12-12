package dev.typetype.android.feature.player.components

import dev.typetype.android.domain.comments.Comment
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class CommentTranslationsTest {
    private val asked = mutableListOf<String>()
    private var answer: Result<String> = Result.success("Bonjour")
    private val translations = CommentTranslations(CoroutineScope(Dispatchers.Unconfined)) { text ->
        asked += text
        answer
    }

    @Test
    fun `the original comes back and the translation is not asked twice`() {
        val comment = comment("Hello")

        translations.toggle(comment)
        assertEquals(CommentTranslationState.Translated("Bonjour"), translations.stateOf(comment))
        translations.toggle(comment)
        assertEquals(CommentTranslationState.Original, translations.stateOf(comment))
        translations.toggle(comment)

        assertEquals(CommentTranslationState.Translated("Bonjour"), translations.stateOf(comment))
        assertEquals(listOf("Hello"), asked)
    }

    @Test
    fun `a comment already in the language says so`() {
        val comment = comment("Bonjour")

        translations.toggle(comment)

        assertEquals(CommentTranslationState.SameLanguage, translations.stateOf(comment))
    }

    @Test
    fun `a failure can be tried again`() {
        val comment = comment("Hello")
        answer = Result.failure(IOException("offline"))
        translations.toggle(comment)
        assertEquals(CommentTranslationState.Failed, translations.stateOf(comment))

        answer = Result.success("Bonjour")
        translations.toggle(comment)

        assertEquals(CommentTranslationState.Translated("Bonjour"), translations.stateOf(comment))
    }

    private fun comment(text: String) = Comment(
        id = "c",
        text = text,
        authorName = "Author",
        authorAvatarUrl = "",
        likeCount = 0,
        textualLikeCount = "",
        publishedTime = "now",
        isHeartedByUploader = false,
        isPinned = false,
        uploaderVerified = false,
        replyCount = 0,
    )
}
