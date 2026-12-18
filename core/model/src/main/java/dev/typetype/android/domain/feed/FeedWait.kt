package dev.typetype.android.domain.feed

// How far the server is with the first subscription feed of an account, and whether YouTube refuses it for now.
data class FeedWait(val channels: Int, val elapsedMillis: Long, val remainingMillis: Long, val held: Boolean) {
    // A wait of a few seconds keeps its grey cards.
    val isLong: Boolean
        get() = held || elapsedMillis >= SURELY_LONG_MILLIS || elapsedMillis >= SHORT_MILLIS && remainingMillis >= NEARLY_DONE_MILLIS

    val secondsLeft: Int
        get() = ((remainingMillis + STEP_MILLIS - 1) / STEP_MILLIS * STEP_MILLIS / 1_000).toInt()

    private companion object {
        const val SHORT_MILLIS = 3_000L
        const val SURELY_LONG_MILLIS = 5_000L
        const val NEARLY_DONE_MILLIS = 2_000L
        const val STEP_MILLIS = 5_000L
    }
}
