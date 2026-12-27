package dev.typetype.android.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.domain.twitch.TwitchChannel

/** A found channel: who is live says so first, since that is what can be watched right now. */
@Composable
internal fun TwitchChannelCard(channel: TwitchChannel, onClick: () -> Unit) {
    val followers = channel.followers.takeIf { it > 0 }?.let {
        pluralStringResource(R.plurals.twitch_channel_followers, it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), Formats.count(it))
    }
    ChannelLine(
        avatarUrl = channel.avatarUrl.orEmpty(),
        name = channel.displayName,
        highlight = stringResource(R.string.live_channel_live_now).takeIf { channel.live != null },
        caption = followers,
        onClick = onClick,
    )
}

@Composable
internal fun TwitchCategoryCard(category: TwitchCategory, onClick: () -> Unit) {
    val serverBaseUrl = LocalServerBaseUrl.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        AsyncImage(
            model = category.boxArtUrl?.let { buildImageUrl(serverBaseUrl, it) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Text(
            text = category.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        category.viewers?.takeIf { it > 0 }?.let {
            Text(
                text = stringResource(R.string.video_watching_short, Formats.count(it)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
