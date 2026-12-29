package dev.typetype.android.feature.player.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.typetype.android.R
import dev.typetype.android.core.ui.links.LocalLinkOpener
import dev.typetype.android.core.ui.components.VideoStatusBadge
import dev.typetype.android.core.ui.richtext.LinkedText
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.ui.util.knownCountOrNull
import dev.typetype.android.domain.feed.VideoBadgeStatus
import dev.typetype.android.domain.navigation.sameVideoTimestampMillis

@Composable
fun DescriptionSection(
    title: String,
    viewCount: Long,
    releaseDateMillis: Long,
    description: String,
    videoUrl: String,
    onTimestampClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    liveBadge: VideoBadgeStatus? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val links = LocalLinkOpener.current
    val views = viewCount.knownCountOrNull()?.let { stringResource(R.string.player_views_count, Formats.count(it)) }
        ?: stringResource(R.string.video_views_hidden_by_provider)
    val date = releaseDateMillis.takeIf { it > 0L }?.let { if (expanded) Formats.day(it) else Formats.ago(it) }

    Column(modifier = modifier.fillMaxWidth().animateContentSize(Motion.natural())) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(
                        if (expanded) R.string.player_description_hide else R.string.player_description_show,
                    ),
                ) { expanded = !expanded },
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.contentTitle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.xs))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                liveBadge?.let { VideoStatusBadge(status = it) }
                Text(
                    text = listOfNotNull(views, date).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded && description.isNotBlank()) {
            LinkedText(
                text = description.collapseEmptyLines(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp,
                ),
                linkColor = MaterialTheme.colorScheme.primary,
                onUrlClick = { url ->
                    val timestamp = sameVideoTimestampMillis(url, videoUrl)
                    if (timestamp != null) onTimestampClick(timestamp) else links.open(url)
                },
                onTimestampClick = onTimestampClick,
                modifier = Modifier.padding(top = Space.md),
            )
        }
    }
}

private fun String.collapseEmptyLines(): String =
    Regex("\\n{3,}").replace(this, "\n\n")
