package dev.typetype.android.feature.search

sealed interface SearchAction {
    data class OnQueryChange(val query: String) : SearchAction
    data object OnSearch : SearchAction
    data class OnSuggestionClick(val query: String) : SearchAction
    data object OnClearQuery : SearchAction
    data class OnServiceSelect(val service: Int) : SearchAction
    data object OnTwitchSelect : SearchAction
    data class OnContentFilterSelect(val value: String?) : SearchAction
    data class OnFilterToggle(val groupKey: String, val optionValue: String) : SearchAction
    data object OnResetFilters : SearchAction
    data object OnLoadMore : SearchAction
    data object OnClearHistory : SearchAction
    data class OnHistoryEntryClick(val query: String) : SearchAction
}
