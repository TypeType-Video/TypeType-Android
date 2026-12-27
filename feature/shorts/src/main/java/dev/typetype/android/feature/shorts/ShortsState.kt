package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.Video

data class ShortsState(
    val videos: List<Video> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val hidden: Boolean = false,
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
    val loadMoreError: Boolean = false,
    val refused: Set<String> = emptySet(),
    // Kept beside the videos: a new list would start the count of what is watched again.
    val channels: Map<String, ShortsChannel> = emptyMap(),
)

sealed interface ShortsAction {
    data object Refresh : ShortsAction
    data object LoadMore : ShortsAction
    data class Left(val played: ShortPlayed) : ShortsAction
    data class ToggleRefused(val url: String) : ShortsAction

    /** The visit may end here. */
    data object Part : ShortsAction
}
