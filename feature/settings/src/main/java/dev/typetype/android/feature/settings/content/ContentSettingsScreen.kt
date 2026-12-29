package dev.typetype.android.feature.settings.content

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.DropdownRow
import dev.typetype.android.core.ui.components.SettingsSectionHeader
import dev.typetype.android.core.ui.components.SwitchRow
import dev.typetype.android.feature.settings.SettingsDetailTopBar

@Composable
fun ContentSettingsRoute(
    onNavigateBack: () -> Unit,
    viewModel: ContentSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ContentSettingsScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ContentSettingsScreen(
    state: ContentSettingsState,
    onAction: (ContentSettingsAction) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val controlsEnabled = !state.isLoading && !state.isUpdating
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsDetailTopBar(
                title = stringResource(R.string.settings_content_title),
                onNavigateBack = onNavigateBack,
            )
            if (state.isLoading || state.isUpdating) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                state.errorMessage?.let { message ->
                    item {
                        ContentSettingsFailureCard(
                            message = message,
                            requestId = state.errorRequestId,
                            onRetry = { onAction(ContentSettingsAction.Retry) },
                            onDismiss = { onAction(ContentSettingsAction.DismissFailure) },
                        )
                    }
                }
                item { SettingsSectionHeader(stringResource(R.string.settings_content_startup)) }
                item {
                    DropdownRow(
                        title = stringResource(R.string.settings_content_landing_page),
                        subtitle = stringResource(R.string.settings_content_landing_page_subtitle),
                        options = landingPageOptions(),
                        selectedKey = state.defaultLandingPage,
                        onSelect = {
                            onAction(ContentSettingsAction.SetDefaultLandingPage(it))
                        },
                        enabled = controlsEnabled,
                    )
                }
                item { SettingsSectionHeader(stringResource(R.string.settings_content_youtube)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_content_dearrow),
                        subtitle = stringResource(R.string.settings_content_dearrow_subtitle),
                        checked = state.deArrowEnabled,
                        onCheckedChange = {
                            onAction(ContentSettingsAction.SetDeArrowEnabled(it))
                        },
                        enabled = controlsEnabled,
                    )
                }
                if (state.deArrowEnabled) {
                    deArrowRows(state, controlsEnabled, onAction)
                }
                item { SettingsSectionHeader(stringResource(R.string.settings_content_visibility)) }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_continue,
                        subtitle = R.string.settings_content_hide_continue_subtitle,
                        checked = state.hideContinueWatching,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideContinueWatching,
                        onAction = onAction,
                    )
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_recommendations,
                        subtitle = R.string.settings_content_hide_recommendations_subtitle,
                        checked = state.hideHomeRecommendations,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideHomeRecommendations,
                        onAction = onAction,
                    )
                }
                if (state.supportsHideMusicOnHome) {
                    item {
                        ContentVisibilitySwitch(
                            title = R.string.settings_content_hide_music,
                            subtitle = R.string.settings_content_hide_music_subtitle,
                            checked = state.hideMusicOnHome,
                            enabled = controlsEnabled,
                            action = ContentSettingsAction::SetHideMusicOnHome,
                            onAction = onAction,
                        )
                    }
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_related,
                        subtitle = R.string.settings_content_hide_related_subtitle,
                        checked = state.hideRelatedVideos,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideRelatedVideos,
                        onAction = onAction,
                    )
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_end_screens,
                        subtitle = R.string.settings_content_hide_end_screens_subtitle,
                        checked = state.hideEndScreens,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideEndScreens,
                        onAction = onAction,
                    )
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_comments,
                        subtitle = R.string.settings_content_hide_comments_subtitle,
                        checked = state.hideComments,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideComments,
                        onAction = onAction,
                    )
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_shorts,
                        subtitle = R.string.settings_content_hide_shorts_subtitle,
                        checked = state.hideShorts,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideShorts,
                        onAction = onAction,
                    )
                }
                item {
                    ContentVisibilitySwitch(
                        title = R.string.settings_content_hide_members_only,
                        subtitle = R.string.settings_content_hide_members_only_subtitle,
                        checked = state.hideMembersOnlyContent,
                        enabled = controlsEnabled,
                        action = ContentSettingsAction::SetHideMembersOnlyContent,
                        onAction = onAction,
                    )
                }
                if (state.supportsHideSubscriptionLiveStreams) {
                    item {
                        ContentVisibilitySwitch(
                            title = R.string.settings_content_hide_subscription_lives,
                            subtitle = R.string.settings_content_hide_subscription_lives_subtitle,
                            checked = state.hideSubscriptionLiveStreams,
                            enabled = controlsEnabled,
                            action = ContentSettingsAction::SetHideSubscriptionLiveStreams,
                            onAction = onAction,
                        )
                    }
                }
                if (state.supportsWatchedSettings) {
                    item {
                        ContentVisibilitySwitch(
                            title = R.string.settings_content_hide_watched_subscriptions,
                            subtitle = R.string.settings_content_hide_watched_subscriptions_subtitle,
                            checked = state.hideWatchedSubscriptionVideos,
                            enabled = controlsEnabled,
                            action = ContentSettingsAction::SetHideWatchedSubscriptionVideos,
                            onAction = onAction,
                        )
                    }
                    item {
                        DropdownRow(
                            title = stringResource(R.string.settings_watched_threshold),
                            subtitle = stringResource(R.string.settings_watched_threshold_subtitle),
                            options = watchedThresholdOptions(),
                            selectedKey = state.watchedThresholdPercent.toString(),
                            onSelect = { onAction(ContentSettingsAction.SetWatchedThreshold(it.toInt())) },
                            enabled = controlsEnabled,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun watchedThresholdOptions() = WATCHED_THRESHOLDS.map { percent ->
    percent.toString() to if (percent == 0) {
        stringResource(R.string.settings_watched_threshold_last_minute)
    } else {
        stringResource(R.string.settings_watched_threshold_percent, percent)
    }
}

private val WATCHED_THRESHOLDS = listOf(0, 50, 60, 70, 80, 90, 95, 100)

@Composable
private fun landingPageOptions() = listOf(
    "home" to stringResource(R.string.tab_home),
    "subscriptions" to stringResource(R.string.tab_subscriptions),
    "history" to stringResource(R.string.library_tab_history),
    "playlists" to stringResource(R.string.library_tab_playlists),
    "watch-later" to stringResource(R.string.library_tab_watch_later),
    "favorites" to stringResource(R.string.library_tab_favorites),
)

private fun androidx.compose.foundation.lazy.LazyListScope.deArrowRows(
    state: ContentSettingsState,
    enabled: Boolean,
    onAction: (ContentSettingsAction) -> Unit,
) {
    item {
        DropdownRow(
            title = stringResource(R.string.settings_content_dearrow_titles),
            subtitle = stringResource(R.string.settings_content_dearrow_titles_subtitle),
            options = listOf(
                "dearrow" to stringResource(R.string.settings_content_dearrow_title_community),
                "original" to stringResource(R.string.settings_content_dearrow_title_original),
            ),
            selectedKey = state.deArrowTitleMode,
            onSelect = { onAction(ContentSettingsAction.SetDeArrowTitleMode(it)) },
            enabled = enabled,
        )
    }
    item {
        DropdownRow(
            title = stringResource(R.string.settings_content_dearrow_thumbnails),
            subtitle = stringResource(R.string.settings_content_dearrow_thumbnails_subtitle),
            options = listOf(
                "dearrow_or_random" to stringResource(R.string.settings_content_dearrow_thumbnail_fallback),
                "dearrow" to stringResource(R.string.settings_content_dearrow_thumbnail_community),
                "random" to stringResource(R.string.settings_content_dearrow_thumbnail_neutral),
                "original" to stringResource(R.string.settings_content_dearrow_thumbnail_original),
            ),
            selectedKey = state.deArrowThumbnailMode,
            onSelect = { onAction(ContentSettingsAction.SetDeArrowThumbnailMode(it)) },
            enabled = enabled,
        )
    }
    item {
        DropdownRow(
            title = stringResource(R.string.settings_content_dearrow_confidence),
            subtitle = stringResource(R.string.settings_content_dearrow_confidence_subtitle),
            options = listOf(
                "accepted" to stringResource(R.string.settings_content_dearrow_accepted),
                "locked" to stringResource(R.string.settings_content_dearrow_locked),
            ),
            selectedKey = state.deArrowTrustMode,
            onSelect = { onAction(ContentSettingsAction.SetDeArrowTrustMode(it)) },
            enabled = enabled,
        )
    }
}

@Composable
private fun ContentVisibilitySwitch(
    title: Int,
    subtitle: Int,
    checked: Boolean,
    enabled: Boolean,
    action: (Boolean) -> ContentSettingsAction,
    onAction: (ContentSettingsAction) -> Unit,
) {
    SwitchRow(
        title = stringResource(title),
        subtitle = stringResource(subtitle),
        checked = checked,
        onCheckedChange = { onAction(action(it)) },
        enabled = enabled,
    )
}
