package dev.typetype.android.feature.home

import dev.typetype.android.core.ui.error.UserErrorDetails
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.feed.HomeRecommendationRow
import dev.typetype.android.domain.feed.HomeRecommendationsPage
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.ShortsRequest
import dev.typetype.android.domain.feed.SubscriptionsPage
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.VideoMeta
import dev.typetype.android.domain.library.VideoMetaRepository
import dev.typetype.android.domain.subscriptions.SubscriptionFeedSelection
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeFeedLoaderTest {
    private val repository = FakeFeedRepository()
    private val state = MutableStateFlow(HomeState())

    private fun TestScope.loader() = HomeFeedLoader(
        scope = this,
        state = state,
        feedRepository = repository,
        videoMetaRepository = NoVideoMeta,
        errorDetails = { UserErrorDetails("failed", null) },
    )

    private val shown get() = state.value.videos.map { it.url }

    @Test
    fun `stand-in videos stay hidden until the account page is ready`() = runTest {
        repository.answers = listOf(page("random", preparing = true), page("random", preparing = true), page("mine"))
        loader().refresh()
        runCurrent()

        assertEquals(emptyList<String>(), shown)
        assertTrue(state.value.recommender.preparing)
        assertFalse(state.value.isLoading)
        assertEquals(emptyList<List<String>>(), repository.cached)

        advanceUntilIdle()
        assertEquals(listOf("mine"), shown)
        assertFalse(state.value.recommender.preparing)
        assertTrue(state.value.recommender.personalized)
        assertEquals(listOf(listOf("mine")), repository.cached)
    }

    @Test
    fun `the last page stays on screen while a new one is built`() = runTest {
        repository.stored = listOf(video("last visit"))
        repository.answers = listOf(page("random", preparing = true), page("mine"))
        loader().refresh()
        runCurrent()
        assertEquals(listOf("last visit"), shown)

        advanceTimeBy(PREPARING_RETRY_MS + 1)
        assertEquals(listOf("mine"), shown)
    }

    @Test
    fun `a ranking from the last visit comes back as a ranking`() = runTest {
        repository.storedRanking = listOf(video("first place"))
        repository.answers = listOf(page("random", preparing = true), page("mine"))
        loader().refresh()
        runCurrent()
        assertEquals(listOf("first place"), shown)
        assertEquals(HomeFeedKind.Trending, state.value.feedKind)

        advanceTimeBy(PREPARING_RETRY_MS + 1)
        assertEquals(listOf("mine"), shown)
        assertEquals(HomeFeedKind.Recommended, state.value.feedKind)
    }

    @Test
    fun `stand-in videos are shown when the page never comes`() = runTest {
        repository.answers = listOf(page("random", preparing = true))
        loader().refresh()
        advanceUntilIdle()

        assertEquals(listOf("random"), shown)
        assertFalse(state.value.recommender.preparing)
        assertEquals(1 + PREPARING_MAX_RETRIES, repository.asked)
        assertEquals(emptyList<List<String>>(), repository.cached)
    }

    @Test
    fun `another instance never keeps the videos of the last one`() = runTest {
        repository.answers = listOf(page("first instance"), page("random", preparing = true))
        val loader = loader()
        loader.refresh()
        advanceUntilIdle()
        loader.restart()
        runCurrent()

        assertEquals(emptyList<String>(), shown)
        assertEquals(emptyList<HomeRecommendationRow>(), state.value.recommender.rows)
        assertTrue(state.value.recommender.preparing)
    }

    @Test
    fun `a failed refresh no longer says the page is being built`() = runTest {
        repository.answers = listOf(page("random", preparing = true), null)
        val loader = loader()
        loader.refresh()
        runCurrent()
        loader.refresh()
        runCurrent()

        assertEquals("failed", state.value.errorMessage)
        assertFalse(state.value.recommender.preparing)
    }

    private fun page(url: String, preparing: Boolean = false) = HomeRecommendationsPage(
        videos = listOf(video(url)),
        nextCursor = null,
        rows = if (preparing) emptyList() else listOf(HomeRecommendationRow("row", "Row", "topic", null, listOf(url))),
        algorithm = if (preparing) null else "signals",
        preparing = preparing,
    )

    private fun video(url: String) = Video(
        id = url,
        url = url,
        title = url,
        thumbnailUrl = "",
        uploaderName = "",
        uploaderUrl = "",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 60,
        isLive = false,
        viewCount = 0,
        uploadedAtMillis = 0,
        isShortFormContent = false,
        shortDescription = null,
    )

    private class FakeFeedRepository : HomeFeedRepository {
        /** One answer per request, the last one again after that; null fails. */
        var answers: List<HomeRecommendationsPage?> = emptyList()
        var stored: List<Video> = emptyList()
        var asked = 0
        val cached = mutableListOf<List<String>>()

        var storedRanking: List<Video> = emptyList()
        override suspend fun loadCachedHomeFeed() = stored
        override suspend fun loadCachedHomeTrending() = storedRanking
        override suspend fun loadCachedSubscriptionsFeed() = emptyList<Video>()
        override suspend fun cacheHomeFeed(videos: List<Video>, append: Boolean) {
            cached += videos.map { it.url }
        }
        override suspend fun cacheSubscriptionsFeed(videos: List<Video>, append: Boolean) = Unit
        override suspend fun loadHomeRecommendations(
            cursor: String?,
            limit: Int,
            service: Int,
        ): Result<HomeRecommendationsPage> {
            val answer = answers[asked.coerceAtMost(answers.lastIndex)]
            asked++
            return answer?.let { Result.success(it) } ?: Result.failure(IOException("offline"))
        }
        override suspend fun loadTrending(service: Int) = Result.failure<List<Video>>(IOException("offline"))
        override suspend fun loadSubscriptionsFeed(
            cursor: String?,
            limit: Int,
            expectedGeneration: Long?,
            selection: SubscriptionFeedSelection,
        ) = Result.failure<SubscriptionsPage>(IOException("unused"))
        override suspend fun nextShorts(request: ShortsRequest) = Result.failure<ShortsNext>(IOException("unused"))
        override suspend fun forgetShortsTaste() = Result.failure<Unit>(IOException("unused"))
    }

    private object NoVideoMeta : VideoMetaRepository {
        override fun observeForUrls(urls: List<String>): Flow<Map<String, VideoMeta>> = emptyFlow()
        override suspend fun put(meta: VideoMeta) = Unit
        override suspend fun putAll(metas: List<VideoMeta>) = Unit
    }
}
