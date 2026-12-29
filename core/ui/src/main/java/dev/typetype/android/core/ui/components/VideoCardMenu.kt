package dev.typetype.android.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.AddToQueue
import androidx.compose.material.icons.outlined.QueuePlayNext
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.actions.HiddenPlace

sealed interface VideoMenuAction {
    data object PlayOnTv : VideoMenuAction
    data object PlayNextOnTv : VideoMenuAction
    data object AddToTvQueue : VideoMenuAction
    data object PlayNext : VideoMenuAction
    data object AddToQueue : VideoMenuAction
    data object ToggleLike : VideoMenuAction
    data object ToggleDislike : VideoMenuAction
    data object ToggleWatchLater : VideoMenuAction
    data object AddToPlaylist : VideoMenuAction
    data object ToggleWatched : VideoMenuAction
    data object Download : VideoMenuAction
    data object Share : VideoMenuAction
    data object OpenChannel : VideoMenuAction
    data class HideFrom(val place: HiddenPlace) : VideoMenuAction
    data object BlockVideo : VideoMenuAction
    data object BlockChannel : VideoMenuAction
}

@Immutable
data class VideoMenuItemState(
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val isInWatchLater: Boolean = false,
    val isWatched: Boolean = false,
    val progressFraction: Float = 0f,
    val listedIn: HiddenPlace? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCardMenu(
    onAction: (VideoMenuAction) -> Unit,
    onDismiss: () -> Unit,
    state: VideoMenuItemState = VideoMenuItemState(),
    showOpenChannel: Boolean = true,
    onOpenInPlayer: (() -> Unit)? = null,
    onPlaybackOptions: (() -> Unit)? = null,
    title: String? = null,
    channel: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var more by rememberSaveable { mutableStateOf(false) }
    val pick: (VideoMenuAction) -> Unit = { action ->
        onAction(action)
        onDismiss()
    }
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.xl)) {
            if (!title.isNullOrBlank()) VideoMenuSubject(title, channel)
            onOpenInPlayer?.let { open ->
                VideoMenuItem(Icons.Filled.Fullscreen, stringResource(R.string.video_menu_open_in_player)) {
                    open()
                    onDismiss()
                }
            }
            onPlaybackOptions?.let { open ->
                VideoMenuItem(Icons.Outlined.Tune, stringResource(R.string.player_playback_options)) {
                    open()
                    onDismiss()
                }
            }
            // Offered only once a TV has answered for this account: most people have none.
            if (LocalPlayOnTv.current != null) {
                VideoMenuItem(Icons.Outlined.Tv, stringResource(R.string.remote_play_on_tv)) { pick(VideoMenuAction.PlayOnTv) }
                VideoMenuItem(Icons.Outlined.QueuePlayNext, stringResource(R.string.remote_play_next_on_tv)) {
                    pick(VideoMenuAction.PlayNextOnTv)
                }
                VideoMenuItem(Icons.Outlined.AddToQueue, stringResource(R.string.remote_add_to_tv_queue)) {
                    pick(VideoMenuAction.AddToTvQueue)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = Space.xs))
            }
            VideoMenuItem(Icons.Filled.SkipNext, stringResource(R.string.video_menu_play_next)) { pick(VideoMenuAction.PlayNext) }
            VideoMenuItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.video_menu_add_to_queue)) {
                pick(VideoMenuAction.AddToQueue)
            }
            VideoMenuItem(
                icon = Icons.Filled.WatchLater,
                label = stringResource(
                    if (state.isInWatchLater) R.string.video_menu_remove_from_watch_later
                    else R.string.video_menu_add_to_watch_later,
                ),
            ) { pick(VideoMenuAction.ToggleWatchLater) }
            VideoMenuItem(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.video_menu_add_to_playlist)) {
                pick(VideoMenuAction.AddToPlaylist)
            }
            VideoMenuItem(Icons.Filled.Download, stringResource(R.string.video_menu_download)) { pick(VideoMenuAction.Download) }
            VideoMenuItem(Icons.Filled.Share, stringResource(R.string.video_menu_share)) { pick(VideoMenuAction.Share) }
            VideoMenuMore(expanded = more, onToggle = { more = !more })
            AnimatedVisibility(visible = more) {
                Column {
                    VideoMenuItem(
                        icon = if (state.isWatched) Icons.Filled.CheckCircle else Icons.Filled.CheckCircleOutline,
                        label = stringResource(
                            if (state.isWatched) R.string.video_menu_unmark_as_watched
                            else R.string.video_menu_mark_as_watched,
                        ),
                    ) { pick(VideoMenuAction.ToggleWatched) }
                    if (showOpenChannel) {
                        VideoMenuItem(Icons.Filled.Person, stringResource(R.string.video_menu_open_channel)) {
                            pick(VideoMenuAction.OpenChannel)
                        }
                    }
                    state.listedIn?.let { place ->
                        VideoMenuItem(
                            icon = Icons.Filled.VisibilityOff,
                            label = stringResource(
                                when (place) {
                                    HiddenPlace.Continue -> R.string.video_menu_hide_from_continue
                                    HiddenPlace.Subscriptions -> R.string.video_menu_hide_from_subscriptions
                                },
                            ),
                        ) { pick(VideoMenuAction.HideFrom(place)) }
                    }
                    VideoMenuItem(Icons.Filled.Block, stringResource(R.string.video_menu_block_video)) {
                        pick(VideoMenuAction.BlockVideo)
                    }
                    if (showOpenChannel) {
                        VideoMenuItem(Icons.Filled.PersonOff, stringResource(R.string.video_menu_block_channel)) {
                            pick(VideoMenuAction.BlockChannel)
                        }
                    }
                }
            }
        }
    }
}

/** Says which video the lines below act on: the sheet hides the card it came from. */
@Composable
private fun VideoMenuSubject(title: String, channel: String?) {
    Column(modifier = Modifier.padding(start = Space.edge, end = Space.edge, bottom = Space.md).semantics { heading() }) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!channel.isNullOrBlank()) {
            Text(
                text = channel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The rarer lines wait behind this one and open in place, under the finger. */
@Composable
private fun VideoMenuMore(expanded: Boolean, onToggle: () -> Unit) {
    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "more")
    val stateText = stringResource(if (expanded) R.string.algo_expanded else R.string.algo_collapsed)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = stateText }
            .padding(horizontal = Space.edge, vertical = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp).rotate(turn),
        )
        Spacer(Modifier.width(Space.lg))
        Text(
            text = stringResource(R.string.video_menu_more),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VideoMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Space.edge, vertical = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(Space.lg))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
