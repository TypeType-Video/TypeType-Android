package dev.typetype.android.data.appupdate

import dev.typetype.android.domain.appupdate.WhatsNewPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewPolicyTest {
    @Test
    fun aFirstInstallShowsNothing() {
        assertFalse(WhatsNewPolicy.shouldShow(seenVersionCode = null, installedVersionCode = 11147, updatedInstall = false))
    }

    @Test
    fun theFirstUpdateThatKnowsTheWindowShowsIt() {
        assertTrue(WhatsNewPolicy.shouldShow(seenVersionCode = null, installedVersionCode = 11147, updatedInstall = true))
    }

    @Test
    fun aVersionIsShownOnce() {
        assertTrue(WhatsNewPolicy.shouldShow(seenVersionCode = 11146, installedVersionCode = 11147, updatedInstall = true))
        assertFalse(WhatsNewPolicy.shouldShow(seenVersionCode = 11147, installedVersionCode = 11147, updatedInstall = true))
    }

    @Test
    fun supportIsMentionedAtMostOnceAMonth() {
        val day = 24L * 60 * 60 * 1000
        val now = 1_000 * day

        assertTrue(WhatsNewPolicy.inviteSupport(lastInviteMillis = 0, nowMillis = now))
        assertFalse(WhatsNewPolicy.inviteSupport(lastInviteMillis = now - 29 * day, nowMillis = now))
        assertTrue(WhatsNewPolicy.inviteSupport(lastInviteMillis = now - 30 * day, nowMillis = now))
    }
}
