package dev.typetype.android

import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.domain.auth.SessionStatus
import dev.typetype.android.domain.server.Server
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal data class StartupAccount(val server: Server?, val accountId: String?, val hasSession: Boolean) {
    val scope: AccountScope?
        get() = if (server != null && accountId != null) AccountScope(server.id, accountId) else null

    val sessionStatus: SessionStatus
        get() = if (hasSession) SessionStatus.Unknown else SessionStatus.Invalid
}

/**
 * Reads what the last visit left on the device, however long that takes: right after an update the database may be
 * converted first, and giving up on it would show a signed-in person the sign-in screen.
 */
internal suspend fun readStartupAccount(
    servers: Flow<Server?>,
    accountOf: (serverId: String) -> String?,
    hasSession: (AccountScope) -> Boolean,
): StartupAccount {
    val server = servers.first()
    val found = StartupAccount(server, server?.let { accountOf(it.id) }, hasSession = false)
    return found.copy(hasSession = found.scope?.let(hasSession) == true)
}
