package dev.typetype.android.feature.player

import androidx.annotation.StringRes

sealed interface PlayerEvent {
    data object Liked : PlayerEvent
    data object Unliked : PlayerEvent
    data object Disliked : PlayerEvent
    data object Undisliked : PlayerEvent
    data class WatchLaterAdded(val title: String) : PlayerEvent
    data object WatchLaterRemoved : PlayerEvent
    data class AddedToPlaylist(val playlistName: String) : PlayerEvent
    data class DownloadQueued(val cached: Boolean) : PlayerEvent
    data class DownloadEnqueued(val fileName: String) : PlayerEvent
    data object DownloadFailed : PlayerEvent
    data object ActionFailed : PlayerEvent
    data class Tv(@param:StringRes val text: Int, val name: String? = null) : PlayerEvent
}
