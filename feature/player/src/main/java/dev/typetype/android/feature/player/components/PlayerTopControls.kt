package dev.typetype.android.feature.player.components

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.automirrored.filled.List
import dev.typetype.android.feature.player.state.next
import dev.typetype.android.feature.player.state.ResizeMode
import androidx.compose.runtime.MutableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.dislikeIcon
import dev.typetype.android.core.ui.components.dislikeLabel
import dev.typetype.android.core.ui.components.likeIcon
import dev.typetype.android.core.ui.components.likeLabel
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.feature.player.LocalPlayerTvAction

// On the page the arrow points down, where the player goes when it is put away; in fullscreen it leaves fullscreen.
// Fullscreen keeps the picture size and the chapters one touch away; on the page they stay in the options and on the time bar.
@Composable
internal fun PlayerTopBar(
    title: String,
    onNavigateBack: () -> Unit,
    onOpenOptions: () -> Unit,
    onEnterPip: () -> Unit,
    isFullscreen: Boolean,
    isPipAvailable: Boolean,
    modifier: Modifier = Modifier,
    onOpenChapters: (() -> Unit)? = null,
    pictureSize: MutableState<ResizeMode>? = null,
    compact: Boolean = false,
    expanded: Boolean = false,
    status: @Composable () -> Unit = {},
) {
    val iconSize = if (expanded) 32.dp else 24.dp
    Row(
        modifier = modifier.padding(if (compact) Space.xs else Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OverlayIconButton(onNavigateBack, compact = compact, expanded = expanded) {
            Icon(
                imageVector = if (isFullscreen) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_back),
                modifier = Modifier.size(if (isFullscreen) iconSize else iconSize + 4.dp),
                tint = Color.White,
            )
        }
        if (isFullscreen) {
            Text(
                text = title,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (expanded) MaterialTheme.typography.contentTitle else MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(horizontal = Space.sm),
            )
        } else {
            Box(modifier = Modifier.weight(1f))
        }
        status()
        LocalPlayerThumbs.current?.takeIf { isFullscreen }?.let { thumbs ->
            OverlayIconButton(thumbs.onToggleLike, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = likeIcon(thumbs.isLiked),
                    contentDescription = likeLabel(thumbs.isLiked),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
            OverlayIconButton(thumbs.onToggleDislike, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = dislikeIcon(thumbs.isDisliked),
                    contentDescription = dislikeLabel(thumbs.isDisliked),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
        }
        if (isPipAvailable) {
            OverlayIconButton(onEnterPip, compact = compact, expanded = expanded) {
                Icon(
                    painter = painterResource(R.drawable.ic_pip),
                    contentDescription = stringResource(R.string.player_pip),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
        }
        if (isFullscreen && pictureSize != null) {
            OverlayIconButton({ pictureSize.value = pictureSize.value.next() }, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = pictureSize.value.icon(),
                    contentDescription = stringResource(R.string.playback_options_image),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
        }
        if (isFullscreen && onOpenChapters != null) {
            OverlayIconButton(onOpenChapters, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = stringResource(R.string.player_chapters),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
        }
        LocalPlayerTvAction.current?.let { playOnTv ->
            OverlayIconButton(playOnTv, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = Icons.Outlined.Tv,
                    contentDescription = stringResource(R.string.remote_play_on_tv),
                    modifier = Modifier.size(iconSize),
                    tint = Color.White,
                )
            }
        }
        OverlayIconButton(onOpenOptions, compact = compact, expanded = expanded) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.player_playback_options),
                modifier = Modifier.size(iconSize),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun OverlayIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    expanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.padding(2.dp).size(
            when {
                expanded -> 64.dp
                compact -> 36.dp
                else -> 44.dp
            },
        ),
        content = content,
    )
}

private fun ResizeMode.icon(): ImageVector = when (this) {
    ResizeMode.Fit -> Icons.Filled.FitScreen
    ResizeMode.Crop -> Icons.Filled.Crop
    ResizeMode.Stretch -> Icons.Filled.AspectRatio
}
