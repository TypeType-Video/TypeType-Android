package dev.typetype.android.feature.shorts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.VideoCardMenu
import dev.typetype.android.core.ui.components.VideoMenuAction
import dev.typetype.android.core.ui.components.VideoMenuItemState
import dev.typetype.android.core.ui.components.dislikeIcon
import dev.typetype.android.core.ui.components.dislikeLabel
import dev.typetype.android.core.ui.components.likeIcon
import dev.typetype.android.core.ui.components.likeLabel
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.OnVideoTextShadow
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.feed.Video

@Composable
internal fun ShortsActionRail(
    video: Video,
    state: VideoMenuItemState,
    likeCount: Long?,
    dislikeCount: Long?,
    isSubscribed: Boolean,
    subscriptionInFlight: Boolean,
    onOpenChannel: () -> Unit,
    onToggleSubscription: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPlaybackOptions: (() -> Unit)?,
    onAction: (VideoMenuAction) -> Unit,
    refused: Boolean,
    onToggleRefused: () -> Unit,
    onShowComments: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var menuVisible by remember(video.id) { mutableStateOf(false) }
    // The actions fade in when their Short takes the screen.
    val arrival = remember(video.id) { Animatable(0f) }
    val fade = Motion.fade<Float>()
    LaunchedEffect(arrival) { arrival.animateTo(1f, fade) }
    Column(
        modifier = modifier.graphicsLayer { alpha *= arrival.value.coerceIn(0f, 1f) },
        verticalArrangement = Arrangement.spacedBy(Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (video.uploaderUrl.isNotBlank()) {
            ShortsChannelDisc(
                name = video.uploaderName,
                avatarUrl = video.uploaderAvatarUrl,
                isSubscribed = isSubscribed,
                inFlight = subscriptionInFlight,
                onOpenChannel = onOpenChannel,
                onToggleSubscription = onToggleSubscription,
            )
        }
        val likes = likeCount?.takeIf { it > 0L }?.let(Formats::count)
        val dislikes = dislikeCount?.takeIf { it > 0L }?.let(Formats::count)
        ShortsActionButton(
            icon = likeIcon(state.isLiked),
            contentDescription = likeLabel(state.isLiked),
            active = state.isLiked,
            caption = likes,
            captionDescription = likes?.let { stringResource(R.string.player_likes_count, it) },
            onClick = { onAction(VideoMenuAction.ToggleLike) },
        )
        ShortsActionButton(
            icon = dislikeIcon(state.isDisliked),
            contentDescription = dislikeLabel(state.isDisliked),
            active = state.isDisliked,
            caption = dislikes,
            captionDescription = dislikes?.let { stringResource(R.string.player_dislikes_count, it) },
            onClick = { onAction(VideoMenuAction.ToggleDislike) },
        )
        onShowComments?.let {
            ShortsActionButton(
                icon = Icons.Outlined.ChatBubbleOutline,
                contentDescription = stringResource(R.string.comments_title),
                onClick = it,
            )
        }
        ShortsActionButton(
            icon = Icons.Filled.Share,
            contentDescription = stringResource(R.string.video_menu_share),
            onClick = { onAction(VideoMenuAction.Share) },
        )
        ShortsActionButton(
            icon = if (refused) Icons.Filled.VisibilityOff else Icons.Outlined.VisibilityOff,
            contentDescription = stringResource(R.string.shorts_not_interested),
            active = refused,
            caption = if (refused) stringResource(R.string.shorts_not_interested_on) else null,
            onClick = onToggleRefused,
        )
        ShortsActionButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.video_more_actions),
            onClick = { menuVisible = true },
        )
    }
    if (menuVisible) {
        VideoCardMenu(
            onAction = onAction,
            onDismiss = { menuVisible = false },
            state = state,
            onOpenInPlayer = onOpenPlayer,
            onPlaybackOptions = onPlaybackOptions,
        )
    }
}

@Composable
private fun ShortsActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    caption: String? = null,
    captionDescription: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // The icon gives way under the finger, and an action that turns on swells then settles.
    val quick = Motion.quick<Float>()
    val press by animateFloatAsState(if (pressed) 0.92f else 1f, quick, label = "press")
    val swell = remember { Animatable(1f) }
    var wasActive by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        if (active && !wasActive) {
            swell.animateTo(1.25f, quick)
            swell.animateTo(1f, quick)
        }
        wasActive = active
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        ) {
            // No disc behind the icon: a soft shadow keeps it readable on a white picture and leaves the picture whole.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer {
                    scaleX = press * swell.value
                    scaleY = press * swell.value
                },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = 0.7f),
                    modifier = Modifier.size(ICON).offset(y = 1.dp).blur(4.dp, BlurredEdgeTreatment.Unbounded),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (active) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(ICON),
                )
            }
        }
        caption?.let {
            Text(
                text = it,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(shadow = OnVideoTextShadow),
                maxLines = 1,
                modifier = Modifier.semantics { captionDescription?.let { said -> this.contentDescription = said } },
            )
        }
    }
}

private val ICON = 32.dp
