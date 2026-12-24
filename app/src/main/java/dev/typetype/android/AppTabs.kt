package dev.typetype.android

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import dev.typetype.android.core.ui.navigation.HomeRoute
import dev.typetype.android.core.ui.navigation.LibraryLandingRoute
import dev.typetype.android.core.ui.navigation.LibraryRoute
import dev.typetype.android.core.ui.navigation.LiveRoute
import dev.typetype.android.core.ui.navigation.ShortsRoute
import dev.typetype.android.core.ui.navigation.SubscriptionsRoute

internal data class TopLevelTab(
    val route: Any,
    val labelRes: Int,
    val iconRes: Int,
)

internal val topLevelTabs = listOf(
    TopLevelTab(HomeRoute, R.string.tab_home, R.drawable.ic_home),
    TopLevelTab(ShortsRoute, R.string.tab_shorts, R.drawable.ic_shorts),
    TopLevelTab(SubscriptionsRoute, R.string.tab_subscriptions, R.drawable.ic_subscriptions),
    TopLevelTab(LiveRoute, R.string.tab_live, R.drawable.ic_live),
    TopLevelTab(LibraryRoute, R.string.tab_library, R.drawable.ic_library),
)

internal fun visibleTopLevelTabs(showShorts: Boolean, showLive: Boolean = false): List<TopLevelTab> =
    topLevelTabs.filter { (showShorts || it.route != ShortsRoute) && (showLive || it.route != LiveRoute) }

internal fun NavDestination?.matchesRoute(route: Any): Boolean {
    val destination = this ?: return false
    return when (route) {
        HomeRoute -> destination.hasRoute<HomeRoute>()
        ShortsRoute -> destination.hasRoute<ShortsRoute>()
        SubscriptionsRoute -> destination.hasRoute<SubscriptionsRoute>()
        LiveRoute -> destination.hasRoute<LiveRoute>()
        LibraryRoute -> destination.hasRoute<LibraryRoute>() ||
            destination.hasRoute<LibraryLandingRoute>()
        else -> false
    }
}
