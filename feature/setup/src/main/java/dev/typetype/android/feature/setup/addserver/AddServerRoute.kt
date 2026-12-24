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
    val onConnect = {
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            LOCAL_NETWORK_PERMISSION,
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onAction(
            AddServerAction.OnConnectRequested(
                permissionRequired = localNetworkPermissionRequired(
                    Build.VERSION.SDK_INT,
                    permissionGranted,
                ),
            ),
        )
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                AddServerEvent.NavigateBack -> onNavigateBack()
                is AddServerEvent.NavigateToLogin -> onNavigateToLogin(event.serverId)
                AddServerEvent.RequestLocalNetworkPermission ->
                    permissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
            }
        }
    }
    AddServerScreen(
        state = state,
        onAction = viewModel::onAction,
        onConnect = onConnect,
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
