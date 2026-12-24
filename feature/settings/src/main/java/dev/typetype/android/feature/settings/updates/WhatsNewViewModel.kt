package dev.typetype.android.feature.settings.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.appupdate.WhatsNew
import dev.typetype.android.domain.appupdate.WhatsNewRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class WhatsNewViewModel @Inject constructor(private val repository: WhatsNewRepository) : ViewModel() {
    private val _whatsNew = MutableStateFlow<WhatsNew?>(null)
    val whatsNew: StateFlow<WhatsNew?> = _whatsNew.asStateFlow()

    init {
        viewModelScope.launch { _whatsNew.value = repository.pending() }
    }

    fun close() {
        val shown = _whatsNew.value ?: return
        _whatsNew.value = null
        viewModelScope.launch { repository.markSeen(supportInvited = shown.inviteSupport) }
    }
}
