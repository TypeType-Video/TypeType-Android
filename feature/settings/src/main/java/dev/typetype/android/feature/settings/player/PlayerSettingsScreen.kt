package dev.typetype.android.feature.settings.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.PluginServiceRow
import dev.typetype.android.core.ui.components.ServiceRow
import dev.typetype.android.core.ui.components.SettingsSectionHeader
import dev.typetype.android.core.ui.services.BuiltInServices
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.usersettings.CaptionStyles
import dev.typetype.android.feature.settings.SettingsDetailTopBar


@Composable
fun PlayerSettingsRoute(
    onNavigateBack: () -> Unit,
    captionPreview: @Composable (CaptionStyles) -> Unit = {},
    viewModel: PlayerSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayerSettingsScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onAction = viewModel::onAction,
        seekbarIconSection = { SeekbarIconSettingsSection() },
        captionPreview = captionPreview,
    )
}

@Composable
fun PlayerSettingsScreen(
    state: PlayerSettingsState,
    onNavigateBack: () -> Unit,
    onAction: (PlayerSettingsAction) -> Unit,
    seekbarIconSection: @Composable () -> Unit = {},
    captionPreview: @Composable (CaptionStyles) -> Unit = {},
) {
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsDetailTopBar(
                title = stringResource(R.string.settings_player_title),
                onNavigateBack = onNavigateBack,
            )
            LazyColumn(
                contentPadding = PaddingValues(start = Space.lg, end = Space.lg, bottom = Space.xl),
            ) {
                playerPlaybackSettingsItems(state = state, onAction = onAction)
                if (state.defaultService == 0) {
                    subtitleAndLanguageSettingsItems(state = state, onAction = onAction)
                    if (advancedExpanded) {
                        captionStyleSettingsItems(state = state, onAction = onAction, preview = captionPreview)
                    }
                }
                item { seekbarIconSection() }
                playerCommentSettingsItems(state = state, onAction = onAction)
                item { SettingsSectionHeader(stringResource(R.string.settings_section_default_service)) }
                items(
                    BuiltInServices.size,
                    key = { i -> "svc-${BuiltInServices[i].id}" },
                    contentType = { "player-service" },
                ) { i ->
                    val svc = BuiltInServices[i]
                    ServiceRow(
                        title = stringResource(svc.labelRes),
                        iconRes = svc.iconRes,
                        brandColor = svc.brandColor,
                        selected = state.defaultService == svc.id,
                        onClick = { onAction(PlayerSettingsAction.SetDefaultService(svc.id)) },
                    )
                }
                items(
                    state.pluginServices.size,
                    key = { i -> "svc-${state.pluginServices[i].serviceId}" },
                    contentType = { "player-service" },
                ) { i ->
                    val plugin = state.pluginServices[i]
                    PluginServiceRow(
                        title = plugin.name,
                        iconUrl = plugin.iconUrl,
                        selected = state.defaultService == plugin.serviceId,
                        onClick = { onAction(PlayerSettingsAction.SetDefaultService(plugin.serviceId)) },
                    )
                }

                item {
                    TextButton(
                        onClick = { advancedExpanded = !advancedExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (advancedExpanded) {
                                    R.string.settings_player_advanced_hide
                                } else {
                                    R.string.settings_player_advanced_show
                                },
                            ),
                        )
                    }
                }
                if (advancedExpanded) {
                    sponsorBlockSettingsItems(state = state, onAction = onAction)
                    danmakuSettingsItems(state = state, onAction = onAction)
                    playerGestureSettingsItems(state = state, onAction = onAction)
                }
            }
        }
    }
}
