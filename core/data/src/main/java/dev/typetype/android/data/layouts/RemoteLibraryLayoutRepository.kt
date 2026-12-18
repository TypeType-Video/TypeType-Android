package dev.typetype.android.data.layouts

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.LayoutDto
import dev.typetype.android.data.network.dto.LayoutItemDto
import dev.typetype.android.data.network.requireSuccessfulResponse
import dev.typetype.android.domain.library.LibraryLayoutRepository
import dev.typetype.android.domain.library.LibrarySectionSetting
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

// The local copy lets the Library open on the chosen section at once; the server answer replaces it.
@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class RemoteLibraryLayoutRepository @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
    private val dataStore: DataStore<Preferences>,
) : LibraryLayoutRepository {
    override fun observe(): Flow<List<LibrarySectionSetting>> = activeAccountScope.observe().flatMapLatest { scope ->
        if (scope == null) {
            flowOf(emptyList())
        } else {
            dataStore.data.map { prefs -> decodeSections(prefs[key(scope)].orEmpty()) }
        }
    }.distinctUntilChanged()

    override suspend fun refresh(): Result<Unit> = suspendRunCatching {
        val scope = activeAccountScope.require()
        val response = withContext(Dispatchers.IO) { apiHolder.require(scope).layout(LAYOUT) }
        response.requireSuccessfulResponse()
        activeAccountScope.verify(scope)
        keep(scope, response.body()?.items.orEmpty().map { LibrarySectionSetting(it.id, it.visible) })
    }

    override suspend fun save(sections: List<LibrarySectionSetting>): Result<Unit> = suspendRunCatching {
        val scope = activeAccountScope.require()
        keep(scope, sections)
        val body = LayoutDto(sections.map { LayoutItemDto(it.id, it.visible) })
        val response = withContext(Dispatchers.IO) { apiHolder.require(scope).saveLayout(LAYOUT, body) }
        response.requireSuccessfulResponse()
        activeAccountScope.verify(scope)
    }

    private suspend fun keep(scope: AccountScope, sections: List<LibrarySectionSetting>) {
        dataStore.edit { prefs -> prefs[key(scope)] = encodeSections(sections) }
    }

    private fun key(scope: AccountScope) =
        stringPreferencesKey("library_layout_${scope.serverId}_${scope.accountId}")

    private companion object {
        const val LAYOUT = "library"
    }
}

internal fun encodeSections(sections: List<LibrarySectionSetting>): String =
    sections.joinToString(",") { "${it.id}:${if (it.visible) 1 else 0}" }

internal fun decodeSections(raw: String): List<LibrarySectionSetting> = raw.split(',').mapNotNull { part ->
    val id = part.substringBefore(':')
    when {
        id.isEmpty() || !part.contains(':') -> null
        else -> LibrarySectionSetting(id, part.substringAfter(':') == "1")
    }
}
