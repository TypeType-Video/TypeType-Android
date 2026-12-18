package dev.typetype.android.domain.appupdate

import kotlinx.coroutines.flow.Flow

interface AppUpdateSettingsRepository {
    fun observeChannel(): Flow<AppUpdateChannel>
    suspend fun setChannel(channel: AppUpdateChannel)
    suspend fun lastLaunchCheckMillis(): Long
    suspend fun setLastLaunchCheckMillis(millis: Long)
    suspend fun ignoredVersion(): String?
    suspend fun ignoreVersion(versionName: String)
}
