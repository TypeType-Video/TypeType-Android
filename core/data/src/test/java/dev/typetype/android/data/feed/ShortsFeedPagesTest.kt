package dev.typetype.android.data.feed

import dev.typetype.android.data.network.RetrofitFactory
import dev.typetype.android.data.network.TypeTypeApi
import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.ShortsContinuation
import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.ShortsPage
import dev.typetype.android.domain.feed.ShortsRequest
import dev.typetype.android.domain.feed.Video
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ShortsFeedPagesTest {
    private lateinit var server: MockWebServer
    private lateinit var api: TypeTypeApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = RetrofitFactory(
            sessionClient = OkHttpClient(),
            json = Json { ignoreUnknownKeys = true },
        ).create(server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun theNextShortsAreAskedWithWhatWasWatched() = runBlocking {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody("""{"items":[],"hasMore":true,"preparing":true,"kept":false}"""))
        val request = ShortsRequest(limit = 6, played = listOf(ShortPlayed("u", "t", "c", 20.0, 1.5, notInterested = true)), pending = listOf("v"))

        val next = loadNextShorts(api, request)

        val sent = server.takeRequest()
        assertEquals("/recommendations/shorts/next", sent.path)
        assertEquals(
            """{"limit":6,"played":[{"url":"u","title":"t","channelUrl":"c","duration":20.0,"watched":1.5,"notInterested":true}],"earlier":[],"pending":["v"]}""",
            sent.body.readUtf8(),
        )
        assertEquals(ShortsNext(emptyList(), hasMore = true, preparing = true, kept = false), next)
    }

    @Test
    fun anOlderServerHasNoNextShorts() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404))
        assertNull(loadNextShorts(api, ShortsRequest(limit = 6)))
    }

    @Test
    fun recommendationsUseTheDedicatedEndpointAndOpaqueCursor() = runBlocking {
        server.enqueue(pageResponse("items", nextField = "\"next/token\"", hasMore = true))

        val page = loadRecommendationShorts(api, "current/token", service = 2, limit = 24)

        val request = server.takeRequest().requestUrl
        assertEquals("/recommendations/shorts", request?.encodedPath)
        assertEquals("2", request?.queryParameter("service"))
        assertEquals("24", request?.queryParameter("limit"))
        assertEquals("auto", request?.queryParameter("intent"))
        assertEquals("current/token", request?.queryParameter("cursor"))
        assertEquals(ShortsContinuation.Recommendations("next/token"), page.continuation)
    }

    @Test
    fun subscriptionFallbackUsesNumericPagesAndBlending() = runBlocking {
        server.enqueue(pageResponse("videos", nextField = "\"3\""))

        val page = loadSubscriptionShorts(api, page = 2, service = 1, limit = 30)

        val request = server.takeRequest().requestUrl
        assertEquals("/subscriptions/shorts", request?.encodedPath)
        assertEquals("2", request?.queryParameter("page"))
        assertEquals("true", request?.queryParameter("blended"))
        assertEquals(ShortsContinuation.Subscriptions(3), page.continuation)
    }

    @Test
    fun guestDiscoveryUsesTheStandardSearchContract() = runBlocking {
        server.enqueue(searchResponse(nextPage = "opaque-next"))

        val page = loadDiscoveryShorts(api, nextPage = null, service = 0)

        val request = server.takeRequest().requestUrl
        assertEquals("/search", request?.encodedPath)
        assertEquals("shorts", request?.queryParameter("q"))
        assertEquals(2, page.videos.size)
        assertEquals(ShortsContinuation.Discovery("opaque-next"), page.continuation)
    }

    @Test
    fun discoveryKeepsCandidatesBeyondTheRequestedShortLimit() = runBlocking {
        server.enqueue(
            searchResponse(
                nextPage = "next",
                videos = listOf(videoJson("long", 600, false), videoJson("short", 30, true)),
            ),
        )

        val page = loadDiscoveryShorts(api, nextPage = null, service = 0)

        assertEquals(listOf("long", "short"), page.videos.map(Video::id))
    }

    @Test
    fun normalizationFiltersDeduplicatesAndInterleavesChannels() {
        val videos = listOf(
            video("a1", "channel-a", 15),
            video("a2", "channel-a", 30),
            video("b1", "channel-b", 45),
            video("long", "channel-c", 181),
            video("a1", "channel-a", 15),
        )

        val normalized = videos.normalizedShorts()

        assertEquals(listOf("a1", "b1", "a2"), normalized.map(Video::id))
    }

    @Test
    fun normalizationDeduplicatesEquivalentYoutubeUrls() {
        val videos = listOf(
            video("first", "channel-a", 15).copy(
                url = "https://youtube.com/shorts/abcdefghijk",
            ),
            video("second", "channel-b", 15).copy(
                url = "https://www.youtube.com/watch?v=abcdefghijk",
            ),
        )

        assertEquals(listOf("first"), videos.normalizedShorts().map(Video::id))
    }

    @Test
    fun pageLimitIsAppliedAfterShortClassification() {
        val page = ShortsPage(
            videos = listOf(
                video("long", "channel-a", 600),
                video("first", "channel-b", 30),
                video("second", "channel-c", 45),
            ),
            continuation = null,
        )

        assertEquals(listOf("first"), page.normalized(limit = 1).videos.map(Video::id))
    }

    @Test
    fun exhaustedSubscriptionPageHasNoContinuation() = runBlocking {
        server.enqueue(pageResponse("videos", nextField = "null"))

        val page = loadSubscriptionShorts(api, page = 0, service = 0, limit = 30)

        assertNull(page.continuation)
    }

    private fun pageResponse(
        collection: String,
        nextField: String,
        hasMore: Boolean = false,
    ) = jsonResponse(
        """{"$collection":[$VIDEO],"nextCursor":$nextField,"nextpage":$nextField,"hasMore":$hasMore}""",
    )

    private fun searchResponse(
        nextPage: String,
        videos: List<String> = listOf(VIDEO, VIDEO),
    ) = jsonResponse(
        """{"items":[${videos.joinToString()}],"channels":[],"playlists":[],"nextpage":"$nextPage"}""",
    )

    private fun videoJson(id: String, duration: Long, short: Boolean) = """
        {
          "id":"$id","title":"$id","url":"https://video/$id",
          "thumbnailUrl":"thumb","uploaderName":"Channel",
          "uploaderUrl":"channel","uploaderAvatarUrl":"avatar",
          "duration":$duration,"viewCount":7,"uploadDate":"","uploaded":1,
          "streamType":"VIDEO_STREAM","isShortFormContent":$short,
          "uploaderVerified":false
        }
    """.trimIndent()

    private fun jsonResponse(body: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun video(id: String, channel: String, duration: Long) = Video(
        id = id,
        url = "https://video/$id",
        title = id,
        thumbnailUrl = "thumb",
        uploaderName = channel,
        uploaderUrl = channel,
        uploaderAvatarUrl = "avatar",
        uploaderVerified = false,
        durationSeconds = duration,
        isLive = false,
        viewCount = 1,
        uploadedAtMillis = 1,
        isShortFormContent = false,
        shortDescription = null,
    )

    private companion object {
        val VIDEO = """
            {
              "id":"short","title":"Short","url":"https://video/short",
              "thumbnailUrl":"thumb","uploaderName":"Channel",
              "uploaderUrl":"channel","uploaderAvatarUrl":"avatar",
              "duration":42,"viewCount":7,"uploadDate":"","uploaded":1,
              "streamType":"VIDEO_STREAM","isShortFormContent":true,
              "uploaderVerified":false
            }
        """.trimIndent()
    }
}
