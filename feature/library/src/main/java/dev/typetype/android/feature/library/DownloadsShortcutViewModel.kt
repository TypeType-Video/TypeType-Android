package dev.typetype.android.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.download.DownloadRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The library shows the way to the downloads only to someone who has some: the list is read from the device. */
@HiltViewModel
class DownloadsShortcutViewModel @Inject constructor(downloads: DownloadRepository) : ViewModel() {
    val hasDownloads = downloads.observeDownloads()
        .map { it.isNotEmpty() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
