package dev.typetype.android.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.library.LibraryLayoutRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LibrarySectionsViewModel @Inject constructor(
    private val repository: LibraryLayoutRepository,
) : ViewModel() {
    val sections: StateFlow<List<LibrarySection>?> = repository.observe()
        .map(::arrangeLibrarySections)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { repository.refresh() }
    }

    fun save(sections: List<LibrarySection>) {
        viewModelScope.launch {
            repository.save(sections.toSettings().withSectionsOfOtherApps(repository.observe().first()))
        }
    }
}
