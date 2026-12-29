package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.RemoteRoute
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.menu.TvPresenceViewModel
import dev.typetype.android.feature.remote.RemoteRoute as RemoteRouteScreen

internal fun NavGraphBuilder.remoteDestination(navController: NavHostController) {
    composable<RemoteRoute> {
        RemoteRouteScreen(onNavigateBack = { navController.popBackStack() })
    }
}

/** Playing on the TV is offered to a signed-in person once a TV has answered for the account. */
@Composable
internal fun rememberPlayOnTv(
    navController: NavHostController,
    available: Boolean,
    host: PlayerHostController,
    playback: Player?,
): ((String) -> Unit)? {
    if (!available) return null
    val tvKnown by hiltViewModel<TvPresenceViewModel>().known.collectAsStateWithLifecycle()
    return remember(navController, tvKnown, host, playback) {
        if (!tvKnown) {
            null
        } else {
            { url ->
                playback?.pause()
                if (host.state.value.target == PlayerHostTarget.Expanded) host.minimize()
                navController.navigate(RemoteRoute(url))
            }
        }
    }
}
