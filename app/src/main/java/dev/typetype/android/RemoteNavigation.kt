package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

@Composable
internal fun rememberPlayOnTv(
    navController: NavHostController,
    available: Boolean,
    player: PlayerHostController,
): ((String) -> Unit)? = remember(navController, available, player) {
    if (!available) {
        null
    } else {
        { url ->
            if (player.state.value.target == PlayerHostTarget.Expanded) player.minimize()
            navController.navigate(RemoteRoute(url))
        }
    }
}
