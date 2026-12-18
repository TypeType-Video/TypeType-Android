package dev.typetype.android.feature.settings.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.appupdate.AppUpdateChannel
import dev.typetype.android.domain.appupdate.AppUpdateCheck
import dev.typetype.android.domain.appupdate.AppUpdateFailure
import dev.typetype.android.domain.appupdate.AppUpdateFailureReason
import dev.typetype.android.domain.appupdate.AppUpdateInstaller
import dev.typetype.android.domain.appupdate.AppUpdateRepository
import dev.typetype.android.domain.appupdate.AppUpdateSettingsRepository
import dev.typetype.android.domain.version.AppVersion
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AppUpdatesViewModel @Inject constructor(
    private val appVersion: AppVersion,
    private val repository: AppUpdateRepository,
    private val settings: AppUpdateSettingsRepository,
    private val installer: AppUpdateInstaller,
) : ViewModel() {
    val versionName: String = appVersion.name
    private val mutableState = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = mutableState.asStateFlow()
    private var job: Job? = null
    private var launchChecked = false

    init {
        viewModelScope.launch {
            settings.observeChannel().distinctUntilChanged().collect { channel ->
                mutableState.update {
                    it.copy(
                        channel = channel,
                        status = if (channel == AppUpdateChannel.F_DROID) {
                            AppUpdateUiStatus.MANAGED_BY_F_DROID
                        } else {
                            AppUpdateUiStatus.IDLE
                        },
                    )
                }
            }
        }
    }

    // Offers the update on its own, at most once a day and never for a version the user ignored.
    fun checkAtLaunch() {
        if (launchChecked || !installer.canReplaceThisApp) return
        launchChecked = true
        job = viewModelScope.launch {
            val channel = settings.observeChannel().first()
            val now = System.currentTimeMillis()
            if (channel == AppUpdateChannel.F_DROID) return@launch
            if (now - settings.lastLaunchCheckMillis() in 0 until LAUNCH_CHECK_MILLIS) return@launch
            val result = try {
                repository.check(channel, versionName, appVersion.code)
            } catch (_: IOException) {
                return@launch
            }
            settings.setLastLaunchCheckMillis(now)
            if (result is AppUpdateCheck.Available && result.release.versionName != settings.ignoredVersion()) {
                mutableState.value = result.toUiState(channel).copy(sheetOpen = true)
            }
        }
    }

    fun refresh() {
        if (!mutableState.value.status.isUnderWay()) check(opensSheet = false)
    }

    fun check() = check(opensSheet = true)

    fun selectChannel(channel: AppUpdateChannel) {
        if (channel == mutableState.value.channel) return
        val opensSheet = mutableState.value.sheetOpen
        job?.cancel()
        viewModelScope.launch {
            settings.setChannel(channel)
            mutableState.first { it.channel == channel }
            check(opensSheet)
        }
    }

    fun openSheet() = mutableState.update { it.copy(sheetOpen = it.release != null) }

    fun closeSheet() = mutableState.update { it.copy(sheetOpen = false) }

    fun ignore() {
        val version = mutableState.value.release?.versionName ?: return
        closeSheet()
        viewModelScope.launch { settings.ignoreVersion(version) }
    }

    fun update() {
        if (installer.isAllowed()) return download()
        mutableState.update { it.copy(status = AppUpdateUiStatus.PERMISSION_REQUESTED) }
        openSystem { installer.askPermission() }
    }

    fun cancelDownload() {
        job?.cancel()
        mutableState.update { it.copy(status = AppUpdateUiStatus.AVAILABLE, download = null, sheetOpen = false) }
    }

    // Android only opens its screens for an app in front, so what waits for them goes on when the user is back.
    fun onAppInFront() {
        when (mutableState.value.status) {
            AppUpdateUiStatus.PERMISSION_REQUESTED -> if (installer.isAllowed()) download()
            AppUpdateUiStatus.READY_TO_INSTALL -> install()
            else -> Unit
        }
    }

    fun install() {
        val file = mutableState.value.downloadedFile ?: return
        openSystem {
            installer.open(file)
            mutableState.update { it.copy(status = AppUpdateUiStatus.INSTALLER_OPENED, sheetOpen = false) }
        }
    }

    private fun download() {
        val release = mutableState.value.release ?: return
        val previous = job
        mutableState.update {
            it.copy(
                status = AppUpdateUiStatus.DOWNLOADING,
                downloadedFile = null,
                download = AppUpdateDownload(0, release.apkSizeBytes),
                failureReason = null,
            )
        }
        job = viewModelScope.launch {
            previous?.cancelAndJoin()
            val pace = AppUpdateDownloadPace()
            try {
                val file = repository.download(release) { downloaded, total ->
                    pace.next(downloaded, total)?.let { progress ->
                        mutableState.update {
                            if (it.status == AppUpdateUiStatus.DOWNLOADING) it.copy(download = progress) else it
                        }
                    }
                }
                installer.validate(file, release)
                mutableState.update { it.copy(status = AppUpdateUiStatus.READY_TO_INSTALL, downloadedFile = file) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                fail(failure)
            }
        }
    }

    private fun check(opensSheet: Boolean) {
        val channel = mutableState.value.channel
        if (channel == AppUpdateChannel.F_DROID) return closeSheet()
        job?.cancel()
        mutableState.update { it.copy(status = AppUpdateUiStatus.CHECKING, failureReason = null) }
        job = viewModelScope.launch {
            try {
                val result = repository.check(channel, versionName, appVersion.code)
                mutableState.value = result.toUiState(channel)
                    .copy(sheetOpen = opensSheet && result is AppUpdateCheck.Available)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = AppUpdateUiState(channel)
                fail(failure)
            }
        }
    }

    private fun openSystem(open: () -> Unit) = try {
        open()
    } catch (failure: RuntimeException) {
        fail(failure)
    }

    private fun fail(failure: Exception) {
        val reason = when (failure) {
            is AppUpdateFailure -> failure.reason
            is IOException -> AppUpdateFailureReason.NETWORK
            else -> AppUpdateFailureReason.INSTALLER_UNAVAILABLE
        }
        mutableState.update { it.copy(status = AppUpdateUiStatus.FAILED, failureReason = reason) }
    }

    private companion object {
        const val LAUNCH_CHECK_MILLIS = 24 * 60 * 60_000L
    }
}

private fun AppUpdateUiStatus.isUnderWay(): Boolean = this in setOf(
    AppUpdateUiStatus.CHECKING,
    AppUpdateUiStatus.PERMISSION_REQUESTED,
    AppUpdateUiStatus.DOWNLOADING,
    AppUpdateUiStatus.READY_TO_INSTALL,
)

private fun AppUpdateCheck.toUiState(channel: AppUpdateChannel): AppUpdateUiState = when (this) {
    AppUpdateCheck.ManagedByF_Droid -> AppUpdateUiState(channel, AppUpdateUiStatus.MANAGED_BY_F_DROID)
    AppUpdateCheck.UpToDate -> AppUpdateUiState(channel, AppUpdateUiStatus.UP_TO_DATE)
    is AppUpdateCheck.Available -> AppUpdateUiState(channel, AppUpdateUiStatus.AVAILABLE, release)
    is AppUpdateCheck.NewerBuildInstalled -> AppUpdateUiState(channel, AppUpdateUiStatus.NEWER_BUILD_INSTALLED)
}
