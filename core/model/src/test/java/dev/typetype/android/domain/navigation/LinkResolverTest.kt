package dev.typetype.android.domain.navigation

import dev.typetype.android.domain.search.SearchFilters
import dev.typetype.android.domain.search.SearchPage
import dev.typetype.android.domain.search.SearchRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkResolverTest {
    private class ShortLinks(private val target: Result<String>) : SearchRepository {
        override suspend fun search(
            query: String,
            service: Int,
            nextPage: String?,
            contentFilter: String?,
            filters: List<String>,
        ): Result<SearchPage> = error("unused")

        override suspend fun filters(service: Int, contentFilter: String?): Result<SearchFilters> = error("unused")

        override suspend fun suggestions(query: String, service: Int): Result<List<String>> = error("unused")

        override suspend fun followShortLink(code: String): Result<String> = target
    }

    private fun resolve(text: String, target: Result<String>) = runBlocking { LinkResolver(ShortLinks(target)).resolve(text) }

    @Test
    fun aShortLinkOpensThePageTheServerFinds() {
        assertEquals(
            LinkTarget.Channel("https://space.bilibili.com/546195"),
            resolve("https://b23.tv/AbC123x", Result.success("https://space.bilibili.com/546195")),
        )
        assertNull(resolve("https://b23.tv/AbC123x", Result.failure(IllegalStateException())))
        assertNull(resolve("https://b23.tv/AbC123x", Result.success("https://b23.tv/Other12")))
    }

    @Test
    fun otherLinksNeverAskTheServer() {
        assertEquals(
            LinkTarget.Video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            resolve("https://youtu.be/dQw4w9WgXcQ", Result.failure(IllegalStateException())),
        )
    }
}
