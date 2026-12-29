package dev.typetype.android.feature.home

import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.usersettings.UserSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelServerChangeTest {
    @Test
    fun refreshesOnlyWhenTheActiveInstanceChanges() {
        val original = server("instance-a")

        assertTrue(shouldRefreshHomeForServer(null, original))
        assertFalse(shouldRefreshHomeForServer(original.id, original.copy(version = "1.10.0")))
        assertFalse(shouldRefreshHomeForServer(original.id, null))
        assertTrue(shouldRefreshHomeForServer(null, original))
        assertTrue(shouldRefreshHomeForServer(original.id, server("instance-b")))
    }

    @Test
    fun refreshesWhenTheDefaultServiceChangesOnAKnownInstance() {
        val instance = server("instance-a")

        assertTrue(shouldRefreshHomeForService(0, 1000, instance))
        assertFalse(shouldRefreshHomeForService(1000, 1000, instance))
        assertFalse(shouldRefreshHomeForService(0, 1000, null))
    }

    @Test
    fun refreshesWhenTheMusicChoiceChangesButNotWhenItIsFirstRead() {
        val shown = UserSettings(supportsHideMusicOnHome = true)
        val hidden = shown.copy(hideMusicOnHome = true)

        assertTrue(musicChoiceChanged(shown, hidden))
        assertTrue(musicChoiceChanged(hidden, shown))
        assertFalse(musicChoiceChanged(hidden, hidden))
        assertFalse(musicChoiceChanged(UserSettings(), hidden))
    }

    private fun server(id: String) = Server(
        id = id,
        baseUrl = "https://example.test/api/",
        displayName = "TypeType",
        addedAt = 1L,
    )
}
