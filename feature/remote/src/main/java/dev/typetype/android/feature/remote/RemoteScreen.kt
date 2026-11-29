package dev.typetype.android.feature.remote

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvScreen

@Composable
fun RemoteRoute(onNavigateBack: () -> Unit, viewModel: RemoteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RemoteScreen(state = state, onNavigateBack = onNavigateBack, onAction = viewModel::onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreen(state: RemoteUiState, onNavigateBack: () -> Unit, onAction: (RemoteAction) -> Unit) {
    var renaming by remember { mutableStateOf<RemoteTv?>(null) }
    val selected = state.selected
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selected?.name ?: stringResource(R.string.remote_title)) },
                navigationIcon = {
                    IconButton(onClick = { if (selected != null && state.tvs.size > 1) onAction(RemoteAction.Leave) else onNavigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.remote_key_back))
                    }
                },
                actions = {
                    if (selected != null) {
                        IconButton(onClick = { renaming = selected }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.remote_rename))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (selected == null) {
            TvList(state, onAction, onRename = { renaming = it }, modifier = Modifier.padding(padding))
        } else {
            Controller(state, selected, onAction, modifier = Modifier.padding(padding))
        }
    }
    renaming?.let { tv ->
        RenameDialog(tv.name, onDismiss = { renaming = null }) { name ->
            onAction(RemoteAction.Rename(tv, name))
            renaming = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun TvList(state: RemoteUiState, onAction: (RemoteAction) -> Unit, onRename: (RemoteTv) -> Unit, modifier: Modifier) {
    PullToRefreshBox(isRefreshing = state.loading, onRefresh = { onAction(RemoteAction.Refresh) }, modifier = modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
            if (state.pendingVideoUrl != null && state.tvs.isNotEmpty()) {
                item { Hint(stringResource(R.string.remote_pending)) }
            }
            items(state.tvs, key = { it.deviceId }) { tv ->
                ListItem(
                    headlineContent = { Text(tv.name) },
                    supportingContent = { Text(tv.video?.title ?: stringResource(tv.screen.label())) },
                    leadingContent = { Icon(Icons.Outlined.Tv, contentDescription = null) },
                    modifier = Modifier.combinedClickable(
                        onClick = { onAction(RemoteAction.Select(tv)) },
                        onLongClick = { onRename(tv) },
                        onLongClickLabel = stringResource(R.string.remote_rename),
                    ),
                )
            }
            if (!state.loading && state.tvs.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Tv, contentDescription = null, modifier = Modifier.padding(bottom = 16.dp))
                        val title = if (state.failed) R.string.remote_failed else R.string.remote_none_title
                        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        if (!state.failed) Hint(stringResource(R.string.remote_none_body))
                        TextButton(onClick = { onAction(RemoteAction.Refresh) }) { Text(stringResource(R.string.remote_retry)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Controller(state: RemoteUiState, tv: RemoteTv, onAction: (RemoteAction) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .volumeKeys { onAction(RemoteAction.Send(RemoteCommand.Press(it))) }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(tv.screen.label()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        when {
            state.gone -> {
                Hint(stringResource(R.string.remote_gone))
                TextButton(onClick = { onAction(RemoteAction.Leave) }) { Text(stringResource(R.string.remote_other_tv)) }
            }
            else -> {
                if (state.sendFailed) Hint(stringResource(R.string.remote_send_failed))
                RemotePanel(tv, onCommand = { onAction(RemoteAction.Send(it)) }, onSearch = { onAction(RemoteAction.Search(it)) })
                if (tv.screen != RemoteTvScreen.Screensaver) VolumeRow(onKey = { onAction(RemoteAction.Send(RemoteCommand.Press(it))) })
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

internal fun RemoteTvScreen.label(): Int = when (this) {
    RemoteTvScreen.Home -> R.string.remote_screen_home
    RemoteTvScreen.Browse -> R.string.remote_screen_browse
    RemoteTvScreen.Search -> R.string.remote_screen_search
    RemoteTvScreen.Detail -> R.string.remote_screen_detail
    RemoteTvScreen.Player -> R.string.remote_screen_player
    RemoteTvScreen.Settings -> R.string.remote_screen_settings
    RemoteTvScreen.Screensaver -> R.string.remote_screen_screensaver
}
