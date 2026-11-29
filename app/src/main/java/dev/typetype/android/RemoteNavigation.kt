package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.media3.common.Player
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.RemoteRoute
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.remote.RemoteRoute as RemoteRouteScreen

internal fun NavGraphBuilder.remoteDestination(navController: NavHostController) {
    composable<RemoteRoute> {
        RemoteRouteScreen(onNavigateBack = { navController.popBackStack() })
    }
}

// Sending a video to the TV stops it on the phone, so the two do not play over each other.
@Composable
internal fun rememberPlayOnTv(
    navController: NavHostController,
    available: Boolean,
    host: PlayerHostController,
    playback: Player?,
): ((String) -> Unit)? = remember(navController, available, host, playback) {
    if (!available) {
        null
    } else {
        { url ->
            playback?.pause()
            if (host.state.value.target == PlayerHostTarget.Expanded) host.minimize()
            navController.navigate(RemoteRoute(url))
        }
    }
}
