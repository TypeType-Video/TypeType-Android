package dev.typetype.android.feature.setup.addserver

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AddServerRoute(
    onNavigateBack: () -> Unit,
    onNavigateToLogin: (serverId: String) -> Unit,
    onNavigateToHome: () -> Unit,
    firstOpening: Boolean = false,
    viewModel: AddServerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onAction(
            if (granted) AddServerAction.OnLocalNetworkPermissionGranted
            else AddServerAction.OnLocalNetworkPermissionDenied(
                permanently = activity?.let {
                    isLocalNetworkPermissionPermanentlyDenied(
                        ActivityCompat.shouldShowRequestPermissionRationale(
                            it,
                            LOCAL_NETWORK_PERMISSION,
                        ),
                    )
                } ?: false,
            ),
        )
    }
    val permissionRequired = {
        localNetworkPermissionRequired(
            Build.VERSION.SDK_INT,
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED,
        )
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                AddServerEvent.NavigateBack -> onNavigateBack()
                is AddServerEvent.NavigateToLogin -> onNavigateToLogin(event.serverId)
                AddServerEvent.NavigateToHome -> onNavigateToHome()
                AddServerEvent.RequestLocalNetworkPermission ->
                    permissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
            }
        }
    }
    AddServerScreen(
        state = state,
        onAction = { action ->
            viewModel.onAction(
                if (action is AddServerAction.OnUrlChange) {
                    action.copy(localPermissionRequired = permissionRequired())
                } else {
                    action
                },
            )
        },
        onConnect = { viewModel.onAction(AddServerAction.OnConnectRequested(permissionRequired())) },
        firstOpening = firstOpening,
        onOpenAppSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        },
    )
}
