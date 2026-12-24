package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.domain.comments.CommentsClosedException
import androidx.compose.ui.text.style.TextAlign
import androidx.annotation.StringRes
import dev.typetype.android.core.ui.error.rememberUserErrorMapper
import dev.typetype.android.core.ui.richtext.RichMarkupText
import dev.typetype.android.core.ui.richtext.richMarkupPlainText
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.comments.Comment

@Composable
internal fun CommentBody(
    comment: Comment,
    avatarSize: Dp,
    onUrlClick: (String) -> Unit,
    onTimestampClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val translation = LocalCommentTranslations.current?.stateOf(comment)
    val text = (translation as? CommentTranslationState.Translated)?.text ?: comment.text
    Row(modifier = modifier.fillMaxWidth()) {
        AsyncImage(
            model = buildImageUrl(serverBaseUrl, comment.authorAvatarUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(Space.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (comment.uploaderVerified) {
                    Spacer(Modifier.width(Space.xs))
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Spacer(Modifier.width(Space.sm))
                Text(
                    text = formatCommentPublishedTime(comment),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Space.xs))
            if (comment.text.isNotBlank()) {
                ExpandableCommentText(
                    text = text,
                    onUrlClick = onUrlClick,
                    onTimestampClick = onTimestampClick,
                )
            }
            CommentMedia(
                comment = comment,
                modifier = Modifier.padding(top = if (comment.text.isNotBlank()) Space.sm else 2.dp),
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                if (comment.likeCount >= 0) {
                    val likeLabel = comment.textualLikeCount.ifBlank { comment.likeCount.toString() }
                    Icon(
                        imageVector = Icons.Outlined.ThumbUp,
                        contentDescription = stringResource(R.string.comments_like_count, likeLabel),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    if (comment.likeCount > 0 || comment.textualLikeCount.isNotBlank()) {
                        Text(
                            text = likeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                CommentTranslateButton(comment)
            }
        }
    }
}

@Composable
private fun ExpandableCommentText(
    text: String,
    onUrlClick: (String) -> Unit,
    onTimestampClick: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val renderedText = remember(text) { richMarkupPlainText(text) }
    val needsTruncation = renderedText.length > COMMENT_COLLAPSE_CHARACTER_LIMIT ||
        renderedText.count { it == '\n' } >= COMMENT_COLLAPSE_LINE_LIMIT

    Column {
        RichMarkupText(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            linkColor = MaterialTheme.colorScheme.primary,
            onUrlClick = onUrlClick,
            onTimestampClick = onTimestampClick,
            maxLines = if (expanded) Int.MAX_VALUE else COMMENT_COLLAPSE_LINE_LIMIT,
            overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
        if (needsTruncation) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(horizontal = Space.xs),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    stringResource(
                        if (expanded) R.string.comments_show_less else R.string.comments_read_more,
                    )
                )
            }
        }
    }
}

@Composable
internal fun FooterState(items: LazyPagingItems<Comment>) {
    val state = items.loadState
    when {
        state.append.endOfPaginationReached && items.itemCount == 0 -> EmptyComments(R.string.comments_empty)
        (state.refresh as? LoadState.Error)?.error is CommentsClosedException ->
            EmptyComments(R.string.comments_closed)
        state.refresh is LoadState.Loading -> CommentSkeletons(count = 4)
        state.append is LoadState.Loading -> CommentSkeletons(count = 2)
        state.refresh is LoadState.Error || state.append is LoadState.Error -> Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = Space.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val failure = (state.refresh as? LoadState.Error ?: state.append as? LoadState.Error)?.error
            Text(
                text = rememberUserErrorMapper().message(failure, R.string.comments_load_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = items::retry) {
                Text(stringResource(R.string.state_retry))
            }
        }
    }
}

@Composable
private fun EmptyComments(@StringRes sentence: Int) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(Space.xl),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(sentence),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CommentSkeletons(count: Int) {
    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(count) {
            CommentSkeleton()
            Spacer(Modifier.height(Space.lg))
        }
    }
}

private const val COMMENT_COLLAPSE_CHARACTER_LIMIT = 320
private const val COMMENT_COLLAPSE_LINE_LIMIT = 6
