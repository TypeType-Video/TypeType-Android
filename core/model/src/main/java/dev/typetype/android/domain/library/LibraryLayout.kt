package dev.typetype.android.domain.library

import kotlinx.coroutines.flow.Flow

data class LibrarySectionSetting(val id: String, val visible: Boolean)

/** The Library section order the account saved on the server, shared with the other clients. */
interface LibraryLayoutRepository {
    fun observe(): Flow<List<LibrarySectionSetting>>

    suspend fun refresh(): Result<Unit>

    suspend fun save(sections: List<LibrarySectionSetting>): Result<Unit>
}
