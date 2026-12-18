package dev.typetype.android.feature.subscriptions

import dev.typetype.android.domain.feed.SubscriptionsPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest

// Looks for newer videos while the feed is on screen: at once when the user comes back to it, every few seconds while
// Server refreshes the feed, then at the rhythm Server refreshes it.
internal class SubscriptionsWatch(
    private val clock: () -> Long = System::currentTimeMillis,
    private val load: suspend () -> Result<SubscriptionsPage>,
) {
    private data class Answer(val atMillis: Long, val refreshing: Boolean, val count: Int)

    private val last = MutableStateFlow<Answer?>(null)

    fun answered(refreshing: Boolean) {
        last.value = Answer(clock(), refreshing, (last.value?.count ?: 0) + 1)
    }

    // accept answers false when the page came at a bad time, and is asked again shortly.
    suspend fun run(accept: suspend (SubscriptionsPage) -> Boolean) {
        last.collectLatest { answer ->
            if (answer == null) return@collectLatest
            delay(answer.untilNextCheck())
            val page = load().getOrNull()
            val accepted = page == null || accept(page)
            answered(refreshing = page?.refreshing == true || !accepted)
        }
    }

    private fun Answer.untilNextCheck(): Long {
        val age = clock() - atMillis
        return when {
            refreshing -> POLL_MILLIS
            age in 0 until COMING_BACK_MILLIS -> CHECK_MILLIS - age
            else -> 0L
        }
    }

    private companion object {
        const val POLL_MILLIS = 2_000L
        const val COMING_BACK_MILLIS = 60_000L
        const val CHECK_MILLIS = 12 * 60_000L
    }
}
