package dev.typetype.android.feature.player

import dev.typetype.android.feature.player.twitch.TwitchLiveDetails
import android.graphics.Rect
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.paging.PagingData
import dev.typetype.android.domain.comments.Comment
import dev.typetype.android.domain.comments.CommentsRepository
import dev.typetype.android.domain.library.Playlist
import dev.typetype.android.domain.playback.PlaybackQueueState
import dev.typetype.android.domain.preferences.RECOMMENDED_CODEC_KEY
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.feature.player.components.AudioOnlyPlaybackDefault
import dev.typetype.android.feature.player.components.AutoplayCountdownOverlay
import dev.typetype.android.feature.player.components.LocalMediaController
import dev.typetype.android.feature.player.components.PlayerGestureConfig
import dev.typetype.android.feature.player.components.PlayerSurfaceBox
import dev.typetype.android.feature.player.components.rememberAudioOnlyPlaybackState
import dev.typetype.android.feature.player.components.rememberIsInPipMode
import dev.typetype.android.feature.player.components.rememberPlaybackChapters
import dev.typetype.android.playback.PlaybackCodecSupport
import dev.typetype.android.playback.PrepareSabrPlayback
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import dev.typetype.android.feature.player.host.videoAspectRatio

@Composable
internal fun LoadedPlayer(
    stream: Stream,
    videoUrl: String,
    resumeAtMillis: Long,
    initialPlayWhenReady: Boolean,
    playbackBindGeneration: Long,
    isLiked: Boolean,
    isDisliked: Boolean,
    isInWatchLater: Boolean,
    gestureConfig: PlayerGestureConfig,
    playbackBrightnessPercent: Int?,
    autoplayCountdownSeconds: Int,
    audioOnlyPlaybackDefault: Boolean?,
    preferredCodec: String,
    userSettings: UserSettings,
    playlists: List<Playlist>,
    playlistPickerVisible: Boolean,
    playlistActionInFlight: Boolean,
    downloadInFlight: Boolean,
    playbackQueue: PlaybackQueueState,
    navigation: PlayerNavigationControls,
    endScreen: EndScreenActions,
    commentsFlow: Flow<PagingData<Comment>>,
    commentsRepository: CommentsRepository?,
    prepareSabrPlayback: PrepareSabrPlayback,
    codecSupport: PlaybackCodecSupport,
    loadSubtitleCues: LoadSubtitleCues,
    isFullscreen: Boolean,
    hostTransitionProgress: () -> Float = { 0f },
    onFullscreenChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onAutoplayVideo: (videoUrl: String) -> Unit = onPlayVideo,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    isSubscribed: Boolean = false,
    subscriptionInFlight: Boolean = false,
    onToggleSubscription: () -> Unit = {},
    danmakuState: PlayerDanmakuState = PlayerDanmakuState(),
    onDanmakuAction: (PlayerDanmakuAction) -> Unit = {},
    onAction: (PlayerAction) -> Unit = {},
) {
    val controller = LocalMediaController.current
    val isInPip by rememberIsInPipMode()
    var commentsVisible by remember { mutableStateOf(false) }
    var commentPreview by remember(videoUrl) { mutableStateOf<String?>(null) }
    var downloadPickerVisible by remember { mutableStateOf(false) }
    var codecFallbackGeneration by remember(stream.id) { mutableLongStateOf(0L) }
    val selections = rememberPlayerPlaybackSelectionState(
        stream = stream,
        defaultQuality = userSettings.defaultQuality,
        defaultAudioLanguage = userSettings.defaultAudioLanguage,
        subtitlesEnabled = userSettings.subtitlesEnabled,
        defaultSubtitleLanguage = userSettings.defaultSubtitleLanguage,
        preferOriginalLanguage = userSettings.preferOriginalLanguage,
        defaultPlaybackSpeed = userSettings.defaultPlaybackSpeed,
        preferredCodec = preferredCodec,
    )
    val sponsorBlockPolicy = rememberSponsorBlockPlaybackPolicy(stream, userSettings)
    val playbackChapters = rememberPlaybackChapters(stream.chapters, sponsorBlockPolicy)
    val audioOnlyState = controller?.let {
        rememberAudioOnlyPlaybackState(
            controller = it,
            stream = stream,
            default = AudioOnlyPlaybackDefault(videoUrl, audioOnlyPlaybackDefault),
        )
    }
    var pipSourceRect by remember(stream.id) { mutableStateOf<Rect?>(null) }
    val activity = LocalActivity.current
    val autoplayCountdown = rememberPlayerAutoplayCountdown(
        player = controller,
        stream = stream,
        currentVideoUrl = videoUrl,
        playbackQueue = playbackQueue,
        enabled = userSettings.autoplay,
        countdownSeconds = autoplayCountdownSeconds,
        onAdvanceQueue = { onAction(PlayerAction.OnAdvanceQueue) },
        onCancelQueueAutoplay = { onAction(PlayerAction.OnCancelQueueAutoplay) },
        onToggleQueueAutoplayPause = {
            onAction(PlayerAction.OnToggleQueueAutoplayPause)
        },
        onPlayVideo = onAutoplayVideo,
    )

    PlayerStreamBindingEffect(
        controller = controller,
        stream = stream,
        videoUrl = videoUrl,
        resumeAtMillis = resumeAtMillis,
        selections = selections,
        userSettings = userSettings,
        bindGenerations = playbackBindGeneration to codecFallbackGeneration,
        initialPlayWhenReady = initialPlayWhenReady,
        codecSupport = codecSupport,
        prepareSabrPlayback = prepareSabrPlayback,
    )

    LaunchedEffect(controller, selections.selectedSpeed) {
        controller?.setPlaybackSpeed(selections.selectedSpeed)
    }

    RuntimeCodecFallbackEffect(
        player = controller,
        enabled = selections.selectedCodec == RECOMMENDED_CODEC_KEY,
        codecSupport = codecSupport,
        onFallback = { codecFallbackGeneration += 1L },
    )

    PlayerSubtitleSelectionEffect(
        player = controller,
        selectedSubtitleKey = selections.selectedSubtitleKey,
    )

    PlayerProgressEffects(
        controller = controller,
        activity = activity,
        durationMillis = if (stream.holdsStartPosition) 0L else stream.durationSeconds * 1000L,
        live = PlayerLive(stream.id, stream.liveRecording).takeIf { stream.isLive },
        audioOnlyAvailable = !stream.isLive && !stream.isLiveContent,
        pipSourceRect = pipSourceRect,
        onSaveProgress = { url, position -> onAction(PlayerAction.OnSaveProgress(url, position)) },
    )

    val expandedTopPadding = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val expandedTopPaddingPx = with(LocalDensity.current) { expandedTopPadding.toPx() }
    val autoplayVisible by remember(hostTransitionProgress) {
        derivedStateOf { hostTransitionProgress() < 0.01f }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(
                // The floating window keeps reporting the status bar for a few frames: the video would shrink under it.
                if (isFullscreen || isInPip) {
                    Modifier
                } else {
                    Modifier.playerTopProgressPadding(
                        maxTopPx = expandedTopPaddingPx,
                        progress = hostTransitionProgress,
                    )
                },
            ),
    ) {
        val twitch = twitchWatch(videoUrl, stream)
        PlayerContentLayout(
            isFullscreen = isFullscreen,
            docked = twitch.dockedChat(videoUrl, stream, controller),
            twitch = twitch.chrome(videoUrl),
            isInPip = isInPip,
            hostTransitionProgress = hostTransitionProgress,
            videoAspectRatio = stream.videoAspectRatio() ?: 16f / 9f,
            viewport = { viewportModifier ->
                Box(
                    modifier = viewportModifier
                        .background(Color.Black)
                        .onGloballyPositioned { coordinates ->
                            val bounds = coordinates.boundsInWindow()
                            val updated = Rect(
                                bounds.left.roundToInt(),
                                bounds.top.roundToInt(),
                                bounds.right.roundToInt(),
                                bounds.bottom.roundToInt(),
                            )
                            if (updated != pipSourceRect) pipSourceRect = updated
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (controller != null) {
                        PlayerSurfaceBox(
                            player = controller,
                            stream = stream,
                            audioOnlyState = requireNotNull(audioOnlyState),
                            selectedCodec = selections.selectedCodec,
                            selectedQuality = selections.selectedQuality,
                            selectedAudioKey = selections.selectedAudioKey,
                            selectedSubtitleKey = selections.selectedSubtitleKey,
                            selectedSpeed = selections.selectedSpeed,
                            codecSupport = codecSupport,
                            onSelectCodec = {
                                selections.selectCodec(it)
                                onAction(PlayerAction.OnSetPreferredCodec(it))
                            },
                            onSelectQuality = selections::selectQuality,
                            onSelectAudio = selections::selectAudio,
                            onSelectSubtitle = selections::selectSubtitle,
                            onSelectSpeed = selections::selectSpeed,
                            onNavigateBack = {
                                if (isFullscreen) onFullscreenChange(false) else onNavigateBack()
                            },
                            onRetryPlayback = { onAction(PlayerAction.OnRetry) },
                            onOpenAccounts = onOpenAccounts,
                            pipSourceRect = pipSourceRect,
                            isFullscreen = isFullscreen,
                            onToggleFullscreen = { onFullscreenChange(!isFullscreen) },
                            sponsorBlockPolicy = sponsorBlockPolicy,
                            chapters = playbackChapters,
                            gestureConfig = gestureConfig,
                            playbackBrightnessPercent = playbackBrightnessPercent,
                            onPlaybackBrightnessChange = {
                                onAction(PlayerAction.OnSetPlaybackBrightness(it))
                            },
                            loadSubtitleCues = loadSubtitleCues,
                            captionStyles = userSettings.captionStyles,
                            danmakuState = danmakuState,
                            onDanmakuAction = onDanmakuAction,
                            hostTransitionProgress = hostTransitionProgress,
                            mediaId = videoUrl,
                            navigation = navigation,
                            endScreen = endScreen,
                            showEndScreens = !userSettings.hideEndScreens,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                    PlayerTvCastLayer(controller, stream.isLive, isFullscreen, isInPip, hostTransitionProgress) {
                        if (isFullscreen) onFullscreenChange(false) else onNavigateBack()
                    }
                    autoplayCountdown?.takeIf { autoplayVisible }?.let {
                        AutoplayCountdownOverlay(
                            state = it,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            },
            recommendations = { recommendationsModifier ->
                PlayerRecommendations(
                    stream, userSettings, onPlayVideo, onOpenChannel, onAction, playbackQueue.continuesWithRelated,
                    recommendationsModifier,
                )
            },
            details = { detailsModifier ->
                if (twitch.liveLogin != null) {
                    TwitchLiveDetails(stream, twitch.liveLogin, onOpenChannel, detailsModifier)
                } else PlayerDetails(
                    stream = stream,
                    videoUrl = videoUrl,
                    player = controller,
                    userSettings = userSettings,
                    playbackQueue = playbackQueue,
                    isLiked = isLiked,
                    isDisliked = isDisliked,
                    isInWatchLater = isInWatchLater,
                    isSubscribed = isSubscribed,
                    subscriptionInFlight = subscriptionInFlight,
                    downloadInFlight = downloadInFlight,
                    onAction = onAction,
                    onShowComments = { commentsVisible = true },
                    commentPreview = commentPreview,
                    onShowDownloads = { downloadPickerVisible = true },
                    onOpenChannel = onOpenChannel,
                    onToggleSubscription = onToggleSubscription,
                    modifier = detailsModifier,
                    chatDocked = twitch.vod,
                )
            },
        )
    }

    PlayerAuxiliarySheets(
        commentsVisible = commentsVisible && !userSettings.hideComments,
        onDismissComments = { commentsVisible = false },
        onCommentPreview = { commentPreview = it },
        commentsFlow = commentsFlow,
        commentsRepository = commentsRepository,
        videoUrl = videoUrl,
        controller = controller,
        playlistPickerVisible = playlistPickerVisible,
        playlists = playlists,
        playlistActionInFlight = playlistActionInFlight,
        isInWatchLater = isInWatchLater,
        downloadPickerVisible = downloadPickerVisible,
        downloadInFlight = downloadInFlight,
        onDismissDownload = { downloadPickerVisible = false },
        onAction = onAction,
    )
}
