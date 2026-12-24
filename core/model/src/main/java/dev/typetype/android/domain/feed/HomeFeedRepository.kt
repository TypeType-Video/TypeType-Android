package dev.typetype.android.domain.feed

import dev.typetype.android.domain.subscriptions.SubscriptionFeedSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SubscriptionsPage(
    val videos: List<Video>,
    val nextCursor: String?,
    val generation: Long,
    val generatedAtMillis: Long,
    val refreshing: Boolean,
) {
    val hasMore: Boolean
        get() = nextCursor != null
}

data class HomeRecommendationsPage(
    val videos: List<Video>,
    val nextCursor: String?,
    val rows: List<HomeRecommendationRow> = emptyList(),
    val algorithm: String? = null,
    val preparing: Boolean = false,
)

data class HomeRecommendationRow(
    val id: String,
    val title: String,
    val reason: String,
    val reasonRef: String?,
    val videoUrls: List<String>,
)

sealed interface ShortsContinuation {
    data class Recommendations(val cursor: String) : ShortsContinuation
    data class Subscriptions(val page: Int) : ShortsContinuation
    data class Discovery(val nextPage: String) : ShortsContinuation
}

data class ShortsPage(
    val videos: List<Video>,
    val continuation: ShortsContinuation?,
)

private val NoFeedWait = MutableStateFlow<FeedWait?>(null)

interface HomeFeedRepository {
    /** Set while the subscription feed is asked for and the server is still building it. */
    val subscriptionsWait: StateFlow<FeedWait?> get() = NoFeedWait

    suspend fun loadCachedHomeFeed(): List<Video>
    suspend fun loadCachedSubscriptionsFeed(): List<Video>
    suspend fun cacheHomeFeed(videos: List<Video>, append: Boolean)

    /** The ranking the home last showed, empty when it last showed recommendations: the two are not drawn alike. */
    suspend fun loadCachedHomeTrending(): List<Video> = emptyList()
    suspend fun cacheHomeTrending(videos: List<Video>) = Unit
    suspend fun cacheSubscriptionsFeed(videos: List<Video>, append: Boolean)
    suspend fun loadHomeRecommendations(
        cursor: String? = null,
        limit: Int = 20,
        service: Int = 0,
    ): Result<HomeRecommendationsPage>
    suspend fun loadTrending(service: Int): Result<List<Video>>
    suspend fun loadSubscriptionsFeed(
        cursor: String? = null,
        limit: Int = 30,
        expectedGeneration: Long? = null,
        selection: SubscriptionFeedSelection = SubscriptionFeedSelection.All,
    ): Result<SubscriptionsPage>
    suspend fun loadShorts(
        continuation: ShortsContinuation? = null,
        service: Int = 0,
        limit: Int = 30,
    ): Result<ShortsPage>
}
