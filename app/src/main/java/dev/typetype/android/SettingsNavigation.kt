package dev.typetype.android

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.AboutRoute
import dev.typetype.android.core.ui.navigation.AppUpdatesRoute
import dev.typetype.android.core.ui.navigation.AccountsRoute
import dev.typetype.android.core.ui.navigation.AppearanceRoute
import dev.typetype.android.core.ui.navigation.BlockedSettingsRoute
import dev.typetype.android.core.ui.navigation.ContentSettingsRoute
import dev.typetype.android.core.ui.navigation.DiagnosticsRoute
import dev.typetype.android.core.ui.navigation.ImportDataRoute
import dev.typetype.android.core.ui.navigation.LicensesRoute
import dev.typetype.android.core.ui.navigation.PlayerSettingsRoute
import dev.typetype.android.core.ui.navigation.LinkedAccountsRoute
import dev.typetype.android.core.ui.navigation.PrivacySettingsRoute
import dev.typetype.android.core.ui.navigation.ProfileSettingsRoute
import dev.typetype.android.core.ui.navigation.RecommenderSettingsRoute
import dev.typetype.android.core.ui.navigation.RssFeedsRoute
import dev.typetype.android.core.ui.navigation.SettingsRoute
import dev.typetype.android.core.ui.navigation.StorageSettingsRoute
import dev.typetype.android.feature.settings.SettingsRoute as SettingsRouteScreen
import dev.typetype.android.feature.settings.about.LicensesScreen
import dev.typetype.android.feature.settings.appearance.AppearanceRoute as AppearanceScreen
import dev.typetype.android.feature.settings.imports.PortabilityRoute as ImportDataRouteScreen
import dev.typetype.android.feature.settings.notifications.ChannelNotificationsRoute as ChannelNotificationsRouteScreen
import dev.typetype.android.feature.player.components.CaptionStylePreview
import dev.typetype.android.feature.settings.notifications.PushNotificationsRoute as PushNotificationsRouteScreen
import dev.typetype.android.feature.settings.player.PlayerSettingsRoute as PlayerSettingsRouteScreen
import dev.typetype.android.feature.settings.rss.RssFeedsRoute as RssFeedsRouteScreen

internal fun NavGraphBuilder.settingsDestinations(
    navController: NavHostController,
    onSignOut: () -> Unit,
) {
    composable<SettingsRoute> {
        if (LocalSettingsTwoPane.current) {
            AppearanceScreen(onNavigateBack = { navController.popBackStack() })
        } else {
        SettingsRouteScreen(
            onNavigateBack = { navController.popBackStack() },
            onOpenAccounts = { navController.navigate(AccountsRoute) },
            onOpenProfile = { navController.navigate(ProfileSettingsRoute) },
            onOpenImport = { navController.navigate(ImportDataRoute) },
            onOpenRssFeeds = { navController.navigate(RssFeedsRoute) },
            onOpenAppearance = { navController.navigate(AppearanceRoute) },
            onOpenContent = { navController.navigate(ContentSettingsRoute) },
            onOpenRecommendations = { navController.navigate(RecommenderSettingsRoute) },
            onOpenLinkedAccounts = { navController.navigate(LinkedAccountsRoute) },
            onOpenPlayer = { navController.navigate(PlayerSettingsRoute) },
            onOpenPushNotifications = { navController.navigate(dev.typetype.android.core.ui.navigation.PushNotificationsRoute) },
            onOpenStorage = { navController.navigate(StorageSettingsRoute) },
            onOpenPrivacy = { navController.navigate(PrivacySettingsRoute) },
            onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) },
            onOpenBlocked = { navController.navigate(BlockedSettingsRoute) },
            onOpenUpdates = { navController.navigate(AppUpdatesRoute) },
            onOpenAbout = { navController.navigate(AboutRoute) },
            onSignOut = onSignOut,
        )
        }
    }
    composable<PlayerSettingsRoute> {
        PlayerSettingsRouteScreen(
            onNavigateBack = { navController.popBackStack() },
            captionPreview = { CaptionStylePreview(it) },
        )
    }
    composable<LicensesRoute> {
        LicensesScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }
    composable<ImportDataRoute> {
        ImportDataRouteScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }
    composable<dev.typetype.android.core.ui.navigation.PushNotificationsRoute> {
        PushNotificationsRouteScreen(
            onNavigateBack = { navController.popBackStack() },
            onOpenChannels = { navController.navigate(dev.typetype.android.core.ui.navigation.ChannelNotificationsRoute) },
        )
    }
    composable<dev.typetype.android.core.ui.navigation.ChannelNotificationsRoute> {
        ChannelNotificationsRouteScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }
    composable<RssFeedsRoute> {
        RssFeedsRouteScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }
}
