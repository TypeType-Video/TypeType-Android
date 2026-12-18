package dev.typetype.android.feature.player

import dev.typetype.android.domain.actions.VideoReactions
import dev.typetype.android.domain.library.LibraryRepository
import dev.typetype.android.domain.stream.Stream
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class PlayerLibraryActions @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val reactions: VideoReactions,
) {
    suspend fun addToPlaylist(playlistId: String, videoUrl: String, stream: Stream): Result<Unit> =
        libraryRepository.addVideoToPlaylist(
            playlistId = playlistId,
            videoUrl = videoUrl,
            title = stream.title,
            thumbnail = stream.thumbnailUrl,
            duration = stream.durationSeconds,
            channelName = stream.uploaderName,
            channelUrl = stream.uploaderUrl,
            channelAvatarUrl = stream.uploaderAvatarUrl,
            viewCount = stream.viewCount,
        )

    suspend fun createPlaylistAndAdd(name: String, videoUrl: String, stream: Stream): Result<Unit> =
        libraryRepository.createPlaylist(name).mapCatching { playlistId ->
            addToPlaylist(playlistId, videoUrl, stream).getOrThrow()
        }

    fun observeIsDisliked(videoUrl: String): Flow<Boolean> = reactions.observeIsDisliked(videoUrl)

    suspend fun toggleLike(videoUrl: String, stream: Stream?, isLiked: Boolean): Result<PlayerEvent> =
        if (isLiked) {
            libraryRepository.removeFavorite(videoUrl).map { PlayerEvent.Unliked }
        } else {
            libraryRepository.addFavorite(
                videoUrl = videoUrl,
                title = stream?.title.orEmpty(),
                thumbnail = stream?.thumbnailUrl.orEmpty(),
                duration = stream?.durationSeconds ?: 0L,
                channelName = stream?.uploaderName.orEmpty(),
                channelUrl = stream?.uploaderUrl.orEmpty(),
                channelAvatarUrl = stream?.uploaderAvatarUrl.orEmpty(),
                viewCount = stream?.viewCount ?: 0L,
            ).map { PlayerEvent.Liked }
        }

    suspend fun toggleDislike(videoUrl: String, isLiked: Boolean, isDisliked: Boolean): Result<PlayerEvent> =
        if (isDisliked) {
            reactions.removeDislike(videoUrl).map { PlayerEvent.Undisliked }
        } else {
            reactions.dislike(videoUrl, videoUrl.takeIf { isLiked }).map { PlayerEvent.Disliked }
        }

    suspend fun toggleWatchLater(videoUrl: String, stream: Stream, isInWatchLater: Boolean): Result<Unit> =
        if (isInWatchLater) {
            libraryRepository.removeWatchLater(videoUrl)
        } else {
            libraryRepository.addWatchLater(
                url = videoUrl,
                title = stream.title,
                thumbnail = stream.thumbnailUrl,
                duration = stream.durationSeconds,
                channelName = stream.uploaderName,
                channelUrl = stream.uploaderUrl,
                channelAvatarUrl = stream.uploaderAvatarUrl,
                viewCount = stream.viewCount,
            )
        }
}
