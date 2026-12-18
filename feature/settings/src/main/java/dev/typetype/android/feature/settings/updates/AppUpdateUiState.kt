package dev.typetype.android.feature.settings.updates

import dev.typetype.android.domain.appupdate.AppUpdateChannel
import dev.typetype.android.domain.appupdate.AppUpdateFailureReason
import dev.typetype.android.domain.appupdate.AppUpdateRelease
import java.io.File

enum class AppUpdateUiStatus {
    IDLE,
    CHECKING,
    MANAGED_BY_F_DROID,
    UP_TO_DATE,
    AVAILABLE,
    NEWER_BUILD_INSTALLED,
    PERMISSION_REQUESTED,
    DOWNLOADING,
    READY_TO_INSTALL,
    INSTALLER_OPENED,
    FAILED,
}

data class AppUpdateUiState(
    val channel: AppUpdateChannel = AppUpdateChannel.GITHUB_STABLE,
    val status: AppUpdateUiStatus = AppUpdateUiStatus.IDLE,
    val release: AppUpdateRelease? = null,
    val downloadedFile: File? = null,
    val download: AppUpdateDownload? = null,
    val failureReason: AppUpdateFailureReason? = null,
    val sheetOpen: Boolean = false,
)

internal fun AppUpdateUiStatus.isDownloading(): Boolean =
    this == AppUpdateUiStatus.DOWNLOADING || this == AppUpdateUiStatus.READY_TO_INSTALL

internal fun AppUpdateUiStatus.isChecking(): Boolean =
    this == AppUpdateUiStatus.IDLE || this == AppUpdateUiStatus.CHECKING
