package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.dislikeIcon
import dev.typetype.android.core.ui.components.dislikeLabel
import dev.typetype.android.core.ui.components.likeIcon
import dev.typetype.android.core.ui.components.likeLabel
import dev.typetype.android.feature.player.state.ResizeMode

@Composable
internal fun PlayerTopBar(
    title: String,
    onNavigateBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenOptions: () -> Unit,
    onEnterPip: () -> Unit,
    onCycleResizeMode: () -> Unit,
    resizeMode: ResizeMode,
    isFullscreen: Boolean,
    isPipAvailable: Boolean,
    chaptersAvailable: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    expanded: Boolean = false,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BackButton(onNavigateBack, compact, expanded)
        if (isFullscreen) {
            Text(
                text = title,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (expanded) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
        } else {
            Box(modifier = Modifier.weight(1f))
        }
        TopActions(
            onOpenChapters,
            onOpenOptions,
            onEnterPip,
            onCycleResizeMode,
            resizeMode,
            isFullscreen,
            isPipAvailable,
            chaptersAvailable,
            compact,
            expanded,
        )
    }
}

@Composable
private fun BackButton(onNavigateBack: () -> Unit, compact: Boolean, expanded: Boolean) {
    OverlayIconButton(
        onClick = onNavigateBack,
        compact = compact,
        expanded = expanded,
        modifier = Modifier.padding(if (compact) 4.dp else 8.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.player_back),
            modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
            tint = Color.White,
        )
    }
}

@Composable
private fun TopActions(
    onOpenChapters: () -> Unit,
    onOpenOptions: () -> Unit,
    onEnterPip: () -> Unit,
    onCycleResizeMode: () -> Unit,
    resizeMode: ResizeMode,
    isFullscreen: Boolean,
    isPipAvailable: Boolean,
    chaptersAvailable: Boolean,
    compact: Boolean,
    expanded: Boolean,
) {
    Row(
        modifier = Modifier.padding(if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LocalPlayerThumbs.current?.takeIf { isFullscreen }?.let { thumbs ->
            OverlayIconButton(thumbs.onToggleLike, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = likeIcon(thumbs.isLiked),
                    contentDescription = likeLabel(thumbs.isLiked),
                    modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
                    tint = Color.White,
                )
            }
            OverlayIconButton(thumbs.onToggleDislike, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = dislikeIcon(thumbs.isDisliked),
                    contentDescription = dislikeLabel(thumbs.isDisliked),
                    modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
                    tint = Color.White,
                )
            }
        }
        if (isFullscreen) {
            OverlayIconButton(onCycleResizeMode, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = resizeMode.icon(),
                    contentDescription = stringResource(R.string.player_resize_mode),
                    modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
                    tint = Color.White,
                )
            }
        }
        if (isPipAvailable) {
            OverlayIconButton(onEnterPip, compact = compact, expanded = expanded) {
                Icon(
                    painter = painterResource(R.drawable.ic_pip),
                    contentDescription = stringResource(R.string.player_pip),
                    modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
                    tint = Color.White,
                )
            }
        }
        if (chaptersAvailable) {
            OverlayIconButton(onOpenChapters, compact = compact, expanded = expanded) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = stringResource(R.string.player_chapters),
                    modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
                    tint = Color.White,
                )
            }
        }
        OverlayIconButton(onOpenOptions, compact = compact, expanded = expanded) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.player_playback_options),
                modifier = Modifier.size(if (expanded) 32.dp else 24.dp),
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
                else -> 40.dp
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
