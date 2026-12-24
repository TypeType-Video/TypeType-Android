package dev.typetype.android.feature.subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.components.StayAtTop
import dev.typetype.android.core.ui.theme.Space

/** The followed channels as circles. A ring says there is a video of the last day waiting. */
@Composable
internal fun SubscriptionsChannelRail(
    channels: List<RailChannel>,
    listState: LazyListState,
    onOpenChannel: (String) -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A channel with something new joins the front once the feed arrives; a rail left at its start stays there.
    listState.StayAtTop(channels.firstOrNull()?.channel?.channelUrl)
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        item(key = "all", contentType = "all") { AllCircle(onShowAll) }
        items(channels, key = { it.channel.channelUrl }, contentType = { "channel" }) { entry ->
            RailCircle(entry, onOpenChannel, Modifier.animateItem())
        }
    }
}

@Composable
private fun RailCircle(entry: RailChannel, onOpenChannel: (String) -> Unit, modifier: Modifier) {
    val name = entry.channel.name.ifBlank { entry.channel.channelUrl }
    val open = stringResource(R.string.video_open_channel_accessibility, name)
    val fresh = stringResource(R.string.subscriptions_channel_fresh)
    val ring = if (entry.fresh) MaterialTheme.colorScheme.primary else Color.Transparent
    Column(
        modifier = modifier
            .width(CELL_WIDTH)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { onOpenChannel(entry.channel.channelUrl) }
            .padding(vertical = Space.xs)
            .semantics(mergeDescendants = true) {
                contentDescription = open
                if (entry.fresh) stateDescription = fresh
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Box(
            modifier = Modifier.size(RING_SIZE).border(RING_WIDTH, ring, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ChannelAvatar(avatarUrl = entry.channel.avatarUrl, name = name, size = AVATAR_SIZE)
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = if (entry.fresh) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Space.xs),
        )
    }
}

/** The way to the whole list, with a word: nobody scrolls a hundred circles to find a channel. */
@Composable
private fun AllCircle(onShowAll: () -> Unit) {
    val all = stringResource(R.string.subscriptions_channels_all)
    Column(
        modifier = Modifier
            .width(CELL_WIDTH)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onShowAll)
            .padding(vertical = Space.xs)
            .semantics(mergeDescendants = true) { contentDescription = all },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Box(modifier = Modifier.size(RING_SIZE), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(AVATAR_SIZE).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.People, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Text(
            text = stringResource(R.string.subscriptions_rail_all),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

private val CELL_WIDTH = 76.dp
private val RING_SIZE = 64.dp
private val AVATAR_SIZE = 54.dp
private val RING_WIDTH = 2.dp
