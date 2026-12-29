package dev.typetype.android.feature.player.host

import dev.typetype.android.domain.stream.Stream

// Width over height of the picture, read from the formats the server lists: known before the first picture is decoded.
internal fun Stream.videoAspectRatio(): Float? =
    (sabrVideoStreams + videoOnlyStreams + muxedVideoStreams)
        .firstOrNull { it.width > 0 && it.height > 0 }
        ?.let { it.width.toFloat() / it.height }

// A video taller than wide fills a phone held upright: its fullscreen keeps the screen that way.
internal fun Stream.isTallVideo(): Boolean = videoAspectRatio()?.let { it < 1f } == true
