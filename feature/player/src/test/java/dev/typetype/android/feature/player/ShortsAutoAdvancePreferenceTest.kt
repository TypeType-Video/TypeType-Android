package dev.typetype.android.feature.player

import dev.typetype.android.data.network.PlaybackNetworkState
import dev.typetype.android.domain.preferences.PreferencesRepository
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.domain.usersettings.UserSettingsRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShortsAutoAdvancePreferenceTest {
    @Test
    fun theChoiceIsShownAtOnceAndKeptWithTheAccount() = runTest {
        val server = FakeSettings(Result.success(Unit))
        val shown = choose(server, enabled = false)

        assertEquals(listOf(false), shown)
        assertEquals(false, server.settings.shortsAutoAdvance)
    }

    @Test
    fun aRefusedChoiceGoesBack() = runTest {
        assertEquals(listOf(false, true), choose(FakeSettings(Result.failure(IllegalStateException())), enabled = false))
    }

    private fun TestScope.choose(server: UserSettingsRepository, enabled: Boolean): List<Boolean> {
        val local = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PreferencesRepository::class.java)) { _, _, _ ->
            emptyFlow<Nothing>()
        } as PreferencesRepository
        val shown = mutableListOf<Boolean>()
        val network = MutableStateFlow(PlaybackNetworkState(isAvailable = true, generation = 0))
        PlayerPreferenceCoordinator(local, server, network, emptyFlow(), { null }, this)
            .updateShortsAutoAdvance(enabled, shown::add)
        advanceUntilIdle()
        return shown
    }

    private class FakeSettings(private val answer: Result<Unit>) : UserSettingsRepository {
        var settings = UserSettings()
        override fun observe() = MutableStateFlow(settings)
        override suspend fun current() = Result.success(settings)
        override suspend fun refresh() = Result.success(Unit)
        override suspend fun update(transform: (UserSettings) -> UserSettings) =
            answer.onSuccess { settings = transform(settings) }
    }
}
