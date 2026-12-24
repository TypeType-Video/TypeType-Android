package dev.typetype.android.core.ui.player

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/** Where on screen the last touched video image was, so the player can grow out of it. */
@Stable
class VideoOpenOrigin {
    private var bounds: Rect? = null
    private var imageUrl: String? = null
    private var title: String? = null
    private var cornerPx: Float = 0f
    private var markedAt: Long = 0L

    fun mark(bounds: Rect, imageUrl: String?, title: String?, cornerPx: Float) {
        this.bounds = bounds
        this.imageUrl = imageUrl
        this.title = title
        this.cornerPx = cornerPx
        markedAt = SystemClock.uptimeMillis()
    }

    /** The origin of a touch that just happened; an older one belongs to another gesture. */
    fun take(): Departure? {
        val from = bounds ?: return null
        bounds = null
        if (SystemClock.uptimeMillis() - markedAt > FRESH_MILLIS || from.isEmpty) return null
        return Departure(from, imageUrl, title, cornerPx)
    }

    data class Departure(val bounds: Rect, val imageUrl: String?, val title: String?, val cornerPx: Float)

    private companion object {
        const val FRESH_MILLIS = 1_500L
    }
}

// Outside the shell of the app nobody takes the mark: a card there simply opens without the flight.
val LocalVideoOpenOrigin = staticCompositionLocalOf { VideoOpenOrigin() }
