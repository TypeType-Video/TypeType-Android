package dev.typetype.android.domain.actions

import dev.typetype.android.domain.library.LibraryRepository
import dev.typetype.android.domain.navigation.canonicalVideoIdentity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The thumb down of a video; the thumb up is the favorites list. The server clears one when the other is set, and
 * the local like has to follow.
 */
class VideoReactions @Inject constructor(
    private val library: LibraryRepository,
    private val marks: VideoMarksRepository,
) {
    fun observeIsDisliked(videoUrl: String): Flow<Boolean> = marks.observe()
        .map { canonicalVideoIdentity(videoUrl) in it.disliked }
        .distinctUntilChanged()

    /** [likedUrl] is the address the video is liked under, null when it is not. */
    suspend fun dislike(videoUrl: String, likedUrl: String?): Result<Unit> =
        marks.setDisliked(videoUrl, disliked = true).mapCatching {
            if (likedUrl != null) library.removeFavorite(likedUrl).getOrThrow()
        }

    suspend fun removeDislike(videoUrl: String): Result<Unit> = marks.setDisliked(videoUrl, disliked = false)
}
