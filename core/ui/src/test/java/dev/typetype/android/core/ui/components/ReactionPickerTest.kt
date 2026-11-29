package dev.typetype.android.core.ui.components

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReactionPickerTest {
    @Test
    fun neverShowsTheSameReactionTwiceInARow() {
        val picker = ReactionPicker(Random(7))
        ReactionKind.entries.forEach { kind ->
            var last = picker.pick(kind)
            repeat(200) {
                val next = picker.pick(kind)
                assertNotEquals(last, next)
                assertTrue(next in kind.pictures)
                last = next
            }
        }
    }

    @Test
    fun everyReactionOfAKindComesUp() {
        val picker = ReactionPicker(Random(11))
        ReactionKind.entries.forEach { kind ->
            val seen = List(60) { picker.pick(kind) }.toSet()
            assertEquals(kind.pictures.toSet(), seen)
        }
    }
}
