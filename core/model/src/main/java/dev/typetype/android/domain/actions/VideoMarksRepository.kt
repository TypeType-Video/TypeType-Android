package dev.typetype.android.domain.actions

import kotlinx.coroutines.flow.Flow

/** A list a video can be taken out of without touching the history or the recommendations. */
enum class HiddenPlace { Continue, Subscriptions }

/** What the account thinks of videos. Nothing of it ever reaches the provider. Addresses are canonical. */
data class VideoMarks(
    val disliked: Set<String> = emptySet(),
    val hidden: Map<HiddenPlace, Set<String>> = emptyMap(),
) {
    fun hiddenFrom(place: HiddenPlace): Set<String> = hidden[place].orEmpty()
}

interface VideoMarksRepository {
    fun observe(): Flow<VideoMarks>

    suspend fun refresh(): Result<Unit>

    suspend fun setDisliked(videoUrl: String, disliked: Boolean): Result<Unit>

    suspend fun setHidden(videoUrl: String, place: HiddenPlace, hidden: Boolean): Result<Unit>
}
