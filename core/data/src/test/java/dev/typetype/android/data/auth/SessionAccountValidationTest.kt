package dev.typetype.android.data.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionAccountValidationTest {
    @Test
    fun acceptsTheExpectedAccountAndNewSignIns() {
        requireExpectedAccount(null, "account-b")
        requireExpectedAccount("account-a", "account-a")
    }

    @Test
    fun rejectsAnotherAccountBeforeReplacingTheSession() {
        assertThrows(SessionAccountMismatchException::class.java) {
            requireExpectedAccount("account-a", "account-b")
        }
    }

    @Test
    fun onlyTheServerItselfEndsASession() {
        assertTrue(endsSession(401))
        listOf(403, 429, 500, 503, 522).forEach { assertFalse(endsSession(it)) }
    }
}
