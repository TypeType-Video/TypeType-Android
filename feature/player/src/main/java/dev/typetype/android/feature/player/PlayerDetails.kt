package dev.typetype.android.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.navigation.isYouTubeVideoUrl
import dev.typetype.android.domain.playback.PlaybackQueueState
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.stream.liveBadge
import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.feature.menu.rememberVideoMenuScope
import dev.typetype.android.feature.player.components.DescriptionSection
import dev.typetype.android.feature.player.components.PlayerDiscussionEntry
import dev.typetype.android.feature.player.components.RelatedStreamsSection
import dev.typetype.android.feature.player.components.UploaderCard
import dev.typetype.android.feature.player.livechat.LiveChatSheet
import dev.typetype.android.feature.player.livechat.TwitchVodChatSheet
import dev.typetype.android.feature.player.queue.PlaybackQueueControls

@Composable
internal fun PlayerDetails(
    stream: Stream,
    videoUrl: String,
    player: Player?,
    userSettings: UserSettings,
    playbackQueue: PlaybackQueueState,
    isLiked: Boolean,
    isDisliked: Boolean,
    isInWatchLater: Boolean,
    isSubscribed: Boolean,
    subscriptionInFlight: Boolean,
    downloadInFlight: Boolean,
    onAction: (PlayerAction) -> Unit,
    onShowComments: () -> Unit,
    commentPreview: String?,
    onShowDownloads: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleSubscription: () -> Unit,
    modifier: Modifier = Modifier,
    chatDocked: Boolean = false,
) {
    val branding = rememberVideoBranding(
        sourceUrl = videoUrl,
        title = stream.title,
        thumbnailUrl = stream.thumbnailUrl,
        durationSeconds = stream.durationSeconds,
    )
    var liveChatVisible by remember(videoUrl) { mutableStateOf(false) }
    var vodChatVisible by remember(videoUrl) { mutableStateOf(false) }
    val vodChatAvailable = TwitchUrls.parse(videoUrl) is TwitchTarget.Vod && !chatDocked
    val twitch = TwitchUrls.parse(videoUrl) != null
    val liveChatAvailable = stream.isLive && (isYouTubeVideoUrl(videoUrl) || twitch)
    Column(
        modifier = modifier.padding(horizontal = Space.edge, vertical = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        DescriptionSection(
            title = branding.title,
            viewCount = stream.viewCount,
            releaseDateMillis = stream.uploadedAtMillis,
            description = stream.description,
            videoUrl = videoUrl,
            onTimestampClick = { player?.seekTo(it) },
            liveBadge = stream.liveBadge(),
        )
        UploaderCard(
            name = stream.uploaderName,
            avatarUrl = stream.uploaderAvatarUrl,
            subscriberCount = if (twitch) -1 else stream.uploaderSubscriberCount,
            verified = stream.uploaderVerified,
            isSubscribed = isSubscribed,
            subscriptionInFlight = subscriptionInFlight,
            onCardClick = { onOpenChannel(stream.uploaderUrl) },
            onSubscribeClick = onToggleSubscription.takeUnless { twitch },
        )
        // Twitch videos live outside the server library: likes, playlists, comments and downloads do not apply.
        if (twitch) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                TwitchLiveChatButton(visible = liveChatAvailable, onClick = { liveChatVisible = true })
                TwitchLiveChatButton(visible = vodChatAvailable, onClick = { vodChatVisible = true }, replay = true)
                stream.liveRecording?.url?.let { url -> TwitchStartOverButton(onClick = { onAction(PlayerAction.OnStartOver(url)) }) }
            }
        } else {
            PlayerInteractionRow(
                isLiked = isLiked,
                isDisliked = isDisliked,
                likeCount = stream.likeCount,
                dislikeCount = stream.dislikeCount,
                isSaved = isInWatchLater,
                shareUrl = videoUrl,
                onToggleLike = { onAction(PlayerAction.OnToggleLike) },
                onToggleDislike = { onAction(PlayerAction.OnToggleDislike) },
                onSave = { onAction(PlayerAction.OnOpenPlaylistPicker) },
                onDownload = onShowDownloads,
                downloadInFlight = downloadInFlight,
            )
            if (liveChatAvailable) {
                PlayerDiscussionEntry(
                    icon = Icons.Outlined.Forum,
                    title = stringResource(R.string.live_chat_title),
                    onClick = { liveChatVisible = true },
                )
            }
            if (!userSettings.hideComments && !liveChatAvailable) {
                PlayerDiscussionEntry(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = stringResource(R.string.comments_title),
                    onClick = onShowComments,
                    preview = commentPreview,
                )
            }
        }
        PlaybackQueueControls(playbackQueue)
    }
    if (vodChatVisible && vodChatAvailable) {
        TwitchVodChatSheet(videoUrl, stream.uploaderUrl, player, onDismiss = { vodChatVisible = false })
    }
    if (liveChatVisible && liveChatAvailable) {
        LiveChatSheet(videoUrl = videoUrl, onDismiss = { liveChatVisible = false })
    }
}

@Composable
internal fun PlayerRecommendations(
    stream: Stream,
    userSettings: UserSettings,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (PlayerAction) -> Unit,
    playsNext: Boolean,
    modifier: Modifier = Modifier,
) {
    if (userSettings.hideRelatedVideos) return
    RelatedStreamsSection(
        videos = stream.relatedStreams,
        onPlayVideo = onPlayVideo,
        menuScope = rememberVideoMenuScope(onOpenChannel = onOpenChannel),
        onOpenChannel = onOpenChannel,
        autoplayEnabled = userSettings.autoplay,
        onAutoplayChange = { onAction(PlayerAction.OnSetAutoplay(it)) },
        playsNext = playsNext,
        modifier = modifier.padding(start = Space.edge, end = Space.edge, bottom = Space.xl),
    )
}
