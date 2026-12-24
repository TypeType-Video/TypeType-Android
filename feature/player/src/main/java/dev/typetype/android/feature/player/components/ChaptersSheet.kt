package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.Radius
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.components.tallSheetFraction
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.stream.Chapter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersSheet(
    chapters: List<Chapter>,
    currentPositionMs: Long,
    onChapterClick: (Chapter) -> Unit,
    onDismiss: () -> Unit,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        // Opens on the chapter being watched, one row lower so the previous one shows there is more above.
        val current = chapters.indexOfLast { it.startMs <= currentPositionMs }.coerceAtLeast(0)
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = current),
            modifier = Modifier.fillMaxHeight(tallSheetFraction()),
            contentPadding = PaddingValues(horizontal = Space.sm, vertical = Space.sm),
        ) {
            item {
                Text(
                    text = stringResource(R.string.player_chapters),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = Space.md, vertical = Space.sm),
                )
            }
            itemsIndexed(
                items = chapters,
                key = { _, chapter -> chapter.startMs },
                contentType = { _, _ -> "chapter" },
            ) { index, chapter ->
                ChapterRow(
                    chapter = chapter,
                    serverBaseUrl = serverBaseUrl,
                    isCurrent = index == current,
                    onClick = { onChapterClick(chapter) },
                )
            }
        }
    }
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    serverBaseUrl: String?,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { selected = isCurrent }
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val previewUrl = chapter.previewUrl
        if (previewUrl != null) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(Radius.image))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, previewUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.size(Space.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = Formats.durationOfMillis(chapter.startMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = chapter.title,
                style = if (isCurrent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Same share of the screen as the comments: the video stays in sight above the list.
