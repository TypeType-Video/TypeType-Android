package dev.typetype.android.feature.search

import android.content.ContextWrapper
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.domain.twitch.TwitchChannel
import dev.typetype.android.domain.twitch.TwitchPage
import dev.typetype.android.domain.twitch.TwitchRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TwitchSearchViewModelTest {
    private val twitch = SearchedTwitch()
    private val viewModel = TwitchSearchViewModel(twitch, UserErrorMapper(ContextWrapper(null)))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aTabAsksTheServerOnlyOnceItIsOpened() {
        viewModel.search(" zer ")
        assertEquals(listOf("channels zer null"), twitch.asked)

        viewModel.select(TwitchSearchKind.Categories)
        viewModel.select(TwitchSearchKind.Channels)
        viewModel.select(TwitchSearchKind.Categories)

        assertEquals(listOf("channels zer null", "categories zer null"), twitch.asked)
        assertEquals("chess", viewModel.state.value.page.categories.first().slug)
    }

    @Test
    fun theSameWordsAreNotSearchedTwiceAndNewOnesKeepTheTab() {
        viewModel.search("zer")
        viewModel.select(TwitchSearchKind.Lives)
        viewModel.search("zer")
        viewModel.search("chess")

        assertEquals(listOf("channels zer null", "lives zer null", "lives chess null"), twitch.asked)
        assertEquals(TwitchSearchKind.Lives, viewModel.state.value.kind)
    }

    @Test
    fun theNextPageAddsWhatIsNewAndARepeatedPageEndsTheList() {
        viewModel.search("zer")
        viewModel.loadMore()
        assertEquals(listOf("one", "two"), viewModel.state.value.page.channels.map { it.login })
        assertEquals("next", viewModel.state.value.page.cursor)

        viewModel.loadMore()

        assertEquals(2, viewModel.state.value.page.channels.size)
        assertNull(viewModel.state.value.page.cursor)
    }

    @Test
    fun aFailedNextPageKeepsWhatIsShownAndCanBeAskedAgain() {
        viewModel.search("zer")
        twitch.fails = true
        viewModel.loadMore()
        assertTrue(viewModel.state.value.page.loadMoreError)
        assertEquals(1, viewModel.state.value.page.channels.size)

        twitch.fails = false
        viewModel.loadMore()

        assertFalse(viewModel.state.value.page.loadMoreError)
        assertEquals(2, viewModel.state.value.page.channels.size)
    }

    private class SearchedTwitch : TwitchRepository by unused() {
        val asked = mutableListOf<String>()
        var fails = false

        override suspend fun searchChannels(query: String, cursor: String?): Result<TwitchPage<TwitchChannel>> {
            asked += "channels $query $cursor"
            if (fails) return Result.failure(IllegalStateException())
            val logins = if (cursor == null) listOf("one", "one") else listOf("one", "two")
            return Result.success(TwitchPage(logins.map { TwitchChannel(it, it, null, "", null, 0, live = null) }, "next"))
        }

        override suspend fun searchLives(query: String, cursor: String?): Result<TwitchPage<Video>> {
            asked += "lives $query $cursor"
            return Result.success(TwitchPage(emptyList(), null))
        }

        override suspend fun searchCategories(query: String, cursor: String?): Result<TwitchPage<TwitchCategory>> {
            asked += "categories $query $cursor"
            return Result.success(TwitchPage(listOf(TwitchCategory("2", "Chess", "chess-1983", null, null), TwitchCategory("1", "Chess", "chess", null, 12)), null))
        }
    }
}

private fun unused(): TwitchRepository = Proxy.newProxyInstance(
    TwitchRepository::class.java.classLoader,
    arrayOf(TwitchRepository::class.java),
) { _, method, _ -> error("${method.name} is not part of a search") } as TwitchRepository
