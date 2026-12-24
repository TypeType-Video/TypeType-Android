package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.richtext.richMarkupPlainText
import dev.typetype.android.domain.comments.Comment

@Composable
internal fun CommentTranslateButton(comment: Comment) {
    val translations = LocalCommentTranslations.current ?: return
    val hasWords = remember(comment.text) { richMarkupPlainText(comment.text).any(Char::isLetter) }
    if (!hasWords) return
    val state = translations.stateOf(comment)
    val enabled = state != CommentTranslationState.Loading && state != CommentTranslationState.SameLanguage
    Text(
        text = stringResource(
            when (state) {
                CommentTranslationState.Original -> R.string.comments_translate
                CommentTranslationState.Loading -> R.string.comments_translating
                is CommentTranslationState.Translated -> R.string.comments_see_original
                CommentTranslationState.SameLanguage -> R.string.comments_translate_same
                CommentTranslationState.Failed -> R.string.comments_translate_failed
            },
        ),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, role = Role.Button) { translations.toggle(comment) }
            .padding(horizontal = Space.sm, vertical = Space.sm)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
