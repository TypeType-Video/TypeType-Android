package dev.typetype.android.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.domain.recommendations.VideoRefusalReason

@Composable
internal fun HomeWelcomeCard(onEnable: () -> Unit, onLater: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Text(stringResource(R.string.home_algo_welcome_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.home_algo_welcome_text), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Button(onClick = onEnable) { Text(stringResource(R.string.home_algo_welcome_enable)) }
                TextButton(onClick = onLater) { Text(stringResource(R.string.home_algo_welcome_later)) }
            }
        }
    }
}

@Composable
internal fun HomePreparingBanner() {
    Text(
        text = stringResource(R.string.home_algo_preparing),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(horizontal = Space.xs)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** What a shelf holds, and above it, in the accent, why it is there. */
@Composable
internal fun HomeShelfHeader(title: String, modifier: Modifier = Modifier, reason: String? = null) {
    Column(modifier = modifier.padding(top = Space.sm).semantics(mergeDescendants = true) { heading() }) {
        if (reason != null) {
            Text(reason, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        // A shelf the server names carries channel names: it keeps the reading letter. The app's own word is wide.
        Text(
            text = title,
            style = if (reason != null) MaterialTheme.typography.contentTitle else MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun NotForMeButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Outlined.ThumbDown,
            contentDescription = stringResource(R.string.home_algo_not_for_me),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Keeps the place of the refused video, so the shelf does not jump, and the way back. */
@Composable
internal fun RefusedVideo(large: Boolean, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(if (large) Radius.card else Radius.image))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_algo_removed),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.sm),
            )
        }
        TextButton(onClick = onUndo) { Text(stringResource(R.string.home_algo_undo)) }
    }
}

/** Asked once the video is already gone: the reason is a gift, never a toll. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun RefusalReasonSheet(
    chosen: VideoRefusalReason?,
    onExplain: (VideoRefusalReason) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = Space.edge, end = Space.edge, bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(stringResource(R.string.home_algo_removed), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.home_algo_why),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                VideoRefusalReason.entries.forEach { reason ->
                    FilterChip(
                        selected = chosen == reason,
                        onClick = {
                            onExplain(reason)
                            onDismiss()
                        },
                        label = { Text(stringResource(reason.label())) },
                    )
                }
            }
        }
    }
}

private fun VideoRefusalReason.label(): Int = when (this) {
    VideoRefusalReason.Seen -> R.string.home_algo_reason_seen
    VideoRefusalReason.Channel -> R.string.home_algo_reason_channel
    VideoRefusalReason.Topic -> R.string.home_algo_reason_topic
    VideoRefusalReason.Other -> R.string.home_algo_reason_other
}

internal fun reasonLabel(reason: String): Int = when (reason) {
    "watched", "same_channel" -> R.string.algo_part_recent
    "continue" -> R.string.algo_part_continue
    "watch_again" -> R.string.algo_part_watch_again
    "subscriptions", "new_from_subscriptions" -> R.string.algo_part_subscriptions
    "topic" -> R.string.algo_part_topics
    "discovery" -> R.string.algo_part_discovery
    "trending" -> R.string.algo_part_trending
    else -> R.string.algo_part_recommended
}
