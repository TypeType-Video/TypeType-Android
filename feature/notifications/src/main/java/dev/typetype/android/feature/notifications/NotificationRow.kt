package dev.typetype.android.feature.notifications

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.notifications.NotificationItem
import java.util.Date

@Composable
internal fun NotificationRow(
    item: NotificationItem,
    onOpenVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val branding = rememberVideoBranding(
        sourceUrl = item.video.url,
        title = item.video.title,
        thumbnailUrl = item.video.thumbnailUrl,
        durationSeconds = item.video.durationSeconds,
    )
    Row(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onOpenVideo)
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (item.isTwitchLive) {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, item.channelAvatarUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, TwitchPurple, CircleShape),
                )
            } else {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, branding.thumbnailUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.width(Space.md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            // A list of new videos does not need to say "new video" on every line: only what differs is said.
            notificationLabel(item)?.let { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (item.isTwitchLive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (item.isTwitchLive) item.title else branding.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, item.channelAvatarUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Spacer(Modifier.width(Space.sm))
                Text(
                    text = item.liveCategory ?: item.channelName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = publishedTime(item),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun notificationLabel(item: NotificationItem): String? =
    when {
        item.type == "subscription_new_video" -> null
        item.isTwitchLive -> stringResource(R.string.notifications_twitch_live, item.channelName)
        else -> item.title
    }

@Composable
private fun publishedTime(item: NotificationItem): String {
    val timestamp = item.publishedAtMillis.takeIf { it > 0L }
        ?: item.video.publishedAtMillis?.takeIf { it > 0L }
        ?: item.createdAtMillis
    val now = System.currentTimeMillis()
    if (timestamp > now + DateUtils.MINUTE_IN_MILLIS) {
        val formattedDate = DateFormat.getMediumDateFormat(LocalContext.current).format(Date(timestamp))
        return stringResource(R.string.notifications_scheduled_for, formattedDate)
    }
    return DateUtils.getRelativeTimeSpanString(
        timestamp,
        now,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
}

private val TwitchPurple = Color(0xFF9146FF)
