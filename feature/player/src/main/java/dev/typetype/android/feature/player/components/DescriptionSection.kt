package dev.typetype.android.feature.player.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import dev.typetype.android.core.ui.components.ExternalLinkDialog
import dev.typetype.android.core.ui.components.VideoStatusBadge
import dev.typetype.android.core.ui.richtext.LinkedText
import dev.typetype.android.core.ui.util.knownCountOrNull
import dev.typetype.android.domain.feed.VideoBadgeStatus
import dev.typetype.android.domain.navigation.sameVideoTimestampMillis
import java.text.DateFormat
import java.util.Date

@Composable
fun DescriptionSection(
    title: String,
    viewCount: Long,
    likeCount: Long,
    releaseDateMillis: Long,
    description: String,
    videoUrl: String,
    onTimestampClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    liveBadge: VideoBadgeStatus? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val releaseDate = releaseDateMillis.takeIf { it > 0L }?.let { millis ->
        DateFormat.getDateInstance(
            DateFormat.MEDIUM,
            LocalLocale.current.platformLocale,
        ).format(Date(millis))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                liveBadge?.let { VideoStatusBadge(status = it) }
                val knownViews = viewCount.knownCountOrNull()
                val formattedViews = knownViews?.let(::formatCompact)
                    ?: stringResource(dev.typetype.android.R.string.video_views_hidden_by_provider)
                VideoStat(
                    value = formattedViews,
                    icon = Icons.Outlined.Visibility,
                    contentDescription = knownViews?.let {
                        stringResource(
                            dev.typetype.android.R.string.player_views_count,
                            formatCompact(it),
                        )
                    } ?: formattedViews,
                )
                if (likeCount > 0) {
                    VideoStat(
                        value = formatCompact(likeCount),
                        icon = Icons.Outlined.ThumbUp,
                        contentDescription = stringResource(
                            dev.typetype.android.R.string.player_likes_count,
                            formatCompact(likeCount),
                        ),
                    )
                }
                releaseDate?.let {
                    VideoStat(
                        value = it,
                        icon = Icons.Outlined.Event,
                        contentDescription = stringResource(
                            dev.typetype.android.R.string.player_release_date,
                            it,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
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
                    if (timestamp != null) {
                        onTimestampClick(timestamp)
                    } else {
                        pendingUrl = url
                    }
                },
                onTimestampClick = onTimestampClick,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }

    pendingUrl?.let { url ->
        ExternalLinkDialog(
            url = url,
            onConfirm = {
                val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                context.startActivity(intent)
                pendingUrl = null
            },
            onDismiss = { pendingUrl = null },
        )
    }
}

private fun String.collapseEmptyLines(): String =
    Regex("\\n{3,}").replace(this, "\n\n")

@Composable
private fun VideoStat(
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(18.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatCompact(value: Long): String = when {
    value >= 1_000_000_000 -> "%.1fB".format(value / 1_000_000_000.0)
    value >= 1_000_000 -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000 -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}
