package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import dev.typetype.android.core.ui.components.ExternalLinkDialog
import dev.typetype.android.core.ui.links.LinkOpener
import dev.typetype.android.core.ui.links.openOutside
import dev.typetype.android.core.ui.navigation.PublicPlaylistRoute
import dev.typetype.android.core.ui.navigation.SearchRoute
import dev.typetype.android.core.ui.navigation.TwitchCategoryRoute
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.domain.navigation.LinkTarget
import dev.typetype.android.domain.navigation.PastedLinks
import dev.typetype.android.domain.server.Server
import kotlinx.coroutines.launch

@Composable
internal fun rememberLinkOpener(links: LinkNavigator, server: Server?): LinkOpener {
    val scope = rememberCoroutineScope()
    val currentServer by rememberUpdatedState(server)
    return remember(links, scope) {
        object : LinkOpener {
            override fun open(link: String): Boolean {
                scope.launch { links.openTapped(link) }
                return PastedLinks.resolve(link, currentServer::hosts) != null
            }

            override fun open(target: LinkTarget) {
                scope.launch { links.open(target) }
            }
        }
    }
}

@Composable
internal fun LinkNavigationEffect(
    links: LinkNavigator,
    navController: NavHostController,
    playerHostController: PlayerHostController,
) {
    val context = LocalContext.current
    var leavingFor by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(links) {
        links.destinations.collect { destination ->
            when (destination) {
                is LinkDestination.Inside -> navController.openTarget(destination.target, playerHostController)
                is LinkDestination.Outside ->
                    if (destination.asked) leavingFor = destination.link else context.openOutside(destination.link)
            }
        }
    }
    leavingFor?.let { link ->
        ExternalLinkDialog(
            url = link,
            onConfirm = {
                leavingFor = null
                context.openOutside(link)
            },
            onDismiss = { leavingFor = null },
        )
    }
}

private fun NavHostController.openTarget(target: LinkTarget, player: PlayerHostController) {
    if (target is LinkTarget.Video) return player.openVideo(target.url, target.startMillis)
    if (player.state.value.target == PlayerHostTarget.Expanded) player.minimize()
    when (target) {
        is LinkTarget.Channel -> navigateToChannel(target.url, target.section)
        is LinkTarget.Playlist -> navigate(PublicPlaylistRoute(target.url))
        is LinkTarget.Search -> navigate(SearchRoute(query = target.query, service = target.service))
        is LinkTarget.TwitchSearch -> navigate(SearchRoute(onTwitch = true, query = target.query))
        is LinkTarget.TwitchCategory -> navigate(TwitchCategoryRoute(target.slug))
        is LinkTarget.ShortLink, is LinkTarget.Video -> Unit
    }
}
