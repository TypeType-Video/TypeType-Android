package dev.typetype.android.feature.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.remote.RemoteControlRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class TvPresenceViewModel @Inject constructor(repository: RemoteControlRepository) : ViewModel() {
    val known = repository.tvKnown.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
