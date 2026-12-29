package dev.typetype.android

import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.domain.auth.SessionStatus
import dev.typetype.android.domain.server.Server
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StartupAccountTest {
    private val server = Server(id = "server", baseUrl = "https://example.test/", displayName = "TypeType", addedAt = 1L)

    @Test
    fun `a slow database does not sign anyone out`() = runTest {
        val slow = flow {
            delay(30_000)
            emit(server)
        }

        val account = readStartupAccount(slow, accountOf = { "account" }, hasSession = { true })

        assertEquals(AccountScope("server", "account"), account.scope)
        assertEquals(SessionStatus.Unknown, account.sessionStatus)
    }

    @Test
    fun `an account without a token starts at the sign-in screen`() = runTest {
        val account = readStartupAccount(flowOf(server), accountOf = { "account" }, hasSession = { false })

        assertEquals("account", account.accountId)
        assertEquals(SessionStatus.Invalid, account.sessionStatus)
    }

    @Test
    fun `no server means no account`() = runTest {
        val account = readStartupAccount(flowOf(null), accountOf = { error("nothing to ask") }, hasSession = { true })

        assertNull(account.scope)
        assertEquals(SessionStatus.Invalid, account.sessionStatus)
    }
}
