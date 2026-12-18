package dev.typetype.android.feature.settings.updates

data class AppUpdateDownload(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val bytesPerSecond: Long? = null,
) {
    val fraction: Float
        get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

    val secondsLeft: Long?
        get() = bytesPerSecond?.takeIf { it > 0 }?.let { (totalBytes - downloadedBytes).coerceAtLeast(0) / it }
}

// Turns the bytes of a download into a few readable updates a second, with a speed that does not jump around.
// The sampling and smoothing come from the MicroG RE updater by Morphe:
// https://github.com/MorpheApp/MicroG-RE, Copyright (C) 2026 Morphe, Apache License 2.0.
internal class AppUpdateDownloadPace(private val clock: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private var sampledAt = 0L
    private var sampledBytes = -1L
    private var shownAt = 0L
    private var rate: Double? = null

    fun next(downloadedBytes: Long, totalBytes: Long): AppUpdateDownload? {
        val now = clock()
        if (sampledBytes < 0) {
            sampledAt = now
            sampledBytes = downloadedBytes
        } else {
            if (now - sampledAt >= SAMPLE_MILLIS) {
                val instant = (downloadedBytes - sampledBytes) * 1_000.0 / (now - sampledAt)
                rate = rate?.let { it * KEPT + instant * (1 - KEPT) } ?: instant
                sampledAt = now
                sampledBytes = downloadedBytes
            }
            if (now - shownAt < SHOWN_MILLIS && downloadedBytes < totalBytes) return null
        }
        shownAt = now
        return AppUpdateDownload(downloadedBytes, totalBytes, rate?.toLong())
    }

    private companion object {
        const val SAMPLE_MILLIS = 500L
        const val SHOWN_MILLIS = 200L
        const val KEPT = 0.7
    }
}
