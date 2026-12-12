package dev.typetype.android.feature.player.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.domain.navigation.isYouTubeVideoUrl
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal sealed interface CommentTranslationState {
    data object Original : CommentTranslationState
    data object Loading : CommentTranslationState
    data class Translated(val text: String) : CommentTranslationState
    data object SameLanguage : CommentTranslationState
    data object Failed : CommentTranslationState
}

internal val LocalCommentTranslations = staticCompositionLocalOf<CommentTranslations?> { null }

@Stable
internal class CommentTranslations(
    private val scope: CoroutineScope,
    private val translate: suspend (String) -> Result<String>,
) {
    private val states = mutableStateMapOf<String, CommentTranslationState>()
    private val translations = mutableMapOf<String, CommentTranslationState>()

    fun stateOf(comment: Comment): CommentTranslationState = states[comment.id] ?: CommentTranslationState.Original

    fun toggle(comment: Comment) {
        when (stateOf(comment)) {
            CommentTranslationState.Loading, CommentTranslationState.SameLanguage -> Unit
            is CommentTranslationState.Translated -> states.remove(comment.id)
            CommentTranslationState.Original, CommentTranslationState.Failed -> show(comment)
        }
    }

    private fun show(comment: Comment) {
        translations[comment.id]?.let {
            states[comment.id] = it
            return
        }
        states[comment.id] = CommentTranslationState.Loading
        scope.launch {
            states[comment.id] = translate(comment.text).fold(
                onSuccess = { text ->
                    val state = if (text == comment.text) {
                        CommentTranslationState.SameLanguage
                    } else {
                        CommentTranslationState.Translated(text)
                    }
                    state.also { translations[comment.id] = it }
                },
                onFailure = { CommentTranslationState.Failed },
            )
        }
    }
}

/** Null when the video is not on YouTube, which only translates its own comments. */
@Composable
internal fun rememberCommentTranslations(
    videoUrl: String,
    translate: suspend (text: String, language: String) -> Result<String>,
): CommentTranslations? {
    val scope = rememberCoroutineScope()
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ENGLISH
    val language = Locale.Builder().setLocale(locale).clearExtensions().build().toLanguageTag()
    return remember(videoUrl, language, scope) {
        if (!isYouTubeVideoUrl(videoUrl)) return@remember null
        CommentTranslations(scope) { text -> translate(text, language) }
    }
}
