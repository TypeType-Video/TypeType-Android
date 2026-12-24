package dev.typetype.android.data.remote

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.account.AccountScopeProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Whether a TV has answered for the current account, kept from the last time the list of TVs was asked for.
 * It lets the app offer the TV only to those who have one, without asking the server each time a menu opens.
 */
@Singleton
class RemoteTvPresence @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val accountScope: AccountScopeProvider,
) {
    val known: Flow<Boolean> = combine(dataStore.data.map { it[OWNER] }, accountScope.observe()) { owner, scope ->
        scope != null && owner == scope.tag()
    }.distinctUntilChanged()

    suspend fun seen(any: Boolean) {
        val owner = accountScope.require().tag()
        dataStore.edit { prefs ->
            if (any) prefs[OWNER] = owner else if (prefs[OWNER] == owner) prefs.remove(OWNER)
        }
    }

    private fun AccountScope.tag() = "$serverId/$accountId"

    private companion object {
        val OWNER = stringPreferencesKey("remote_tv_known_for")
    }
}
