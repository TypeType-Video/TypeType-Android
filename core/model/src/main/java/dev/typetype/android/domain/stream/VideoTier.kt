package dev.typetype.android.domain.stream

import kotlin.math.abs

private val VIDEO_TIERS = listOf(144, 240, 360, 480, 720, 1080, 1440, 2160, 4320)

// The quality a picture is named after, as YouTube names it: a wide film in 3840x1608 is 2160p, 2048x858 is 1080p
// and a vertical 1080x1920 is 1080p. Raw heights would show a wide 4K film as 1608p and let a 1080p cap pick the
// 1440p picture.
fun videoTier(width: Int, height: Int): Int {
    if (width <= 0 || height <= 0) return height.coerceAtLeast(0)
    val wide = width.toLong() * 9L > height.toLong() * 16L
    val lines = if (wide) width * 9 / 16 else minOf(width, height)
    return VIDEO_TIERS.minBy { abs(it - lines) }
}

val StreamVideoSource.qualityTier: Int
    get() = videoTier(width, height)
