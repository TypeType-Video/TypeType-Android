package dev.typetype.android.feature.setup.addserver

data class AddServerState(
    val url: String = "",
    val allowCleartextHttp: Boolean = false,
    val isChecking: Boolean = false,
    val notFound: Boolean = false,
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
    val localNetworkPermissionDenied: Boolean = false,
    val localNetworkPermissionPermanentlyDenied: Boolean = false,
    val found: FoundInstance? = null,
)

data class FoundInstance(
    val name: String,
    val tagline: String?,
    val version: String,
    val guestAllowed: Boolean,
)
