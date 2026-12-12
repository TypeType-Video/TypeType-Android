package dev.typetype.android.feature.player

import dev.typetype.android.domain.library.Playlist
import dev.typetype.android.domain.playback.PlaybackQueueState
import dev.typetype.android.domain.preferences.RECOMMENDED_CODEC_KEY
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.twitch.TwitchUrls
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.feature.player.components.PlayerGestureConfig
import dev.typetype.android.feature.player.components.PlayerThumbs
import dev.typetype.android.feature.player.error.StreamErrorClass

data class PlayerState(
    val isLoading: Boolean = true,
    val stream: Stream? = null,
    val videoUrl: String = "",
    val resumeAtMillis: Long = 0L,
    val initialPlayWhenReady: Boolean = true,
    val playbackBindGeneration: Long = 0L,
    val error: StreamErrorClass? = null,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val isInWatchLater: Boolean = false,
    val gestureConfig: PlayerGestureConfig = PlayerGestureConfig(),
    val playbackBrightnessPercent: Int? = null,
    val autoplayCountdownSeconds: Int = 10,
    val audioOnlyPlaybackDefault: Boolean? = null,
    val preferredCodec: String = RECOMMENDED_CODEC_KEY,
    val commentGifsAnimated: Boolean = false,
    val userSettings: UserSettings = UserSettings(),
    val playlistPickerVisible: Boolean = false,
    val playlists: List<Playlist> = emptyList(),
    val playlistActionInFlight: Boolean = false,
    val downloadInFlight: Boolean = false,
    val playbackQueue: PlaybackQueueState = PlaybackQueueState(),
    val canPlayPreviousVideo: Boolean = false,
    val canPlayNextVideo: Boolean = false,
)

internal fun PlayerState.retryPlayback(): PlayerState =
    copy(
        playbackBindGeneration = playbackBindGeneration + 1L,
        error = null,
    )

internal fun PlayerState.thumbs(onAction: (PlayerAction) -> Unit): PlayerThumbs? =
    if (videoUrl.isBlank() || TwitchUrls.parse(videoUrl) != null) null else PlayerThumbs(
        isLiked = isLiked,
        isDisliked = isDisliked,
        onToggleLike = { onAction(PlayerAction.OnToggleLike) },
        onToggleDislike = { onAction(PlayerAction.OnToggleDislike) },
    )
