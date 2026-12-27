package dev.typetype.android

import dev.typetype.android.domain.navigation.LinkResolver
import dev.typetype.android.domain.navigation.LinkTarget
import dev.typetype.android.domain.search.SearchRepository
import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.server.ServerRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkNavigatorTest {
    private fun navigator(twitch: Boolean) = LinkNavigator(
        LinkResolver(fake<SearchRepository> { error(it) }),
        fake<ServerRepository> { flowOf(Server("1", "https://my.instance.example/api/", "Mine", 0, twitchEnabled = twitch)) },
    )

    private fun tapped(link: String, twitch: Boolean = true) = runBlocking {
        navigator(twitch).run {
            openTapped(link)
            destinations.first()
        }
    }

    @Test
    fun `a supported link stays inside`() {
        val video = LinkDestination.Inside(LinkTarget.Video("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(video, tapped("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(video, tapped("https://my.instance.example/watch?v=dQw4w9WgXcQ"))
        assertEquals(LinkDestination.Inside(LinkTarget.Channel("https://www.twitch.tv/somechannel")), tapped("https://www.twitch.tv/somechannel"))
    }

    @Test
    fun `other links ask before leaving, without the YouTube redirect`() {
        assertEquals(LinkDestination.Outside("https://example.com/a", asked = true), tapped("https://example.com/a"))
        assertEquals(
            LinkDestination.Outside("https://example.com/a", asked = true),
            tapped("https://www.youtube.com/redirect?q=https%3A%2F%2Fexample.com%2Fa"),
        )
    }

    @Test
    fun `a Twitch link leaves the app when the instance has no Twitch`() {
        val link = "https://www.twitch.tv/somechannel"
        assertEquals(LinkDestination.Outside(link, asked = true), tapped(link, twitch = false))
    }

    @Test
    fun `an unknown page sent by another app goes back out without a question`() {
        val link = "https://www.twitch.tv/activate/code"
        val destination = runBlocking { navigator(twitch = true).run { openReceived(link); destinations.first() } }
        assertEquals(LinkDestination.Outside(link, asked = false), destination)
    }

    private inline fun <reified T> fake(crossinline answer: (String) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ -> answer(method.name) } as T
}
