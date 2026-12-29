package dev.typetype.android.data.appupdate

import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.typetype.android.domain.appupdate.WhatsNew
import dev.typetype.android.domain.appupdate.WhatsNewPolicy
import dev.typetype.android.domain.appupdate.WhatsNewRepository
import dev.typetype.android.domain.version.AppVersion
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class DataStoreWhatsNewRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val context: Context,
    private val appVersion: AppVersion,
) : WhatsNewRepository {
    override suspend fun pending(): WhatsNew? {
        val preferences = dataStore.data.first()
        val seen = preferences[KEY_SEEN_VERSION_CODE]
        val notes = if (WhatsNewPolicy.shouldShow(seen, appVersion.code, updatedInstall())) bundledNotes() else null
        if (notes == null) {
            if (seen != appVersion.code) dataStore.edit { it[KEY_SEEN_VERSION_CODE] = appVersion.code }
            return null
        }
        val lastInvite = preferences[KEY_LAST_SUPPORT_INVITE] ?: 0L
        return WhatsNew(
            versionName = appVersion.name,
            notes = notes,
            inviteSupport = WhatsNewPolicy.inviteSupport(lastInvite, System.currentTimeMillis()),
        )
    }

    override suspend fun markSeen(supportInvited: Boolean) {
        dataStore.edit {
            it[KEY_SEEN_VERSION_CODE] = appVersion.code
            if (supportInvited) it[KEY_LAST_SUPPORT_INVITE] = System.currentTimeMillis()
        }
    }

    private fun updatedInstall(): Boolean = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.lastUpdateTime > info.firstInstallTime
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    // The notes of the installed version ship inside the app: nothing is fetched to show them.
    private suspend fun bundledNotes(): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open(NOTES_ASSET).bufferedReader().use { it.readText() }.takeIf(String::isNotBlank)
        } catch (_: IOException) {
            null
        }
    }

    private companion object {
        const val NOTES_ASSET = "whats-new.md"
        val KEY_SEEN_VERSION_CODE = longPreferencesKey("whats_new_seen_version_code")
        val KEY_LAST_SUPPORT_INVITE = longPreferencesKey("whats_new_last_support_invite")
    }
}
