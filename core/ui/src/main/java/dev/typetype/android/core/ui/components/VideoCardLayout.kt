package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.Space

enum class VideoCardFormat {
    /** Full width, the image first. The main card of a feed. */
    Large,

    /** Image on the left, text on the right. Lists you read: up next, history, results. */
    Row,

    /** Narrow, for a rail that scrolls sideways. The caller gives the width. */
    Small,
}

/** The one arrangement of image, title and details every video list shares. */
@Composable
internal fun VideoCardLayout(
    format: VideoCardFormat,
    title: String,
    details: List<String>,
    modifier: Modifier = Modifier,
    avatar: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    rank: Int? = null,
    thumbnail: @Composable (Modifier) -> Unit,
) {
    when (format) {
        VideoCardFormat.Large -> Column(modifier.fillMaxWidth()) {
            thumbnail(Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space.md))
            Row(verticalAlignment = Alignment.Top) {
                if (avatar != null) {
                    avatar()
                    Spacer(Modifier.width(Space.md))
                }
                Column(Modifier.weight(1f)) {
                    CardTitle(title, large = true)
                    CardDetails(listOf(details.joinToString(SEPARATOR)), large = true)
                }
                trailing?.invoke()
            }
        }
        VideoCardFormat.Row -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = if (rank != null) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (rank != null) Rank(rank)
            thumbnail(Modifier.width(if (rank != null) RANKED_IMAGE_WIDTH else ROW_IMAGE_WIDTH))
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                CardTitle(title, large = false)
                CardDetails(listOfNotNull(details.firstOrNull(), details.drop(1).joinToString(SEPARATOR)), large = false)
            }
            trailing?.invoke()
        }
        VideoCardFormat.Small -> Column(modifier) {
            thumbnail(Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space.sm))
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    CardTitle(title, large = false)
                    CardDetails(details.take(1), large = false)
                }
                trailing?.invoke()
            }
        }
    }
}

/** The place in a ranking: the first three stand out, the others step back. */
@Composable
private fun Rank(rank: Int) {
    Text(
        text = rank.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = if (rank <= PODIUM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(RANK_WIDTH).padding(end = Space.sm),
    )
}

@Composable
private fun CardTitle(title: String, large: Boolean) {
    Text(
        text = title,
        style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CardDetails(lines: List<String>, large: Boolean) {
    lines.filter(String::isNotBlank).forEach { line ->
        Text(
            text = line,
            style = if (large) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // A large card carries everything on one joined line: a long channel name wraps rather than cut the rest off.
            maxLines = if (large) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

internal val ROW_IMAGE_WIDTH = 160.dp
private val RANKED_IMAGE_WIDTH = 132.dp
private val RANK_WIDTH = 48.dp
private const val PODIUM = 3
private const val SEPARATOR = " · "
