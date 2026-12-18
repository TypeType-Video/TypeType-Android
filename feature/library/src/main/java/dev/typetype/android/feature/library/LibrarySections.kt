package dev.typetype.android.feature.library

import dev.typetype.android.domain.library.LibrarySectionSetting

data class LibrarySection(val tab: LibraryTab, val visible: Boolean)

// Ids shared with the other clients through the server, so they never follow a rename of the enum.
internal val LibraryTab.layoutId: String
    get() = when (this) {
        LibraryTab.History -> "history"
        LibraryTab.Favorites -> "favorites"
        LibraryTab.WatchLater -> "watch-later"
        LibraryTab.Playlists -> "playlists"
        LibraryTab.SavedPlaylists -> "saved-playlists"
    }

/**
 * Orders the sections as saved. Sections the layout does not name, such as one a newer version added, come last and
 * stay visible; a layout that hides everything shows the first section anyway.
 */
internal fun arrangeLibrarySections(saved: List<LibrarySectionSetting>): List<LibrarySection> {
    val byId = LibraryTab.entries.associateBy { it.layoutId }
    val known = saved.distinctBy { it.id }.mapNotNull { setting ->
        byId[setting.id]?.let { LibrarySection(it, setting.visible) }
    }
    val named = known.mapTo(HashSet()) { it.tab }
    val sections = known + LibraryTab.entries.filterNot { it in named }.map { LibrarySection(it, visible = true) }
    return if (sections.any { it.visible }) sections else sections.mapIndexed { i, s -> s.copy(visible = i == 0) }
}

internal fun List<LibrarySection>.visibleTabs(): List<LibraryTab> = filter { it.visible }.map { it.tab }

internal fun List<LibrarySection>.toSettings(): List<LibrarySectionSetting> =
    map { LibrarySectionSetting(it.tab.layoutId, it.visible) }

/** Puts back the saved sections this app does not have, such as the iOS downloads, each after the one it followed. */
internal fun List<LibrarySectionSetting>.withSectionsOfOtherApps(
    saved: List<LibrarySectionSetting>,
): List<LibrarySectionSetting> {
    val own = LibraryTab.entries.mapTo(HashSet()) { it.layoutId }
    val merged = toMutableList()
    val previous = saved.distinctBy { it.id }
    previous.forEachIndexed { index, setting ->
        if (setting.id !in own) {
            val before = previous.getOrNull(index - 1)?.id
            merged.add(merged.indexOfFirst { it.id == before } + 1, setting)
        }
    }
    return merged
}

internal fun List<LibrarySection>.moved(from: Int, to: Int): List<LibrarySection> {
    if (to !in indices || from == to) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

internal fun List<LibrarySection>.toggled(index: Int): List<LibrarySection> {
    val next = mapIndexed { i, s -> if (i == index) s.copy(visible = !s.visible) else s }
    return if (next.any { it.visible }) next else this
}

internal fun defaultLibrarySections(): List<LibrarySection> = LibraryTab.entries.map { LibrarySection(it, true) }
