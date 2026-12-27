package dev.typetype.android.data.feed

import dev.typetype.android.domain.subscriptions.SubscriptionFeedSelection
import java.util.Locale
import java.util.TimeZone
import dev.typetype.android.domain.feed.HomeRecommendationRow
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.network.TypeTypeApi
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.toDomainVideos
import dev.typetype.android.data.network.requireSuccessfulResponse
import dev.typetype.android.domain.feed.FeedWait
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.feed.HomeRecommendationsPage
import dev.typetype.android.domain.feed.SubscriptionsPage
import dev.typetype.android.domain.feed.ShortsContinuation
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.ShortsPage
import dev.typetype.android.domain.feed.ShortsRequest
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.server.ServerCapabilitiesRepository
import dev.typetype.android.domain.server.ServerRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@Singleton
class HomeFeedRepositoryImpl @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
    private val serverRepository: ServerRepository,
    private val serverCapabilitiesRepository: ServerCapabilitiesRepository,
    private val feedVideoDao: FeedVideoDao,
    private val subscriptionFeedDiagnostics: SubscriptionFeedDiagnostics,
) : HomeFeedRepository {
    private val subscriptionFeedClient = SubscriptionFeedClient()
    private val _subscriptionsWait = MutableStateFlow<FeedWait?>(null)
    override val subscriptionsWait = _subscriptionsWait.asStateFlow()

    override suspend fun loadCachedHomeFeed(): List<Video> = loadCachedFeed(HOME_FEED_KEY)

    override suspend fun loadCachedSubscriptionsFeed(): List<Video> =
        loadCachedFeed(SUBSCRIPTIONS_FEED_KEY)

    override suspend fun cacheHomeFeed(videos: List<Video>, append: Boolean) {
        cacheFeed(HOME_FEED_KEY, videos, append)
        if (!append) cacheFeed(HOME_TRENDING_FEED_KEY, emptyList(), append = false)
    }

    override suspend fun loadCachedHomeTrending(): List<Video> = loadCachedFeed(HOME_TRENDING_FEED_KEY)

    override suspend fun cacheHomeTrending(videos: List<Video>) {
        cacheFeed(HOME_TRENDING_FEED_KEY, videos, append = false)
        cacheFeed(HOME_FEED_KEY, emptyList(), append = false)
    }

    override suspend fun cacheSubscriptionsFeed(videos: List<Video>, append: Boolean) {
        try {
            cacheFeed(SUBSCRIPTIONS_FEED_KEY, videos, append)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            subscriptionFeedDiagnostics.recordPersistenceFailure()
            throw failure
        }
    }

    override suspend fun loadHomeRecommendations(
        cursor: String?,
        limit: Int,
        service: Int,
    ): Result<HomeRecommendationsPage> = feedResult {
        val scope = activeAccountScope.require()
        val server = if (scope.accountId.startsWith(GUEST_ACCOUNT_PREFIX)) {
            null
        } else {
            serverForRecommendationRequest(scope, refresh = cursor == null)
        }
        activeAccountScope.verify(scope)
        if (!scope.canUseRecommendations(server)) {
            return@feedResult HomeRecommendationsPage(emptyList(), null)
        }
        val api = apiHolder.require(scope)
        val response = withContext(Dispatchers.IO) {
            api.homeRecommendations(
                service = service,
                intent = "auto",
                cursor = cursor,
                limit = limit,
                locale = Locale.getDefault().toLanguageTag(),
                timezone = TimeZone.getDefault().id,
            )
        }
        response.requireSuccessfulResponse()
        val body = response.body() ?: error("Empty recommendations body")
        activeAccountScope.verify(scope)
        HomeRecommendationsPage(
            videos = body.items.toDomainVideos(),
            nextCursor = body.nextCursor?.takeIf { body.hasMore && it.isNotBlank() },
            rows = body.rows.orEmpty().map { row ->
                HomeRecommendationRow(row.id, row.title, row.reason, row.reasonRef, row.videoUrls)
            },
            algorithm = body.algorithm,
            preparing = body.preparing == true,
        )
    }

    override suspend fun loadTrending(service: Int): Result<List<Video>> = feedResult {
        val scope = activeAccountScope.require()
        val api = apiHolder.require(scope)
        val response = withContext(Dispatchers.IO) { api.trending(service) }
        response.requireSuccessfulResponse()
        val body = response.body() ?: error("Empty trending body")
        activeAccountScope.verify(scope)
        body.toDomainVideos()
    }

    override suspend fun loadSubscriptionsFeed(
        cursor: String?,
        limit: Int,
        expectedGeneration: Long?,
        selection: SubscriptionFeedSelection,
    ): Result<SubscriptionsPage> {
        val result = feedResult {
            val scope = activeAccountScope.require()
            val api = apiHolder.require(scope)
            try {
                subscriptionFeedClient.load(
                    api = api,
                    cursor = cursor,
                    limit = limit,
                    expectedGeneration = expectedGeneration,
                    selection = selection,
                    verifyOwner = { activeAccountScope.verify(scope) },
                    onWait = { _subscriptionsWait.value = it },
                )
            } finally {
                _subscriptionsWait.value = null
            }
        }
        result.onSuccess { subscriptionFeedDiagnostics.recordReady() }
        result.onFailure { subscriptionFeedDiagnostics.recordFailure(it, cursor != null) }
        return result
    }

    override suspend fun nextShorts(request: ShortsRequest): Result<ShortsNext> = feedResult {
        val scope = activeAccountScope.require()
        val api = apiHolder.require(scope)
        val next = if (request.continuation == null) loadNextShorts(api, request) else null
        activeAccountScope.verify(scope)
        next ?: sameShortsForEveryone(scope, api, request.continuation).let {
            ShortsNext(it.videos, hasMore = it.continuation != null, continuation = it.continuation)
        }
    }

    override suspend fun forgetShortsTaste(): Result<Unit> = feedResult {
        val scope = activeAccountScope.require()
        apiHolder.require(scope).forgetShortsTaste().requireSuccessfulResponse()
    }

    /** What a server older than the Shorts visits offers. */
    private suspend fun sameShortsForEveryone(scope: AccountScope, api: TypeTypeApi, continuation: ShortsContinuation?): ShortsPage {
        val service = 0
        val limit = OLD_SHORTS_PAGE
        val recommenderServer = if (
            scope.accountId.startsWith(GUEST_ACCOUNT_PREFIX) ||
            continuation is ShortsContinuation.Subscriptions
        ) {
            null
        } else {
            serverForRecommendationRequest(scope, refresh = continuation == null)
        }
        val page = when {
            scope.accountId.startsWith(GUEST_ACCOUNT_PREFIX) -> loadDiscoveryShorts(
                api = api,
                nextPage = (continuation as? ShortsContinuation.Discovery)?.nextPage,
                service = service,
            ).normalized(limit)
            continuation is ShortsContinuation.Subscriptions -> loadSubscriptionShorts(
                api = api,
                page = continuation.page,
                service = service,
                limit = limit,
            ).normalized(limit)
            !scope.canUseRecommendations(recommenderServer) -> loadSubscriptionShorts(
                api = api,
                page = 0,
                service = service,
                limit = limit,
            ).normalized(limit)
            else -> loadRecommendationShorts(
                api = api,
                cursor = (continuation as? ShortsContinuation.Recommendations)?.cursor,
                service = service,
                limit = limit,
            ).normalized(limit)
                .takeUnless { continuation == null && it.videos.isEmpty() }
                ?: loadSubscriptionShorts(
                    api = api,
                    page = 0,
                    service = service,
                    limit = limit,
                ).normalized(limit)
        }
        activeAccountScope.verify(scope)
        return page
    }

    private suspend fun serverForRecommendationRequest(scope: AccountScope, refresh: Boolean): Server {
        val cached = serverRepository.getServer(scope.serverId)
            ?: error("Instance not found")
        return if (refresh) {
            serverCapabilitiesRepository.refresh(scope.serverId).getOrDefault(cached)
        } else {
            cached
        }
    }

    private suspend fun loadCachedFeed(feed: String): List<Video> {
        val scope = activeAccountScope.require()
        val videos = feedVideoDao.get(scope.serverId, scope.accountId, feed).map { it.toDomainVideo() }
        activeAccountScope.verify(scope)
        return videos
    }

    private suspend fun cacheFeed(feed: String, videos: List<Video>, append: Boolean) {
        val scope = activeAccountScope.require()
        val savedAt = System.currentTimeMillis()
        val rows = videos.distinctBy { it.url }.mapIndexed { position, video ->
            video.toFeedEntity(scope, feed, position, savedAt)
        }
        activeAccountScope.verify(scope)
        if (append) {
            feedVideoDao.append(
                scope.serverId,
                scope.accountId,
                feed,
                rows,
                MAX_CACHED_FEED_VIDEOS,
            )
        } else {
            feedVideoDao.replace(
                scope.serverId,
                scope.accountId,
                feed,
                rows.take(MAX_CACHED_FEED_VIDEOS),
            )
        }
    }
}

private suspend fun <T> feedResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Throwable) {
    Result.failure(failure)
}

private const val MAX_CACHED_FEED_VIDEOS = 120
private const val OLD_SHORTS_PAGE = 30
private const val HOME_FEED_KEY = "home"
private const val HOME_TRENDING_FEED_KEY = "home-trending"
private const val SUBSCRIPTIONS_FEED_KEY = "subscriptions"
private const val GUEST_ACCOUNT_PREFIX = "guest:"
