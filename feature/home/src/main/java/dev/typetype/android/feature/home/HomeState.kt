package dev.typetype.android.feature.home

import dev.typetype.android.domain.feed.HomeRecommendationsPage
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.preferences.HomeLayout
import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.services.PluginService

enum class HomeFeedKind { Recommended, Trending }

data class HomeState(
    val currentServer: Server? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val feedKind: HomeFeedKind = HomeFeedKind.Recommended,
    val videos: List<Video> = emptyList(),
    val continueWatching: List<HistoryItem> = emptyList(),
    val hideHomeRecommendations: Boolean = false,
    val hideContinueWatching: Boolean = false,
    val nextCursor: String? = null,
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
    val loadMoreError: Boolean = false,
    val defaultService: Int = 0,
    val recommender: HomeRecommenderState = HomeRecommenderState(),
    val layout: HomeLayout = HomeLayout.Rows,
    val pluginServices: List<PluginService> = emptyList(),
)

/** The recommender has built shelves for this account; without them the home is a plain feed. */
internal val HomeState.showsShelves: Boolean
    get() = !hideHomeRecommendations && recommender.personalized && feedKind == HomeFeedKind.Recommended

internal fun HomeState.showing(page: HomeRecommendationsPage): HomeState = copy(
    isLoading = false,
    feedKind = HomeFeedKind.Recommended,
    videos = page.videos.distinctBy { video -> video.url },
    nextCursor = page.nextCursor,
    recommender = recommender.copy(rows = page.rows, algorithm = page.algorithm, preparing = false),
)

/** The page already on screen stays there until the new one is ready. */
internal fun HomeState.awaitingPreparedPage(): HomeState = copy(
    isLoading = false,
    feedKind = HomeFeedKind.Recommended,
    recommender = recommender.copy(preparing = true),
)

internal fun HomeState.withoutFeed(): HomeState = copy(
    videos = emptyList(),
    nextCursor = null,
    recommender = recommender.copy(rows = emptyList(), algorithm = null, preparing = false),
)
