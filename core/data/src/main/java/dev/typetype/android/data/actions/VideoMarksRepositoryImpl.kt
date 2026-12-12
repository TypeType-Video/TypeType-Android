package dev.typetype.android.data.actions

import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.library.local.HistoryDao
import dev.typetype.android.data.network.TypeTypeApiHolder
import dev.typetype.android.data.network.dto.HiddenVideoRequest
import dev.typetype.android.data.network.requireSuccessfulResponse
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.actions.VideoMarks
import dev.typetype.android.domain.actions.VideoMarksRepository
import dev.typetype.android.domain.navigation.canonicalVideoIdentity
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class VideoMarksRepositoryImpl @Inject constructor(
    private val apiHolder: TypeTypeApiHolder,
    private val activeAccountScope: ActiveAccountScope,
    private val historyDao: HistoryDao,
    private val store: VideoMarksStore,
) : VideoMarksRepository {
    override fun observe(): Flow<VideoMarks> = store.observe()

    override suspend fun refresh(): Result<Unit> = suspendRunCatching {
        val scope = activeAccountScope.require()
        val response = withContext(Dispatchers.IO) { apiHolder.require(scope).dislikes() }
        // A server older than 1.23 has no dislikes.
        if (response.code() == NOT_FOUND) return@suspendRunCatching
        response.requireSuccessfulResponse()
        activeAccountScope.verify(scope)
        store.replaceDisliked(scope, response.body().orEmpty().map { it.videoUrl })
    }

    override suspend fun setDisliked(videoUrl: String, disliked: Boolean): Result<Unit> = suspendRunCatching {
        val scope = activeAccountScope.require()
        val url = canonicalVideoIdentity(videoUrl)
        val response = withContext(Dispatchers.IO) {
            val api = apiHolder.require(scope)
            if (disliked) api.addDislike(url) else api.removeDislike(url)
        }
        if (disliked || response.code() != NOT_FOUND) response.requireSuccessfulResponse()
        store.setDisliked(scope, url, disliked)
    }

    override suspend fun setHidden(videoUrl: String, place: HiddenPlace, hidden: Boolean): Result<Unit> =
        suspendRunCatching {
            val scope = activeAccountScope.require()
            withContext(Dispatchers.IO) {
                apiHolder.require(scope).setHiddenVideo(HiddenVideoRequest(videoUrl, place.wire, hidden))
            }.requireSuccessfulResponse()
            if (place == HiddenPlace.Continue) {
                historyDao.setHiddenFromContinue(scope.serverId, scope.accountId, videoUrl, hidden)
            }
            store.setHidden(scope, videoUrl, place, hidden)
        }

    private val HiddenPlace.wire: String
        get() = when (this) {
            HiddenPlace.Continue -> "continue"
            HiddenPlace.Subscriptions -> "subscriptions"
        }

    private companion object {
        const val NOT_FOUND = 404
    }
}
