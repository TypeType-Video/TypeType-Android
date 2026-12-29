package dev.typetype.android.feature.settings.updates

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.feature.settings.SettingsDetailTopBar

@Composable
fun AppUpdatesScreen(
    onNavigateBack: () -> Unit,
    viewModel: AppUpdatesViewModel,
) {
    LaunchedEffect(viewModel) { viewModel.refresh() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsDetailTopBar(title = stringResource(R.string.updates_title), onNavigateBack = onNavigateBack)
            LazyColumn(
                contentPadding = PaddingValues(start = Space.lg, end = Space.lg, top = Space.sm, bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.xl),
            ) {
                item(key = "status") {
                    AppUpdateStatusCard(
                        versionName = viewModel.versionName,
                        state = state,
                        onCheck = viewModel::check,
                        onOpen = viewModel::openSheet,
                        onInstall = viewModel::install,
                    )
                }
                item(key = "channel") {
                    AppUpdateChannelGroup(
                        selected = state.channel,
                        enabled = !state.status.isDownloading(),
                        onSelect = viewModel::selectChannel,
                    )
                }
                item(key = "note") {
                    Text(
                        stringResource(R.string.updates_verified_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Space.xs),
                    )
                }
            }
        }
    }
}
