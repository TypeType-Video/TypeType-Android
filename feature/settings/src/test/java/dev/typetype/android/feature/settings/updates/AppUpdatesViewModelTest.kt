package dev.typetype.android.feature.settings.updates

import dev.typetype.android.domain.appupdate.AppUpdateChannel
import dev.typetype.android.domain.appupdate.AppUpdateCheck
import dev.typetype.android.domain.appupdate.AppUpdateFailure
import dev.typetype.android.domain.appupdate.AppUpdateFailureReason
import dev.typetype.android.domain.appupdate.AppUpdateInstaller
import dev.typetype.android.domain.appupdate.AppUpdateRelease
import dev.typetype.android.domain.appupdate.AppUpdateRepository
import dev.typetype.android.domain.appupdate.AppUpdateSettingsRepository
import dev.typetype.android.domain.version.AppVersion
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdatesViewModelTest {
    private val settings = FakeSettings()
    private val installer = FakeInstaller()
    private val repository = FakeRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = AppUpdatesViewModel(AppVersion("1.15.0", 11500), repository, settings, installer)

    private val AppUpdatesViewModel.status get() = state.value.status

    @Test
    fun launchOffersTheUpdateOnceADay() {
        val first = viewModel().apply { checkAtLaunch() }
        assertTrue(first.state.value.sheetOpen)

        val second = viewModel().apply { checkAtLaunch() }
        assertFalse(second.state.value.sheetOpen)
        assertEquals(1, repository.checks)
    }

    @Test
    fun aFailedLaunchCheckStaysSilentAndIsTriedAgain() {
        repository.failure = AppUpdateFailure(AppUpdateFailureReason.NETWORK)
        val first = viewModel().apply { checkAtLaunch() }
        assertEquals(AppUpdateUiStatus.IDLE, first.status)

        repository.failure = null
        assertTrue(viewModel().apply { checkAtLaunch() }.state.value.sheetOpen)
    }

    @Test
    fun launchLeavesFDroidAndDevelopmentBuildsAlone() {
        settings.channel.value = AppUpdateChannel.F_DROID
        viewModel().checkAtLaunch()
        settings.channel.value = AppUpdateChannel.GITHUB_STABLE
        installer.canReplaceThisApp = false
        viewModel().checkAtLaunch()

        assertEquals(0, repository.checks)
    }

    @Test
    fun anIgnoredVersionIsOnlyShownWhenTheUserAsks() {
        viewModel().apply { checkAtLaunch() }.ignore()
        settings.lastCheck = 0
        val next = viewModel().apply { checkAtLaunch() }
        assertFalse(next.state.value.sheetOpen)

        next.check()
        assertTrue(next.state.value.sheetOpen)
    }

    @Test
    fun theInstallerOpensByItselfAfterTheDownload() {
        val viewModel = viewModel().apply { check() }
        viewModel.update()
        repository.download.complete(File("update.apk"))
        assertEquals(AppUpdateUiStatus.READY_TO_INSTALL, viewModel.status)

        viewModel.onAppInFront()
        assertEquals(AppUpdateUiStatus.INSTALLER_OPENED, viewModel.status)
        assertEquals("update.apk", installer.opened?.name)
        assertFalse(viewModel.state.value.sheetOpen)
    }

    @Test
    fun theDownloadStartsOnceInstallingIsAllowed() {
        installer.allowed = false
        val viewModel = viewModel().apply { check() }
        viewModel.update()
        assertEquals(AppUpdateUiStatus.PERMISSION_REQUESTED, viewModel.status)
        viewModel.onAppInFront()
        assertEquals(AppUpdateUiStatus.PERMISSION_REQUESTED, viewModel.status)

        installer.allowed = true
        viewModel.onAppInFront()
        assertEquals(AppUpdateUiStatus.DOWNLOADING, viewModel.status)
    }

    @Test
    fun aCancelledDownloadOpensNothing() {
        val viewModel = viewModel().apply { check() }
        viewModel.update()
        viewModel.cancelDownload()
        repository.download.complete(File("update.apk"))
        viewModel.onAppInFront()

        assertEquals(AppUpdateUiStatus.AVAILABLE, viewModel.status)
        assertFalse(viewModel.state.value.sheetOpen)
        assertNull(installer.opened)
    }

    @Test
    fun aFailedDownloadCanBeTriedAgainFromTheSheet() {
        val viewModel = viewModel().apply { check() }
        repository.failure = AppUpdateFailure(AppUpdateFailureReason.INVALID_CHECKSUM)
        viewModel.update()
        assertEquals(AppUpdateUiStatus.FAILED, viewModel.status)
        assertTrue(viewModel.state.value.sheetOpen)

        repository.failure = null
        viewModel.update()
        assertEquals(AppUpdateUiStatus.DOWNLOADING, viewModel.status)
    }

    @Test
    fun includingBetasChecksThatChannelInTheSameSheet() {
        val viewModel = viewModel().apply { check() }
        viewModel.selectChannel(AppUpdateChannel.GITHUB_BETA)

        assertEquals(AppUpdateChannel.GITHUB_BETA, viewModel.state.value.release?.channel)
        assertTrue(viewModel.state.value.sheetOpen)

        repository.available = false
        viewModel.selectChannel(AppUpdateChannel.GITHUB_STABLE)
        assertFalse(viewModel.state.value.sheetOpen)
        assertEquals(AppUpdateUiStatus.UP_TO_DATE, viewModel.status)
    }

    private class FakeSettings : AppUpdateSettingsRepository {
        val channel = MutableStateFlow(AppUpdateChannel.GITHUB_STABLE)
        var lastCheck = 0L
        var ignored: String? = null

        override fun observeChannel(): Flow<AppUpdateChannel> = channel
        override suspend fun setChannel(channel: AppUpdateChannel) {
            this.channel.value = channel
        }
        override suspend fun lastLaunchCheckMillis() = lastCheck
        override suspend fun setLastLaunchCheckMillis(millis: Long) {
            lastCheck = millis
        }
        override suspend fun ignoredVersion() = ignored
        override suspend fun ignoreVersion(versionName: String) {
            ignored = versionName
        }
    }

    private class FakeInstaller : AppUpdateInstaller {
        override var canReplaceThisApp = true
        var allowed = true
        var opened: File? = null

        override fun isAllowed() = allowed
        override fun askPermission() = Unit
        override suspend fun validate(file: File, release: AppUpdateRelease) = Unit
        override fun open(file: File) {
            opened = file
        }
    }

    private class FakeRepository : AppUpdateRepository {
        var checks = 0
        var available = true
        var failure: AppUpdateFailure? = null
        val download = CompletableDeferred<File>()

        override suspend fun check(
            channel: AppUpdateChannel,
            installedVersionName: String,
            installedVersionCode: Long,
        ): AppUpdateCheck {
            failure?.let { throw it }
            checks++
            return if (available) AppUpdateCheck.Available(release(channel)) else AppUpdateCheck.UpToDate
        }

        override suspend fun download(
            release: AppUpdateRelease,
            onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        ): File {
            failure?.let { throw it }
            return download.await()
        }

        private fun release(channel: AppUpdateChannel) = AppUpdateRelease(
            channel = channel,
            tagName = "v1.16.0",
            versionName = "1.16.0",
            versionCode = 11600,
            releaseNotes = "",
            apkName = "app.apk",
            apkUrl = "https://example.test/app.apk",
            sha256 = "",
            apkSizeBytes = 10,
        )
    }
}
