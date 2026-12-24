package dev.typetype.android.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.player.LocalVideoOpenOrigin
import dev.typetype.android.core.ui.prewarm.cardPlaybackPrewarm
import dev.typetype.android.core.ui.prewarm.rememberCardPlaybackPrewarm
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.feed.VideoAvailability
import dev.typetype.android.domain.feed.VideoBadgeStatus
import dev.typetype.android.domain.feed.availabilityAt
import dev.typetype.android.domain.feed.badgeStatusAt
import dev.typetype.android.domain.feed.releaseTimeMillis

/** The video card of every list, in one of three formats. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoCard(
    video: Video,
    modifier: Modifier = Modifier,
    format: VideoCardFormat = VideoCardFormat.Large,
    onMenuAction: ((VideoMenuAction) -> Unit)? = null,
    menuItemState: VideoMenuItemState = VideoMenuItemState(),
    onClick: () -> Unit = {},
    onChannelClick: (() -> Unit)? = null,
    rank: Int? = null,
    action: (@Composable () -> Unit)? = null,
    showChannel: Boolean = true,
    details: List<String>? = null,
) {
    var menuVisible by remember { mutableStateOf(false) }
    var availabilityVisible by remember { mutableStateOf(false) }
    val availability = video.availabilityAt(System.currentTimeMillis())
    val branding = rememberVideoBranding(
        sourceUrl = video.url,
        title = video.title,
        thumbnailUrl = video.thumbnailUrl,
        durationSeconds = video.durationSeconds,
    )
    val open = stringResource(R.string.video_open_accessibility, branding.title)
    val openDescription = if (rank != null) stringResource(R.string.video_rank_accessibility, rank, open) else open
    val channelDescription = stringResource(R.string.video_open_channel_accessibility, video.uploaderName)
    val playbackPrewarm = rememberCardPlaybackPrewarm(video.url, video.isLive)
    val origin = LocalVideoOpenOrigin.current
    val place = rememberThumbnailPlace()
    val cornerPx = imageCornerPx(format)
    val menuButton = onMenuAction != null && format != VideoCardFormat.Small

    VideoCardLayout(
        format = format,
        title = branding.title,
        // A list that says something else than the views and the age (the day a video was watched) gives its own lines.
        details = details ?: (listOfNotNull(video.uploaderName.takeIf { showChannel && it.isNotBlank() }) + video.metadata()),
        modifier = modifier
            .cardPlaybackPrewarm(playbackPrewarm)
            .semantics {
                contentDescription = openDescription
                if (onChannelClick != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(channelDescription) {
                            onChannelClick()
                            true
                        },
                    )
                }
            }
            .combinedClickable(
                onClick = {
                    if (availability == VideoAvailability.Playable) {
                        place.markOn(origin, branding.thumbnailUrl, branding.title, cornerPx)
                        onClick()
                    } else {
                        availabilityVisible = true
                    }
                },
                onLongClick = if (onMenuAction != null) ({ menuVisible = true }) else null,
                role = Role.Button,
            ),
        avatar = if (format == VideoCardFormat.Large && showChannel) {
            {
                ChannelAvatar(
                    avatarUrl = video.uploaderAvatarUrl,
                    name = video.uploaderName,
                    size = 36.dp,
                    contentDescription = channelDescription.takeIf { onChannelClick != null },
                    modifier = if (onChannelClick != null) {
                        Modifier.combinedClickable(onClick = onChannelClick, role = Role.Button)
                    } else {
                        Modifier
                    },
                )
            }
        } else {
            null
        },
        trailing = if (action != null || menuButton) {
            {
                action?.invoke()
                if (menuButton) VideoMoreActionsButton(onClick = { menuVisible = true })
            }
        } else {
            null
        },
        rank = rank.takeIf { format == VideoCardFormat.Row },
    ) { imageModifier ->
        VideoCardThumbnail(
            imageUrl = branding.thumbnailUrl,
            format = format,
            watched = menuItemState.isWatched,
            progressFraction = menuItemState.progressFraction,
            place = place,
            modifier = imageModifier,
        ) {
            VideoThumbnailBadges(
                video = video,
                edgePadding = if (format == VideoCardFormat.Large) 8.dp else 4.dp,
                compact = format != VideoCardFormat.Large,
            )
        }
    }

    if (menuVisible && onMenuAction != null) {
        VideoCardMenu(
            onAction = onMenuAction,
            onDismiss = { menuVisible = false },
            state = menuItemState,
            title = video.title,
            channel = video.uploaderName,
        )
    }
    if (availabilityVisible) {
        VideoAvailabilityDialog(
            availability = availability,
            onDismiss = { availabilityVisible = false },
        )
    }
}

@Composable
private fun Video.metadata(): List<String> {
    val nowMillis = System.currentTimeMillis()
    val scheduledAt = releaseTimeMillis()?.takeIf { it > nowMillis }
    val badge = badgeStatusAt(nowMillis)
    val views = when {
        viewCount >= 0L && badge == VideoBadgeStatus.Live ->
            stringResource(R.string.video_watching_short, Formats.count(viewCount))
        viewCount >= 0L -> stringResource(R.string.video_views_short, Formats.count(viewCount))
        scheduledAt != null &&
            (badge == VideoBadgeStatus.Premiere || badge == VideoBadgeStatus.Upcoming) ->
            stringResource(R.string.video_premieres_at, Formats.ago(scheduledAt))
        else -> stringResource(R.string.video_views_hidden_by_provider)
    }
    val started = releaseTimeMillis()?.takeIf { scheduledAt == null }
    // A live says how long it has been on, which is what tells a fresh one from one about to end.
    val published = when {
        started == null -> null
        badge == VideoBadgeStatus.Live -> stringResource(R.string.video_live_since, elapsed((nowMillis - started) / 60_000))
        else -> Formats.ago(started)
    }
    return listOfNotNull(views, published)
}

@Composable
private fun elapsed(minutes: Long): String = if (minutes < 60) {
    stringResource(R.string.playlist_total_minutes, minutes.toInt().coerceAtLeast(1))
} else {
    stringResource(R.string.playlist_total_hours, (minutes / 60).toInt(), (minutes % 60).toInt())
}
