package dev.typetype.android.feature.menu

import androidx.lifecycle.viewModelScope
import dev.typetype.android.R
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.navigation.canonicalVideoIdentity
import kotlinx.coroutines.launch

internal fun VideoMenuHandlerViewModel.toggleLike(video: Video) {
    val likedUrl = likedTargets.value[canonicalVideoIdentity(video.url)]
    viewModelScope.launch {
        if (likedUrl != null) {
            emitResult(libraryRepository.removeFavorite(likedUrl), R.string.snackbar_unliked)
            return@launch
        }
        emitResult(
            libraryRepository.addFavorite(
                videoUrl = video.url,
                title = video.title,
                thumbnail = video.thumbnailUrl,
                duration = video.durationSeconds,
                channelName = video.uploaderName,
                channelUrl = video.uploaderUrl,
                channelAvatarUrl = video.uploaderAvatarUrl,
                viewCount = video.viewCount,
            ),
            R.string.snackbar_liked,
        )
    }
}

internal fun VideoMenuHandlerViewModel.toggleDislike(video: Video) {
    val identity = canonicalVideoIdentity(video.url)
    val disliked = identity in marks.value.disliked
    val likedUrl = likedTargets.value[identity]
    viewModelScope.launch {
        if (disliked) {
            emitResult(reactions.removeDislike(video.url), R.string.snackbar_undisliked)
        } else {
            emitResult(reactions.dislike(video.url, likedUrl), R.string.snackbar_disliked)
        }
    }
}

internal fun VideoMenuHandlerViewModel.hide(video: Video, place: HiddenPlace) {
    viewModelScope.launch {
        videoMarksRepository.setHidden(video.url, place, hidden = true).fold(
            onSuccess = { emitMessage(context.getString(place.hiddenMessage())) { unhide(video, place) } },
            onFailure = { emitFailure(it) },
        )
    }
}

private fun VideoMenuHandlerViewModel.unhide(video: Video, place: HiddenPlace) {
    viewModelScope.launch {
        videoMarksRepository.setHidden(video.url, place, hidden = false).onFailure { emitFailure(it) }
    }
}

private fun HiddenPlace.hiddenMessage(): Int = when (this) {
    HiddenPlace.Continue -> R.string.snackbar_hidden_from_continue
    HiddenPlace.Subscriptions -> R.string.snackbar_hidden_from_subscriptions
}
