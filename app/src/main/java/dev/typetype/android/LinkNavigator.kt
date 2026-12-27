package dev.typetype.android

import dev.typetype.android.domain.navigation.LinkResolver
import dev.typetype.android.domain.navigation.LinkTarget
import dev.typetype.android.domain.navigation.PastedLinks
import dev.typetype.android.domain.navigation.needsTwitch
import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.server.ServerRepository
import java.net.URI
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface LinkDestination {
    data class Inside(val target: LinkTarget) : LinkDestination

    /** [asked] is false for a link another app sent: the viewer is already outside TypeType. */
    data class Outside(val link: String, val asked: Boolean) : LinkDestination
}

class LinkNavigator @Inject constructor(
    private val resolver: LinkResolver,
    private val serverRepository: ServerRepository,
) {
    private val channel = Channel<LinkDestination>(Channel.BUFFERED)
    val destinations = channel.receiveAsFlow()

    suspend fun openTapped(link: String) {
        val server = serverRepository.observeCurrentServer().first()
        go(resolver.resolve(link, server::hosts), server, link, asked = true)
    }

    suspend fun openReceived(link: String) =
        go(resolver.resolve(link), serverRepository.observeCurrentServer().first(), link, asked = false)

    suspend fun open(target: LinkTarget) = channel.send(LinkDestination.Inside(target))

    private suspend fun go(target: LinkTarget?, server: Server?, link: String, asked: Boolean) {
        val inside = target?.takeIf { !it.needsTwitch || server?.twitchEnabled == true }
        channel.send(
            if (inside != null) LinkDestination.Inside(inside) else LinkDestination.Outside(PastedLinks.withoutRedirect(link), asked),
        )
    }
}

internal fun Server?.hosts(host: String): Boolean =
    host == "typetype.video" || host.endsWith(".typetype.video") ||
        host == runCatching { URI(this?.baseUrl.orEmpty()).host }.getOrNull()
