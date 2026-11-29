package dev.typetype.android

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.RemoteRoute
import dev.typetype.android.feature.remote.RemoteRoute as RemoteRouteScreen

internal fun NavGraphBuilder.remoteDestination(navController: NavHostController) {
    composable<RemoteRoute> {
        RemoteRouteScreen(onNavigateBack = { navController.popBackStack() })
    }
}
