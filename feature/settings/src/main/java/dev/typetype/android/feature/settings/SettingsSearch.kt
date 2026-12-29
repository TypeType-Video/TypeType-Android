package dev.typetype.android.feature.settings

import java.text.Normalizer

/** A page as the search reads it: its name, the words that describe it and the settings found inside. */
internal data class SearchablePage(
    val title: String,
    val words: String,
    val settings: List<String>,
    val open: () -> Unit,
)

/** A line of the answer: a page, or a setting with the page it is on. Both open the page. */
internal data class SettingsHit(val title: String, val page: String?, val open: () -> Unit)

/** Pages whose name or description matches come first, then the settings found inside pages. */
internal fun searchSettings(query: String, pages: List<SearchablePage>): List<SettingsHit> {
    val wanted = query.folded()
    if (wanted.isEmpty()) return emptyList()
    val byPage = pages.filter { wanted in it.title.folded() || wanted in it.words.folded() }
        .map { SettingsHit(title = it.title, page = null, open = it.open) }
    val bySetting = pages.flatMap { page ->
        page.settings.distinct()
            .filter { wanted in it.folded() }
            .map { SettingsHit(title = it, page = page.title, open = page.open) }
    }
    return byPage + bySetting
}

/** Lower case and without accents, so that "telechargement" finds "Téléchargements". */
private fun String.folded(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(COMBINING_MARKS, "")

private val COMBINING_MARKS = Regex("\\p{Mn}+")
