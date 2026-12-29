package dev.typetype.android.feature.home

import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.core.ui.error.UserErrorDetails
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.feed.HomeRecommendationsPage
import dev.typetype.android.domain.library.VideoMetaRepository
import dev.typetype.android.domain.library.cacheVideos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val HOME_PAGE_SIZE = 30
internal const val PREPARING_RETRY_MS = 10_000L
internal const val PREPARING_MAX_RETRIES = 6

internal class HomeFeedLoader(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<HomeState>,
    private val feedRepository: HomeFeedRepository,
    private val videoMetaRepository: VideoMetaRepository,
    private val errorDetails: (Throwable) -> UserErrorDetails,
) {
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var preparingJob: Job? = null

    /** Another instance or service: nothing on screen belongs to it. */
    fun restart() {
        state.update { it.withoutFeed() }
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        preparingJob?.cancel()
        state.update {
            it.copy(
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null,
                errorRequestId = null,
                loadMoreError = false,
            )
        }
        loadJob = scope.launch {
            if (state.value.videos.isEmpty()) showLastVisit()
            val recommendations = feedRepository.loadHomeRecommendations(
                limit = HOME_PAGE_SIZE,
                service = state.value.defaultService,
            )
            val page = recommendations.getOrNull()
            if (page != null && page.preparing) {
                waitForPreparedPage(standIn = page)
                return@launch
            }
            if (page != null && (page.videos.isNotEmpty() || page.nextCursor != null)) {
                show(page)
                return@launch
            }
            loadTrendingFallback(recommendations.exceptionOrNull())
        }
    }

    // The last visit comes back in the form it had: a ranking shown as recommendations would redraw itself a second
    // later, when the answer says what it is.
    private suspend fun showLastVisit() {
        val ranking = suspendRunCatching { feedRepository.loadCachedHomeTrending() }.getOrDefault(emptyList())
        if (ranking.isNotEmpty()) {
            state.update { it.copy(videos = ranking, feedKind = HomeFeedKind.Trending) }
            return
        }
        val cached = suspendRunCatching { feedRepository.loadCachedHomeFeed() }.getOrDefault(emptyList())
        if (cached.isNotEmpty()) state.update { it.copy(videos = cached) }
    }

    private suspend fun show(page: HomeRecommendationsPage) {
        state.update { it.showing(page) }
        videoMetaRepository.cacheVideos(page.videos)
        suspendRunCatching { feedRepository.cacheHomeFeed(page.videos, append = false) }
    }

    // While the account's own page is being built, the server sends videos picked without its taste. They are shown, and
    // never cached, only when that page does not come in time.
    private fun waitForPreparedPage(standIn: HomeRecommendationsPage) {
        state.update { it.awaitingPreparedPage() }
        preparingJob?.cancel()
        preparingJob = scope.launch {
            repeat(PREPARING_MAX_RETRIES) {
                delay(PREPARING_RETRY_MS)
                val page = feedRepository.loadHomeRecommendations(
                    limit = HOME_PAGE_SIZE,
                    service = state.value.defaultService,
                ).getOrNull() ?: return@repeat
                if (page.preparing || page.videos.isEmpty()) return@repeat
                show(page)
                return@launch
            }
            when {
                state.value.videos.isNotEmpty() -> state.update {
                    it.copy(recommender = it.recommender.copy(preparing = false))
                }
                standIn.videos.isNotEmpty() -> state.update { it.showing(standIn.copy(preparing = false)) }
                else -> loadTrendingFallback(recommendationsFailure = null)
            }
        }
    }

    private suspend fun loadTrendingFallback(recommendationsFailure: Throwable?) {
        feedRepository.loadTrending(state.value.defaultService).fold(
            onSuccess = { videos ->
                state.update {
                    it.copy(
                        isLoading = false,
                        feedKind = HomeFeedKind.Trending,
                        videos = videos.distinctBy { video -> video.url },
                        nextCursor = null,
                        recommender = it.recommender.copy(preparing = false),
                    )
                }
                videoMetaRepository.cacheVideos(videos)
                suspendRunCatching { feedRepository.cacheHomeTrending(videos) }
            },
            onFailure = { trendingFailure ->
                val failure = recommendationsFailure ?: trendingFailure
                val details = errorDetails(failure)
                state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = details.message,
                        errorRequestId = details.requestId,
                        recommender = it.recommender.copy(preparing = false),
                    )
                }
            },
        )
    }

    fun loadMore() {
        val current = state.value
        val cursor = current.nextCursor ?: return
        if (current.isLoading || current.isLoadingMore || current.feedKind != HomeFeedKind.Recommended) return
        loadMoreJob?.cancel()
        loadMoreJob = scope.launch {
            state.update { it.copy(isLoadingMore = true, loadMoreError = false) }
            feedRepository.loadHomeRecommendations(
                cursor = cursor,
                limit = HOME_PAGE_SIZE,
                service = current.defaultService,
            ).fold(
                onSuccess = { page ->
                    state.update {
                        it.copy(
                            isLoadingMore = false,
                            videos = (it.videos + page.videos).distinctBy { video -> video.url },
                            nextCursor = page.nextCursor,
                            recommender = it.recommender.copy(rows = mergeRows(it.recommender.rows, page.rows)),
                        )
                    }
                    videoMetaRepository.cacheVideos(page.videos)
                    suspendRunCatching { feedRepository.cacheHomeFeed(page.videos, append = true) }
                },
                onFailure = {
                    state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
                },
            )
        }
    }
}
