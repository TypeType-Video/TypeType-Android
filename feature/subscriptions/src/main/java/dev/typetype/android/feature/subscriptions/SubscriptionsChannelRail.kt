package dev.typetype.android.feature.subscriptions

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

/** The followed channels as circles. A ring says there is a video of the last day waiting. */
@Composable
internal fun SubscriptionsChannelRail(
    channels: List<RailChannel>,
    listState: LazyListState,
    onOpenChannel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A channel with something new joins the front once the feed arrives; until the rail is dragged, it stays at its start.
    var dragged by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged = true }
    }
    val first = channels.firstOrNull()?.channel?.channelUrl
    LaunchedEffect(first) { if (!dragged) listState.scrollToItem(0) }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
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

private val CELL_WIDTH = 76.dp
private val RING_SIZE = 64.dp
private val AVATAR_SIZE = 54.dp
private val RING_WIDTH = 2.dp
