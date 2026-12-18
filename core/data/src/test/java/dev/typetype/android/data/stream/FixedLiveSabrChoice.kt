package dev.typetype.android.data.stream

import dev.typetype.android.domain.stream.Stream

internal class FixedLiveSabrChoice(private val prefersSabr: Boolean) : LiveSabrChoice {
    override fun prefersSabr(stream: Stream): Boolean = prefersSabr
}
