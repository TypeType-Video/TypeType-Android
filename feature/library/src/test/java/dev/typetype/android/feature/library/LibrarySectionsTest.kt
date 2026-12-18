package dev.typetype.android.feature.library

import dev.typetype.android.domain.library.LibrarySectionSetting
import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySectionsTest {
    @Test
    fun `keeps the default order without a saved layout`() {
        assertEquals(LibraryTab.entries, arrangeLibrarySections(emptyList()).visibleTabs())
    }

    @Test
    fun `follows the saved order and hides what the viewer hid`() {
        val sections = arrangeLibrarySections(
            listOf(
                LibrarySectionSetting("watch-later", true),
                LibrarySectionSetting("history", false),
                LibrarySectionSetting("unknown", true),
            ),
        )
        assertEquals(
            listOf(LibraryTab.WatchLater, LibraryTab.Favorites, LibraryTab.Playlists, LibraryTab.SavedPlaylists),
            sections.visibleTabs(),
        )
        assertEquals(LibraryTab.History, sections[1].tab)
    }

    @Test
    fun `shows the first section when everything is hidden`() {
        val saved = LibraryTab.entries.map { LibrarySectionSetting(it.layoutId, false) }
        assertEquals(listOf(LibraryTab.History), arrangeLibrarySections(saved).visibleTabs())
    }

    @Test
    fun `never hides the last visible section`() {
        val one = defaultLibrarySections().mapIndexed { i, s -> s.copy(visible = i == 2) }
        assertEquals(one, one.toggled(2))
        assertEquals(listOf(LibraryTab.Favorites, LibraryTab.WatchLater), one.toggled(1).visibleTabs())
    }

    @Test
    fun `moves within the list only`() {
        val sections = defaultLibrarySections()
        assertEquals(sections, sections.moved(0, -1))
        assertEquals(LibraryTab.Favorites, sections.moved(1, 0).first().tab)
        assertEquals(sections.toSettings().map { it.id }, listOf("history", "favorites", "watch-later", "playlists", "saved-playlists"))
    }

    @Test
    fun `keeps the sections of other apps where they were`() {
        val saved = listOf(
            LibrarySectionSetting("downloads", true),
            LibrarySectionSetting("history", true),
            LibrarySectionSetting("playlists", true),
            LibrarySectionSetting("offline", false),
            LibrarySectionSetting("podcasts", true),
        )
        val edited = arrangeLibrarySections(saved).moved(1, 0).toSettings()
        val merged = edited.withSectionsOfOtherApps(saved)
        assertEquals(
            listOf("downloads", "playlists", "offline", "podcasts", "history", "favorites", "watch-later", "saved-playlists"),
            merged.map { it.id },
        )
        assertEquals(false, merged.first { it.id == "offline" }.visible)
        assertEquals(edited, edited.withSectionsOfOtherApps(emptyList()))
    }
}
