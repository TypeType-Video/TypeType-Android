package dev.typetype.android.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.player.LocalVideoOpenOrigin
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.library.PlaylistVideo
import dev.typetype.android.domain.library.VideoMeta

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistVideoCard(
    video: PlaylistVideo,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    isWatched: Boolean,
    modifier: Modifier = Modifier,
    format: VideoCardFormat = VideoCardFormat.Large,
    meta: VideoMeta? = null,
    onChannelClick: ((channelUrl: String) -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val avatarUrl = video.channelAvatarUrl.ifBlank { meta?.channelAvatarUrl.orEmpty() }.takeIf(String::isNotBlank)
    val channelName = video.channelName.ifBlank { meta?.channelName.orEmpty() }.takeIf(String::isNotBlank)
    val channelUrl = video.channelUrl.ifBlank { meta?.channelUrl.orEmpty() }.takeIf(String::isNotBlank)
    val openChannel = if (onChannelClick != null && channelUrl != null) ({ onChannelClick(channelUrl) }) else null
    val branding = rememberVideoBranding(
        sourceUrl = video.url,
        title = video.title,
        thumbnailUrl = video.thumbnailUrl,
        durationSeconds = video.durationSeconds,
    )
    val channelDescription = when {
        openChannel == null -> null
        channelName != null -> stringResource(R.string.video_open_channel_accessibility, channelName)
        else -> stringResource(R.string.video_menu_open_channel)
    }
    val origin = LocalVideoOpenOrigin.current
    val place = rememberThumbnailPlace()
    val cornerPx = imageCornerPx(format)

    VideoCardLayout(
        format = format,
        title = branding.title,
        details = listOfNotNull(channelName),
        modifier = modifier
            .combinedClickable(
                onClick = {
                    place.markOn(origin, branding.thumbnailUrl, branding.title, cornerPx)
                    onClick()
                },
                onLongClick = onLongPress,
                role = Role.Button,
            )
            .padding(horizontal = Space.lg, vertical = Space.md),
        avatar = if (format == VideoCardFormat.Large && (avatarUrl != null || channelName != null)) {
            {
                ChannelAvatar(
                    avatarUrl = avatarUrl.orEmpty(),
                    name = channelName.orEmpty(),
                    size = 36.dp,
                    contentDescription = channelDescription,
                    modifier = if (openChannel != null) {
                        Modifier.combinedClickable(onClick = openChannel, role = Role.Button)
                    } else {
                        Modifier
                    },
                )
            }
        } else {
            null
        },
        trailing = trailing ?: if (onMoreClick != null) ({ VideoMoreActionsButton(onClick = onMoreClick) }) else null,
    ) { imageModifier ->
        VideoCardThumbnail(
            imageUrl = branding.thumbnailUrl,
            format = format,
            watched = isWatched,
            progressFraction = 0f,
            place = place,
            modifier = imageModifier,
        ) {
            VideoDurationBadge(
                durationSeconds = video.durationSeconds,
                modifier = Modifier.align(Alignment.BottomEnd).padding(if (format == VideoCardFormat.Large) Space.sm else Space.xs),
            )
        }
    }
}
