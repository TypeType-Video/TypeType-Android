package dev.typetype.android.feature.settings.updates

import dev.typetype.android.feature.settings.updates.ReleaseNotesBlock.Bullet
import dev.typetype.android.feature.settings.updates.ReleaseNotesBlock.Heading
import dev.typetype.android.feature.settings.updates.ReleaseNotesBlock.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesOutlineTest {
    @Test
    fun blocksGoUnderTheHeadingAboveThem() {
        val outline = listOf(
            Paragraph("A full redesign."),
            Heading("Shorts"),
            Bullet("Touch to pause."),
            Bullet("Hold to speed up."),
            Heading("Empty"),
            Heading("Fixes"),
            Bullet("No blank pictures."),
        ).outline()

        assertEquals(listOf(Paragraph("A full redesign.")), outline.intro)
        assertEquals(
            listOf(
                ReleaseNotesSection("Shorts", listOf(Bullet("Touch to pause."), Bullet("Hold to speed up."))),
                ReleaseNotesSection("Fixes", listOf(Bullet("No blank pictures."))),
            ),
            outline.sections,
        )
    }

    @Test
    fun notesWithoutHeadingStayInTheIntro() {
        val outline = listOf(Paragraph("Fixes."), Bullet("One.")).outline()

        assertEquals(2, outline.intro.size)
        assertTrue(outline.sections.isEmpty())
    }

    @Test
    fun onlyLongNotesFold() {
        val six = List(6) { Bullet("$it") }

        assertFalse((listOf(Heading("Fixes")) + six + six).outline().folds)
        assertFalse((listOf(Heading("New")) + six.take(3) + Heading("Fixes") + six.take(3)).outline().folds)
        assertTrue((listOf(Heading("New")) + six + Heading("Fixes") + six).outline().folds)
    }
}
