package dev.typetype.android.data.actions

import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.account.AccountScopedValue
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.actions.VideoMarks
import dev.typetype.android.domain.navigation.canonicalVideoIdentity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update

/**
 * The server leaves hidden videos out of the lists it sends, so only those hidden since the last load are kept here.
 */
@Singleton
class VideoMarksStore @Inject constructor(private val activeAccountScope: ActiveAccountScope) {
    private val state = MutableStateFlow<AccountScopedValue<VideoMarks>?>(null)

    fun observe(): Flow<VideoMarks> = combine(activeAccountScope.observe(), state) { scope, held ->
        held?.takeIf { it.scope == scope }?.value ?: VideoMarks()
    }.distinctUntilChanged()

    fun replaceDisliked(scope: AccountScope, videoUrls: List<String>) = change(scope) {
        it.copy(disliked = videoUrls.mapTo(mutableSetOf(), ::canonicalVideoIdentity))
    }

    fun setDisliked(scope: AccountScope, videoUrl: String, disliked: Boolean) = change(scope) {
        it.copy(disliked = it.disliked.with(videoUrl, disliked))
    }

    fun setHidden(scope: AccountScope, videoUrl: String, place: HiddenPlace, hidden: Boolean) = change(scope) {
        it.copy(hidden = it.hidden + (place to it.hiddenFrom(place).with(videoUrl, hidden)))
    }

    private fun change(scope: AccountScope, transform: (VideoMarks) -> VideoMarks) = state.update { held ->
        AccountScopedValue(scope, transform(held?.takeIf { it.scope == scope }?.value ?: VideoMarks()))
    }

    private fun Set<String>.with(videoUrl: String, present: Boolean): Set<String> {
        val identity = canonicalVideoIdentity(videoUrl)
        return if (present) this + identity else this - identity
    }
}
