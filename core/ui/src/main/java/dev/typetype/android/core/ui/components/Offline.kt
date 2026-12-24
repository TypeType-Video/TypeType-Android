package dev.typetype.android.core.ui.components

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Whether the phone has no way out to the internet right now, followed while the caller is on screen. */
@Composable
fun rememberOffline(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(ConnectivityManager::class.java) }
    val offline by produceState(initialValue = manager?.isOffline() ?: false, manager) {
        if (manager == null) return@produceState
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                value = false
            }

            override fun onLost(network: Network) {
                value = manager.isOffline()
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitDispose { manager.unregisterNetworkCallback(callback) }
    }
    return offline
}

private fun ConnectivityManager.isOffline(): Boolean =
    activeNetwork?.let(::getNetworkCapabilities)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true

/**
 * Asks again, once, when a connection comes back under a failure that was shown offline. A failure with a connection
 * still waits for a touch: a server that refuses is never asked in a loop.
 */
@Composable
fun RetryWhenBackOnline(offline: Boolean, onRetry: () -> Unit) {
    var wasOffline by remember { mutableStateOf(offline) }
    val retry by rememberUpdatedState(onRetry)
    LaunchedEffect(offline) {
        if (wasOffline && !offline) retry()
        wasOffline = offline
    }
}
