package dev.typetype.android.feature.player

import dev.typetype.android.domain.download.DownloadSelection

sealed interface PlayerAction {
    data object OnToggleLike : PlayerAction
    data object OnToggleDislike : PlayerAction
    data object OnToggleWatchLater : PlayerAction
    data object OnRetry : PlayerAction
    data object OnAdvanceQueue : PlayerAction
    data object OnPlayPreviousVideo : PlayerAction
    data object OnPlayNextVideo : PlayerAction
    data class OnStartOver(val recordingUrl: String) : PlayerAction
    data object OnCancelQueueAutoplay : PlayerAction
    data object OnToggleQueueAutoplayPause : PlayerAction
    data class OnSetPlaybackBrightness(val percent: Int) : PlayerAction
    data class OnSetPreferredCodec(val codec: String) : PlayerAction
    data class OnSetAutoplay(val enabled: Boolean) : PlayerAction
    data class OnSetShortsAutoAdvance(val enabled: Boolean) : PlayerAction
    data class OnDownload(val selection: DownloadSelection) : PlayerAction
    data object OnOpenPlaylistPicker : PlayerAction
    data object OnDismissPlaylistPicker : PlayerAction
    data class OnAddToPlaylist(val playlistId: String) : PlayerAction
    data class OnCreatePlaylistAndAdd(val name: String) : PlayerAction
    data class OnSaveProgress(val videoUrl: String, val positionMillis: Long) : PlayerAction
}
