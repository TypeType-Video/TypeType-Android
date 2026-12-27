package dev.typetype.android.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.components.PlaylistCover
import dev.typetype.android.core.ui.components.PlaylistRow
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.ui.util.knownCountOrNull
import dev.typetype.android.domain.search.SearchChannel
import dev.typetype.android.domain.search.SearchPlaylist

private val CHANNEL_AVATAR = 56.dp
private val CHANNEL_ROW_MIN_HEIGHT = 72.dp

@Composable
fun SearchChannelCard(channel: SearchChannel, onClick: () -> Unit) {
    ChannelLine(
        avatarUrl = channel.thumbnailUrl,
        name = channel.name,
        caption = channelCaption(channel),
        onClick = onClick,
        isVerified = channel.isVerified,
    )
}

/** A found channel, wherever it comes from; [highlight] leads the caption in red. */
@Composable
internal fun ChannelLine(
    avatarUrl: String,
    name: String,
    caption: String?,
    onClick: () -> Unit,
    isVerified: Boolean = false,
    highlight: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = CHANNEL_ROW_MIN_HEIGHT)
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        ChannelAvatar(avatarUrl = avatarUrl, name = name, size = CHANNEL_AVATAR)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isVerified) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = stringResource(R.string.search_channel_verified),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            val red = MaterialTheme.colorScheme.error
            val line = buildAnnotatedString {
                highlight?.let { withStyle(SpanStyle(color = red)) { append(it) } }
                if (highlight != null && caption != null) append(" · ")
                caption?.let(::append)
            }
            if (line.isNotEmpty()) {
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun channelCaption(channel: SearchChannel): String? {
    val subscribers = channel.subscriberCount.knownCountOrNull()
    val videos = channel.streamCount.knownCountOrNull()
    return when {
        subscribers != null && videos != null ->
            stringResource(R.string.search_channel_metadata, Formats.count(subscribers), Formats.count(videos))
        subscribers != null -> stringResource(R.string.search_channel_metadata_subscribers_only, Formats.count(subscribers))
        videos != null -> stringResource(R.string.search_channel_videos_count, Formats.count(videos))
        else -> channel.description.takeIf(String::isNotBlank)
    }
}

/** A found playlist as a line of a list. */
@Composable
fun SearchPlaylistCard(
    playlist: SearchPlaylist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaylistRow(
        title = playlist.title,
        coverUrl = playlist.thumbnailUrl,
        caption = playlistCaption(playlist),
        onClick = onClick,
        modifier = modifier,
    )
}

/** A found playlist as a small card of the shelf that sits above the videos. */
@Composable
internal fun SearchPlaylistCover(
    playlist: SearchPlaylist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaylistCover(
        title = playlist.title,
        coverUrl = playlist.thumbnailUrl,
        caption = playlistCaption(playlist),
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun playlistCaption(playlist: SearchPlaylist): String {
    val count = playlist.streamCount.knownCountOrNull()?.let {
        stringResource(R.string.search_playlist_video_count, Formats.count(it))
    }
    return listOfNotNull(playlist.uploaderName.takeIf(String::isNotBlank), count)
        .joinToString(" · ")
        .ifEmpty { stringResource(R.string.search_playlist_type) }
}
