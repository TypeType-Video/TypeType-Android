package dev.typetype.android.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.dislikeIcon
import dev.typetype.android.core.ui.components.dislikeLabel
import dev.typetype.android.core.ui.components.likeIcon
import dev.typetype.android.core.ui.components.likeLabel
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.share.ShareChooserSheet
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats

internal class PlayerActionSpec(
    val icon: ImageVector,
    val label: String,
    val text: String? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val weight: Float = 1f,
    val onClick: () -> Unit,
)

// Five actions on one line whatever the phone: comments and chat have their own card, audio only and the sleep
// timer live in the player options, and « À regarder plus tard » opens with the playlists behind Save.
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun PlayerInteractionRow(
    isLiked: Boolean,
    isDisliked: Boolean,
    likeCount: Long,
    dislikeCount: Long,
    isSaved: Boolean,
    shareUrl: String,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onSave: () -> Unit,
    onDownload: () -> Unit,
    downloadInFlight: Boolean = false,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val haptics = LocalHapticFeedback.current
    var shareSheetOpen by remember { mutableStateOf(false) }
    val likes = likeCount.takeIf { it > 0 }?.let { Formats.count(it) }
    // Known only where the instance asks Return YouTube Dislike: the server sends -1 otherwise.
    val dislikes = dislikeCount.takeIf { it > 0 }?.let { Formats.count(it) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        // Words only where the longest one fits whole in its pill, at the text size in use: a cut word reads worse than none.
        val labelled = maxWidth >= LABELLED_MIN_WIDTH * fontScale
        val countFits = labelled || fontScale <= COUNT_MAX_FONT_SCALE
        // A second count widens a second pill: it shows only where the three plain pills keep a full touch target.
        val plainWidth = (maxWidth - Space.sm * 4) / (LIKE_WEIGHT + DISLIKE_WEIGHT + 3f)
        val dislikesFit = dislikes != null && countFits && (labelled || plainWidth >= 48.dp)
        val actions = listOf(
            PlayerActionSpec(
                icon = likeIcon(isLiked),
                label = listOfNotNull(likeLabel(isLiked), likes?.let { stringResource(R.string.player_likes_count, it) })
                    .joinToString(),
                text = likes.takeIf { countFits } ?: likeLabel(isLiked).takeIf { labelled },
                selected = isLiked,
                weight = if (likes != null && countFits) LIKE_WEIGHT else 1f,
                onClick = {
                    haptics.performHapticFeedback(if (isLiked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    onToggleLike()
                },
            ),
            PlayerActionSpec(
                icon = dislikeIcon(isDisliked),
                label = listOfNotNull(dislikeLabel(isDisliked), dislikes?.let { stringResource(R.string.player_dislikes_count, it) })
                    .joinToString(),
                text = dislikes.takeIf { dislikesFit } ?: dislikeLabel(isDisliked).takeIf { labelled },
                selected = isDisliked,
                weight = if (dislikesFit) DISLIKE_WEIGHT else 1f,
                onClick = onToggleDislike,
            ),
            PlayerActionSpec(
                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = stringResource(R.string.action_save),
                selected = isSaved,
                onClick = onSave,
            ),
            PlayerActionSpec(
                icon = Icons.Outlined.FileDownload,
                label = stringResource(R.string.player_download),
                enabled = !downloadInFlight,
                onClick = onDownload,
            ),
            PlayerActionSpec(Icons.Outlined.Share, stringResource(R.string.video_menu_share)) { shareSheetOpen = true },
        )
        ButtonGroup(
            overflowIndicator = {},
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            actions.forEach { action ->
                customItem(
                    buttonGroupContent = {
                        val interaction = remember { MutableInteractionSource() }
                        PlayerActionPill(
                            action = action,
                            labelled = labelled,
                            interaction = interaction,
                            modifier = Modifier.weight(action.weight).animateWidth(interaction),
                        )
                    },
                    menuContent = {},
                )
            }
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
    PlayerActionPill(
        action = PlayerActionSpec(
            icon = Icons.Outlined.Forum,
            label = stringResource(if (replay) R.string.vod_chat_title else R.string.live_chat_title),
            onClick = onClick,
        ),
        labelled = true,
    )
}

// Twitch rewinds a live into its recording in progress; here it opens from the start, and the live is one tap back.
@Composable
internal fun TwitchStartOverButton(onClick: () -> Unit) {
    PlayerActionPill(
        action = PlayerActionSpec(Icons.Outlined.Replay, stringResource(R.string.player_start_over), onClick = onClick),
        labelled = true,
    )
}

@Composable
internal fun PlayerActionPill(
    action: PlayerActionSpec,
    labelled: Boolean,
    modifier: Modifier = Modifier,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (action.selected) {
            colors.primary.copy(alpha = SELECTED_TINT).compositeOver(colors.surfaceContainerHigh)
        } else {
            colors.surfaceContainerHigh
        },
        animationSpec = Motion.fade(),
        label = "player_action_container",
    )
    val content = when {
        action.selected -> colors.primary
        action.enabled -> colors.onSurface
        else -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
    }
    val text = action.text ?: action.label.takeIf { labelled }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = action.enabled,
                role = Role.Button,
                onClick = action.onClick,
            )
            .semantics { contentDescription = action.label }
            .padding(horizontal = Space.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = action.icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        if (text != null) {
            Spacer(Modifier.width(Space.sm))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics { testTag = PLAYER_ACTION_WORD_TAG },
            )
        }
    }
}

internal const val PLAYER_ACTION_WORD_TAG = "player-action-word"
private val LABELLED_MIN_WIDTH = 800.dp
private const val COUNT_MAX_FONT_SCALE = 1.3f
private const val LIKE_WEIGHT = 1.9f
private const val DISLIKE_WEIGHT = 1.6f
private const val SELECTED_TINT = 0.16f
private const val DISABLED_ALPHA = 0.38f
