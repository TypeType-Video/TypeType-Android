package dev.typetype.android.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WatchLater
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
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
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            onOpenInPlayer?.let { open ->
                VideoMenuItem(
                    icon = Icons.Filled.Fullscreen,
                    label = stringResource(R.string.video_menu_open_in_player),
                    onClick = { open(); onDismiss() },
                )
            }
            if (LocalPlayOnTv.current != null) {
                VideoMenuItem(
                    icon = Icons.Outlined.Tv,
                    label = stringResource(R.string.remote_play_on_tv),
                    onClick = { onAction(VideoMenuAction.PlayOnTv); onDismiss() },
                )
                VideoMenuItem(
                    icon = Icons.Outlined.QueuePlayNext,
                    label = stringResource(R.string.remote_play_next_on_tv),
                    onClick = { onAction(VideoMenuAction.PlayNextOnTv); onDismiss() },
                )
                VideoMenuItem(
                    icon = Icons.Outlined.AddToQueue,
                    label = stringResource(R.string.remote_add_to_tv_queue),
                    onClick = { onAction(VideoMenuAction.AddToTvQueue); onDismiss() },
                )
            }
            VideoMenuItem(
                icon = Icons.Filled.SkipNext,
                label = stringResource(R.string.video_menu_play_next),
                onClick = { onAction(VideoMenuAction.PlayNext); onDismiss() },
            )
            VideoMenuItem(
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                label = stringResource(R.string.video_menu_add_to_queue),
                onClick = { onAction(VideoMenuAction.AddToQueue); onDismiss() },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            VideoMenuItem(
                icon = likeIcon(state.isLiked),
                label = likeLabel(state.isLiked),
                onClick = { onAction(VideoMenuAction.ToggleLike); onDismiss() },
            )
            VideoMenuItem(
                icon = dislikeIcon(state.isDisliked),
                label = dislikeLabel(state.isDisliked),
                onClick = { onAction(VideoMenuAction.ToggleDislike); onDismiss() },
            )
            VideoMenuItem(
                icon = Icons.Filled.WatchLater,
                label = stringResource(
                    if (state.isInWatchLater) R.string.video_menu_remove_from_watch_later
                    else R.string.video_menu_add_to_watch_later,
                ),
                onClick = { onAction(VideoMenuAction.ToggleWatchLater); onDismiss() },
            )
            VideoMenuItem(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                label = stringResource(R.string.video_menu_add_to_playlist),
                onClick = { onAction(VideoMenuAction.AddToPlaylist); onDismiss() },
            )
            VideoMenuItem(
                icon = if (state.isWatched) Icons.Filled.CheckCircle else Icons.Filled.CheckCircleOutline,
                label = stringResource(
                    if (state.isWatched) R.string.video_menu_unmark_as_watched
                    else R.string.video_menu_mark_as_watched,
                ),
                onClick = { onAction(VideoMenuAction.ToggleWatched); onDismiss() },
            )
            VideoMenuItem(
                icon = Icons.Filled.Download,
                label = stringResource(R.string.video_menu_download),
                onClick = { onAction(VideoMenuAction.Download); onDismiss() },
            )
            VideoMenuItem(
                icon = Icons.Filled.Share,
                label = stringResource(R.string.video_menu_share),
                onClick = { onAction(VideoMenuAction.Share); onDismiss() },
            )
            if (showOpenChannel) {
                VideoMenuItem(
                    icon = Icons.Filled.Person,
                    label = stringResource(R.string.video_menu_open_channel),
                    onClick = { onAction(VideoMenuAction.OpenChannel); onDismiss() },
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            state.listedIn?.let { place ->
                VideoMenuItem(
                    icon = Icons.Filled.VisibilityOff,
                    label = stringResource(
                        when (place) {
                            HiddenPlace.Continue -> R.string.video_menu_hide_from_continue
                            HiddenPlace.Subscriptions -> R.string.video_menu_hide_from_subscriptions
                        },
                    ),
                    onClick = { onAction(VideoMenuAction.HideFrom(place)); onDismiss() },
                )
            }
            VideoMenuItem(
                icon = Icons.Filled.Block,
                label = stringResource(R.string.video_menu_block_video),
                onClick = { onAction(VideoMenuAction.BlockVideo); onDismiss() },
            )
            if (showOpenChannel) {
                VideoMenuItem(
                    icon = Icons.Filled.PersonOff,
                    label = stringResource(R.string.video_menu_block_channel),
                    onClick = { onAction(VideoMenuAction.BlockChannel); onDismiss() },
                )
            }
        }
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
