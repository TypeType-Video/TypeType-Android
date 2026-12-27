package dev.typetype.android.feature.live

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.components.StayAtTop
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.components.VideoMenuItemState
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.components.remainingLabel
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.library.asVideo
import dev.typetype.android.domain.library.progressFraction
import dev.typetype.android.domain.twitch.TwitchChannel

@Composable
internal fun LiveCard(
    video: Video,
    format: VideoCardFormat,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    details: List<String>? = null,
) {
    VideoCard(
        video = video,
        format = format,
        onClick = { onPlayVideo(video.url) },
        onChannelClick = { onOpenChannel(video.uploaderUrl) },
        details = details,
    )
}

/** A followed live says what is streamed, which the lives of Twitch do not tell. */
@Composable
internal fun followedLiveDetails(channel: TwitchChannel): List<String>? = channel.liveInfo?.category?.let { category ->
    val watching = stringResource(R.string.video_watching_short, Formats.count(channel.liveInfo?.viewers ?: 0))
    listOf(channel.displayName, "$watching · $category")
}

@Composable
internal fun LiveRowTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(top = Space.sm).semantics { heading() },
    )
}

/** The past broadcasts begun and left, with what remains of each. */
@Composable
internal fun LiveUnfinished(items: List<HistoryItem>, onPlayVideo: (String) -> Unit, onOpenChannel: (String) -> Unit) {
    LiveShelf(stringResource(R.string.live_unfinished), items, key = { it.id }) { item ->
        VideoCard(
            video = item.asVideo(),
            format = VideoCardFormat.Small,
            onClick = { onPlayVideo(item.url) },
            onChannelClick = item.channelUrl.takeIf { it.isNotBlank() }?.let { url -> { onOpenChannel(url) } },
            menuItemState = VideoMenuItemState(progressFraction = item.progressFraction),
            // A small card has one line under its title.
            details = listOf(
                listOf(item.channelName, remainingLabel(item.durationSeconds, item.progressFraction))
                    .filter { it.isNotBlank() }.joinToString(" · "),
            ),
            modifier = Modifier.width(RAIL_CARD_WIDTH),
        )
    }
}

/** The past broadcasts of the followed channels, the way to a channel that is offline: one shelf, small cards. */
@Composable
internal fun LiveReplays(videos: List<Video>, onPlayVideo: (String) -> Unit, onOpenChannel: (String) -> Unit) {
    LiveShelf(stringResource(R.string.live_followed_replays), videos, key = { it.url }) { video ->
        VideoCard(
            video = video,
            format = VideoCardFormat.Small,
            onClick = { onPlayVideo(video.url) },
            onChannelClick = { onOpenChannel(video.uploaderUrl) },
            modifier = Modifier.width(RAIL_CARD_WIDTH),
        )
    }
}

@Composable
private fun <T> LiveShelf(title: String, items: List<T>, key: (T) -> Any, card: @Composable (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
        LiveRowTitle(title)
        LazyRow(
            modifier = Modifier.bleed(Space.edge),
            horizontalArrangement = Arrangement.spacedBy(Space.md),
            contentPadding = PaddingValues(horizontal = Space.edge),
        ) {
            items(items, key = key, contentType = { "rail-video" }) { card(it) }
        }
    }
}

/** The followed channels as round pictures, those that are live first and ringed. */
@Composable
internal fun LiveChannelRail(channels: List<TwitchChannel>, onOpenChannel: (String) -> Unit, modifier: Modifier = Modifier) {
    val ordered = remember(channels) { channels.sortedByDescending { it.live != null } }
    val listState = rememberLazyListState()
    listState.StayAtTop(ordered.firstOrNull()?.login)
    LazyRow(
        modifier = modifier,
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        contentPadding = PaddingValues(horizontal = Space.edge),
    ) {
        items(ordered, key = { it.login }, contentType = { "rail-channel" }) { channel ->
            val live = channel.live != null
            val viewers = channel.live?.let { Formats.count(it.viewCount) }
            val description = if (live) {
                stringResource(R.string.live_channel_live_description, channel.displayName) +
                    ", " + stringResource(R.string.video_watching_short, viewers.orEmpty())
            } else {
                channel.displayName
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(CHANNEL_WIDTH)
                    .clickable(role = Role.Button) { onOpenChannel(channel.url) }
                    .semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                ProfileAvatar(
                    imageUrl = channel.avatarUrl,
                    fallbackLetter = channel.displayName.take(1),
                    contentDescription = null,
                    modifier = Modifier
                        .size(AVATAR_SIZE)
                        .then(if (live) Modifier.border(2.dp, LIVE_RED, CircleShape).padding(3.dp) else Modifier),
                )
                Text(
                    text = channel.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (live) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = Space.xs),
                )
                viewers?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private val RAIL_CARD_WIDTH = 200.dp
private val CHANNEL_WIDTH = 72.dp
private val AVATAR_SIZE = 64.dp
private val LIVE_RED = Color(0xFFE91916)
