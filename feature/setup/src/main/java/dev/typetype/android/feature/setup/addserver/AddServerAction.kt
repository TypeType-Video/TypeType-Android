package dev.typetype.android.feature.setup.addserver

sealed interface AddServerAction {
    data class OnUrlChange(val url: String, val localPermissionRequired: Boolean = false) : AddServerAction
    data class OnAllowCleartextHttpChange(val allowed: Boolean) : AddServerAction
    data class OnConnectRequested(val permissionRequired: Boolean) : AddServerAction
    data object OnContinueAsGuestClick : AddServerAction
    data object OnLocalNetworkPermissionGranted : AddServerAction
    data class OnLocalNetworkPermissionDenied(val permanently: Boolean) : AddServerAction
    data object OnBackClick : AddServerAction
}
