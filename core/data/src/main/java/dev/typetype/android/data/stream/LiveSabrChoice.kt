package dev.typetype.android.data.stream

import dev.typetype.android.domain.stream.Stream

// A running YouTube live comes with both its HLS playlist, which stops at 1080p, and its SABR formats.
interface LiveSabrChoice {
    fun prefersSabr(stream: Stream): Boolean
}
