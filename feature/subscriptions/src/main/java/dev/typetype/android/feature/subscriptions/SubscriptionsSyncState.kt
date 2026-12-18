package dev.typetype.android.feature.subscriptions

import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.domain.library.LibraryCollectionSyncState
import dev.typetype.android.domain.subscriptions.SubscriptionsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SubscriptionsSyncStatus(
    private val repository: SubscriptionsRepository,
    private val errorMapper: UserErrorMapper,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<SubscriptionsState>,
) {
    fun observe() {
        scope.launch {
            repository.observeSyncState().collect { sync -> state.update { it.withSyncState(sync, errorMapper) } }
        }
    }

    fun retry() {
        scope.launch {
            repository.retryPendingWrites().onFailure { failure ->
                val details = errorMapper.details(failure, R.string.library_changes_sync_failed)
                state.update { it.copy(syncErrorMessage = details.message, syncRequestId = details.requestId) }
            }
        }
    }
}

internal fun SubscriptionsState.withSyncState(
    sync: LibraryCollectionSyncState?,
    errorMapper: UserErrorMapper,
): SubscriptionsState {
    val failure = sync?.takeIf { it.failedWriteCount > 0 }?.let {
        errorMapper.message(
            failureCode = it.writeFailureCode,
            statusCode = it.writeFailureStatusCode,
            fallbackRes = R.string.library_changes_sync_failed,
        )
    }
    return copy(
        syncErrorMessage = failure,
        syncRequestId = sync?.writeRequestId,
        lastSuccessfulSyncAtMillis = sync?.lastSuccessAtMillis,
        pendingWriteCount = sync?.pendingWriteCount ?: 0,
        failedWriteCount = sync?.failedWriteCount ?: 0,
    )
}
