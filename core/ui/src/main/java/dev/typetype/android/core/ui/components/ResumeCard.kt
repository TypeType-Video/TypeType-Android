package dev.typetype.android.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.player.LocalVideoOpenOrigin
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

/** The video left unfinished, waiting: one touch and it goes on. Its page opens from the image, as from any card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ResumeCard(
    title: String,
    channel: String,
    thumbnailUrl: String,
    remaining: String,
    progressFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val origin = LocalVideoOpenOrigin.current
    val place = rememberThumbnailPlace()
    val cornerPx = imageCornerPx(VideoCardFormat.Row)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.card))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                onClick = {
                    place.markOn(origin, thumbnailUrl, title, cornerPx)
                    onClick()
                },
                onLongClick = onLongClick,
                onClickLabel = stringResource(R.string.home_resume),
                onLongClickLabel = stringResource(R.string.video_more_actions).takeIf { onLongClick != null },
                role = Role.Button,
            )
            .padding(Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoCardThumbnail(
            imageUrl = thumbnailUrl,
            format = VideoCardFormat.Row,
            watched = false,
            progressFraction = progressFraction,
            place = place,
            modifier = Modifier.width(IMAGE_WIDTH),
        ) {}
        Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
            Text(
                text = remaining,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (channel.isNotBlank()) {
                Text(
                    text = channel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(end = Space.xs)
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

private val IMAGE_WIDTH = 128.dp

/** What is left of a video begun, in the words of the resume rows. */
@Composable
fun remainingLabel(durationSeconds: Long, progressFraction: Float): String {
    val left = (durationSeconds * (1f - progressFraction)).toLong()
    return when {
        durationSeconds <= 0L || progressFraction <= 0f -> stringResource(R.string.home_resume)
        left < SECONDS_PER_MINUTE -> stringResource(R.string.home_resume_almost_done)
        left < SECONDS_PER_HOUR -> stringResource(R.string.home_resume_minutes, (left / SECONDS_PER_MINUTE).toInt())
        else -> stringResource(
            R.string.home_resume_hours,
            (left / SECONDS_PER_HOUR).toInt(),
            (left % SECONDS_PER_HOUR / SECONDS_PER_MINUTE).toInt(),
        )
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
