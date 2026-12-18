package dev.typetype.android.feature.settings.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchLiveAlertsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TwitchLiveAlertsState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val inFlight: Boolean = false,
    val failed: Boolean = false,
)

// Shown only with a linked Twitch account: the server watches the lives of the channels that account follows.
@HiltViewModel
class TwitchLiveAlertsViewModel @Inject constructor(
    private val accounts: TwitchAccountRepository,
    private val alerts: TwitchLiveAlertsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(TwitchLiveAlertsState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            if (accounts.status().getOrNull()?.linked != true) return@launch
            alerts.settings().onSuccess { settings -> _state.update { it.copy(available = true, enabled = settings.enabled) } }
        }
    }

    fun toggle() {
        val current = _state.value
        if (!current.available || current.inFlight) return
        _state.update { it.copy(enabled = !current.enabled, inFlight = true, failed = false) }
        viewModelScope.launch {
            val result = alerts.setEnabled(!current.enabled)
            _state.update {
                it.copy(
                    enabled = if (result.isSuccess) !current.enabled else current.enabled,
                    inFlight = false,
                    failed = result.isFailure,
                )
            }
        }
    }
}
