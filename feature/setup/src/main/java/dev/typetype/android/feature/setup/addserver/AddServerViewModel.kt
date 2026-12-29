package dev.typetype.android.feature.setup.addserver

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.data.setup.LocalNetworkTargetResolver
import dev.typetype.android.core.ui.error.UserErrorDetails
import dev.typetype.android.domain.auth.AuthRepository
import dev.typetype.android.domain.setup.ProbeResult
import dev.typetype.android.domain.setup.ServerAddress
import dev.typetype.android.domain.setup.SetupRepository
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AddServerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val errorMapper: UserErrorMapper,
    private val setupRepository: SetupRepository,
    private val authRepository: AuthRepository,
    private val localNetworkTargetResolver: LocalNetworkTargetResolver,
) : ViewModel() {
    private val _state = MutableStateFlow(AddServerState())
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<AddServerEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    private var checkJob: Job? = null
    private var answer: ProbeResult? = null
    private var savedServerId: String? = null

    fun onAction(action: AddServerAction) {
        when (action) {
            is AddServerAction.OnUrlChange -> {
                answer = null
                savedServerId = null
                _state.update { AddServerState(url = action.url) }
                checkWhileTyping(action.url, action.localPermissionRequired)
            }
            is AddServerAction.OnAllowCleartextHttpChange -> _state.update {
                it.copy(allowCleartextHttp = action.allowed)
            }
            is AddServerAction.OnConnectRequested -> checkLocalNetworkAccess(action.permissionRequired)
            AddServerAction.OnContinueAsGuestClick -> continueAsGuest()
            AddServerAction.OnLocalNetworkPermissionGranted ->
                checkLocalNetworkAccess(permissionRequired = false)
            is AddServerAction.OnLocalNetworkPermissionDenied -> _state.update {
                it.copy(
                    isConnecting = false,
                    localNetworkPermissionDenied = true,
                    localNetworkPermissionPermanentlyDenied = action.permanently,
                    errorMessage = null,
                    errorRequestId = null,
                )
            }
            AddServerAction.OnBackClick -> emit(AddServerEvent.NavigateBack)
        }
    }

    // Quiet on purpose: an address that does not answer while it is being typed is not an error yet. Plain HTTP and
    // local addresses that need a permission wait for the button, where the person agrees to them.
    private fun checkWhileTyping(typedUrl: String, localPermissionRequired: Boolean) {
        checkJob?.cancel()
        if (!addressLooksComplete(typedUrl) || ServerAddress.usesCleartextHttp(typedUrl)) return
        checkJob = viewModelScope.launch {
            delay(TYPING_PAUSE_MS)
            if (localPermissionRequired && localNetworkTargetResolver.requiresPermission(typedUrl)) return@launch
            _state.update { it.copy(isChecking = true) }
            val probe = setupRepository.probeServer(typedUrl, allowCleartextHttp = false).getOrNull()
            ensureActive()
            answer = probe
            _state.update {
                it.copy(isChecking = false, notFound = probe == null, found = probe?.toFoundInstance())
            }
        }
    }

    private fun checkLocalNetworkAccess(permissionRequired: Boolean) {
        if (_state.value.isConnecting) return
        val typedUrl = _state.value.url
        _state.update {
            it.copy(
                isConnecting = true,
                errorMessage = null,
                errorRequestId = null,
                localNetworkPermissionDenied = false,
            )
        }
        viewModelScope.launch {
            val localTarget = localNetworkTargetResolver.requiresPermission(typedUrl)
            if (localTarget && permissionRequired) {
                val permanentlyDenied = _state.value.localNetworkPermissionPermanentlyDenied
                _state.update {
                    it.copy(
                        isConnecting = false,
                        localNetworkPermissionDenied = permanentlyDenied,
                    )
                }
                if (!permanentlyDenied) {
                    eventsChannel.send(AddServerEvent.RequestLocalNetworkPermission)
                }
            } else {
                connect(allowCleartextHttp = _state.value.allowCleartextHttp)
            }
        }
    }

    private fun connect(allowCleartextHttp: Boolean) {
        val typedUrl = _state.value.url
        val inputError = when {
            typedUrl.isBlank() -> R.string.setup_enter_server_url
            !allowCleartextHttp && ServerAddress.usesCleartextHttp(typedUrl) -> R.string.setup_cleartext_not_allowed
            else -> null
        }
        if (inputError != null) {
            _state.update {
                it.copy(isConnecting = false, errorMessage = context.getString(inputError), errorRequestId = null)
            }
            return
        }
        checkJob?.cancel()
        _state.update {
            it.copy(
                isChecking = false,
                notFound = false,
                isConnecting = true,
                errorMessage = null,
                errorRequestId = null,
                localNetworkPermissionDenied = false,
                localNetworkPermissionPermanentlyDenied = false,
            )
        }
        viewModelScope.launch {
            // The answer received while typing is reused: continuing costs the instance no second request.
            val probed = answer?.let { Result.success(it) } ?: setupRepository.probeServer(typedUrl, allowCleartextHttp)
            probed.fold(
                onSuccess = { probe ->
                    answer = probe
                    val serverId = save(probe)
                    _state.update { it.copy(isConnecting = false, found = probe.toFoundInstance()) }
                    emit(AddServerEvent.NavigateToLogin(serverId = serverId))
                },
                onFailure = { throwable -> fail(errorMapper.details(throwable, R.string.setup_server_unreachable)) },
            )
        }
    }

    private fun continueAsGuest() {
        val probe = answer ?: return
        if (_state.value.isConnecting) return
        checkJob?.cancel()
        _state.update { it.copy(isConnecting = true, errorMessage = null, errorRequestId = null) }
        viewModelScope.launch {
            authRepository.loginAsGuest(save(probe)).fold(
                onSuccess = {
                    _state.update { it.copy(isConnecting = false) }
                    emit(AddServerEvent.NavigateToHome)
                },
                onFailure = { throwable ->
                    fail(errorMapper.authenticationDetails(throwable, R.string.login_guest_failed))
                },
            )
        }
    }

    private suspend fun save(probe: ProbeResult): String =
        savedServerId ?: probe.toServer().also {
            setupRepository.persistServer(it)
            savedServerId = it.id
        }.id

    private fun fail(details: UserErrorDetails) {
        _state.update {
            it.copy(isConnecting = false, errorMessage = details.message, errorRequestId = details.requestId)
        }
    }

    private fun emit(event: AddServerEvent) {
        viewModelScope.launch { eventsChannel.send(event) }
    }
}

private const val TYPING_PAUSE_MS = 800L
