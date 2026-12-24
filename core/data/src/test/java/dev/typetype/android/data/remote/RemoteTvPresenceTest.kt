package dev.typetype.android.data.remote

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.account.AccountScopeProvider
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteTvPresenceTest {
    private val account = MutableStateFlow<AccountScope?>(AccountScope("server", "first"))

    @Test
    fun noTvIsKnownBeforeOneAnswers() = withPresence { presence ->
        assertFalse(presence.known.first())
    }

    @Test
    fun aTvThatAnsweredIsRememberedUntilTheListComesBackEmpty() = withPresence { presence ->
        presence.seen(any = true)
        assertTrue(presence.known.first())

        presence.seen(any = false)
        assertFalse(presence.known.first())
    }

    @Test
    fun theTvOfOneAccountIsNotOfferedToAnother() = withPresence { presence ->
        presence.seen(any = true)
        account.value = AccountScope("server", "second")
        assertFalse(presence.known.first())

        presence.seen(any = false)
        account.value = AccountScope("server", "first")
        assertTrue(presence.known.first())
    }

    private fun withPresence(block: suspend (RemoteTvPresence) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("remote-tv-presence").toFile()
        val scope = CoroutineScope(Dispatchers.IO + Job())
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(directory, "store.preferences_pb") }
            block(RemoteTvPresence(dataStore, FakeScope(account)))
        } finally {
            scope.coroutineContext[Job]?.cancelAndJoin()
            directory.deleteRecursively()
        }
    }

    private class FakeScope(private val account: MutableStateFlow<AccountScope?>) : AccountScopeProvider {
        override fun observe(): Flow<AccountScope?> = account

        override suspend fun require(): AccountScope = requireNotNull(account.value)

        override suspend fun verify(expected: AccountScope) = check(expected == account.value)
    }
}
