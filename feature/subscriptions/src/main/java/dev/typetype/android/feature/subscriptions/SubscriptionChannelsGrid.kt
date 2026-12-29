package dev.typetype.android.feature.subscriptions

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ChannelAvatar
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.subscriptions.SubscriptionSummary

@Composable
internal fun SubscriptionChannelsGrid(
    channels: List<SubscriptionSummary>,
    isLoading: Boolean,
    onOpenChannel: (String) -> Unit,
    onEditGroups: ((SubscriptionSummary) -> Unit)? = null,
) {
    when {
        isLoading && channels.isEmpty() -> SubscriptionsLoadingGrid()
        channels.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(title = stringResource(R.string.subscriptions_channels_empty))
        }
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Space.md, vertical = Space.sm),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            items(channels, key = SubscriptionSummary::channelUrl) { channel ->
                SubscriptionChannelCard(channel, onOpenChannel, onEditGroups)
            }
        }
    }
}

@Composable
private fun SubscriptionChannelCard(
    channel: SubscriptionSummary,
    onOpenChannel: (String) -> Unit,
    onEditGroups: ((SubscriptionSummary) -> Unit)?,
) {
    val name = channel.name.ifBlank { channel.channelUrl }
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                onClickLabel = stringResource(R.string.video_menu_open_channel),
                onClick = { onOpenChannel(channel.channelUrl) },
                onLongClick = onEditGroups?.let { { it(channel) } },
                onLongClickLabel = stringResource(R.string.subscription_groups_edit_channel),
            )
            .padding(vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        ChannelAvatar(avatarUrl = channel.avatarUrl, name = name, size = AVATAR_SIZE)
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Space.xs),
        )
    }
}

private val AVATAR_SIZE = 72.dp
