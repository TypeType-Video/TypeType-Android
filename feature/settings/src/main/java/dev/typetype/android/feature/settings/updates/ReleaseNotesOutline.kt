package dev.typetype.android.feature.settings.updates

internal data class ReleaseNotesSection(val title: String, val blocks: List<ReleaseNotesBlock>)

internal data class ReleaseNotesOutline(val intro: List<ReleaseNotesBlock>, val sections: List<ReleaseNotesSection>) {
    val folds: Boolean get() = sections.size > 1 && sections.sumOf { it.blocks.size } > MAX_FLAT_BLOCKS

    private companion object {
        const val MAX_FLAT_BLOCKS = 6
    }
}

internal fun List<ReleaseNotesBlock>.outline(): ReleaseNotesOutline {
    val intro = takeWhile { it !is ReleaseNotesBlock.Heading }
    val sections = mutableListOf<ReleaseNotesSection>()
    drop(intro.size).forEach { block ->
        if (block is ReleaseNotesBlock.Heading) {
            sections += ReleaseNotesSection(block.text, emptyList())
        } else {
            val section = sections.removeAt(sections.lastIndex)
            sections += section.copy(blocks = section.blocks + block)
        }
    }
    return ReleaseNotesOutline(intro, sections.filter { it.blocks.isNotEmpty() })
}
