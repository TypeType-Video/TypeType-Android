package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.text.HtmlCompat
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.components.tallSheetFraction
import dev.typetype.android.core.ui.links.LocalLinkOpener
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.domain.comments.CommentsRepository
import dev.typetype.android.domain.navigation.sameVideoTimestampMillis
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    pagingFlow: Flow<PagingData<Comment>>,
    videoUrl: String,
    commentsRepository: CommentsRepository,
    onDismiss: () -> Unit,
    onTimestampClick: (Long) -> Unit,
    onPreview: (String) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val items: LazyPagingItems<Comment> = pagingFlow.collectAsLazyPagingItems()
    val first = if (items.itemCount > 0) items.peek(0) else null
    LaunchedEffect(first?.id) {
        val text = first?.text.orEmpty().let { HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_COMPACT).toString() }
        if (first != null && text.isNotBlank()) onPreview("${first.authorName} · ${text.replace(WHITESPACE, " ").trim()}")
    }
    val links = LocalLinkOpener.current
    val replies = rememberCommentRepliesController(videoUrl, commentsRepository::loadReplies)
    val search = rememberCommentSearchController(videoUrl, commentsRepository::searchComments)
    val voiceReplyPlayback = rememberVoiceReplyPlayback(commentsRepository::loadVoiceReplyAudio)
    val translations = rememberCommentTranslations(videoUrl, commentsRepository::translate)
    val onUrlClick: (String) -> Unit = { url ->
        val timestamp = sameVideoTimestampMillis(url, videoUrl)
        if (timestamp != null) onTimestampClick(timestamp) else if (links.open(url)) onDismiss()
    }

    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        CompositionLocalProvider(
            LocalVoiceReplyPlayback provides voiceReplyPlayback,
            LocalCommentTranslations provides translations,
        ) {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(tallSheetFraction())) {
                CommentsHeader(search = search, searchable = items.itemCount > 0)
                if (search.state.query.isEmpty()) {
                    CommentsList(
                        items = items,
                        replies = replies,
                        onUrlClick = onUrlClick,
                        onTimestampClick = onTimestampClick,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CommentSearchResults(
                        search = search,
                        replies = replies,
                        onUrlClick = onUrlClick,
                        onTimestampClick = onTimestampClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private val WHITESPACE = Regex("\\s+")
