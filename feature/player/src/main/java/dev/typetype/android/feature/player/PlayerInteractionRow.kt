package dev.typetype.android.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.dislikeIcon
import dev.typetype.android.core.ui.components.dislikeLabel
import dev.typetype.android.core.ui.components.likeIcon
import dev.typetype.android.core.ui.components.likeLabel
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.share.ShareChooserSheet

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PlayerInteractionRow(
    isLiked: Boolean,
    isDisliked: Boolean,
    isInWatchLater: Boolean,
    shareUrl: String,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowComments: (() -> Unit)?,
    onShowLiveChat: (() -> Unit)? = null,
    onDownload: () -> Unit,
    downloadInFlight: Boolean = false,
    audioOnlyEnabled: Boolean = false,
    audioOnlyAvailable: Boolean = false,
    audioOnlyChanging: Boolean = false,
    onToggleAudioOnly: () -> Unit = {},
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    var shareSheetOpen by remember { mutableStateOf(false) }
    val actions: @Composable (Boolean) -> Unit = { expanded ->
        PlayerActionButton(
            expanded = expanded,
            icon = likeIcon(isLiked),
            contentDescription = likeLabel(isLiked),
            selected = isLiked,
            onClick = onToggleLike,
        )
        PlayerActionButton(
            expanded = expanded,
            icon = dislikeIcon(isDisliked),
            contentDescription = dislikeLabel(isDisliked),
            selected = isDisliked,
            onClick = onToggleDislike,
        )
        PlayerActionButton(
            expanded = expanded,
            icon = if (isInWatchLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
            contentDescription = stringResource(
                if (isInWatchLater) R.string.player_remove_from_watch_later
                else R.string.player_add_to_watch_later,
            ),
            selected = isInWatchLater,
            onClick = onToggleWatchLater,
        )
        PlayerActionButton(
            expanded = expanded,
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            contentDescription = stringResource(R.string.player_add_to_playlist),
            onClick = onAddToPlaylist,
        )
        onShowLiveChat?.let {
            PlayerActionButton(
                expanded = expanded,
                icon = Icons.Outlined.Forum,
                contentDescription = stringResource(R.string.live_chat_title),
                onClick = it,
            )
        }
        onShowComments?.let {
            PlayerActionButton(
                expanded = expanded,
                icon = Icons.Outlined.ChatBubbleOutline,
                contentDescription = stringResource(R.string.comments_title),
                onClick = it,
            )
        }
        if (audioOnlyAvailable) {
            PlayerActionButton(
                expanded = expanded,
                icon = Icons.Filled.GraphicEq,
                contentDescription = stringResource(R.string.player_audio_only),
                selected = audioOnlyEnabled,
                enabled = !audioOnlyChanging,
                onClick = onToggleAudioOnly,
            )
        }
        PlayerActionButton(
            expanded = expanded,
            icon = Icons.Filled.Download,
            contentDescription = stringResource(R.string.player_download),
            enabled = !downloadInFlight,
            onClick = onDownload,
        )
        PlayerActionButton(
            expanded = expanded,
            icon = Icons.Filled.Share,
            contentDescription = stringResource(R.string.video_menu_share),
            onClick = { shareSheetOpen = true },
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { actions(true) }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) { actions(false) }
        }
    }
    if (shareSheetOpen) {
        ShareChooserSheet(
            serverBaseUrl = serverBaseUrl,
            videoUrl = shareUrl,
            onDismiss = { shareSheetOpen = false },
        )
    }
}

// Twitch keeps only its chat among the watch page actions: the live chat, or the chat replay of a past broadcast.
@Composable
internal fun TwitchLiveChatButton(visible: Boolean, onClick: () -> Unit, replay: Boolean = false) {
    if (!visible) return
    PlayerActionButton(
        icon = Icons.Outlined.Forum,
        contentDescription = stringResource(if (replay) R.string.vod_chat_title else R.string.live_chat_title),
        onClick = onClick,
        expanded = true,
    )
}

// Twitch rewinds a live into its recording in progress; here it opens from the start, and the live is one tap back.
@Composable
internal fun TwitchStartOverButton(onClick: () -> Unit) {
    PlayerActionButton(
        icon = Icons.Filled.Replay,
        contentDescription = stringResource(R.string.player_start_over),
        onClick = onClick,
        expanded = true,
    )
}

@Composable
private fun PlayerActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    expanded: Boolean,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    Column(
        modifier = if (expanded) Modifier.width(100.dp) else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.size(if (expanded) 72.dp else 48.dp),
            ) {
                Icon(
                    imageVector = icon,
                    modifier = Modifier.size(if (expanded) 36.dp else 24.dp),
                    contentDescription = contentDescription,
                    tint = when {
                        selected -> MaterialTheme.colorScheme.primary
                        enabled -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        if (expanded) {
            Text(
                text = contentDescription,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
