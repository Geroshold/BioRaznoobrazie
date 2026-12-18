package ru.omgtu.abramov.ui.list

sealed interface TaxonListIntent {
    data class CardClicked(val key: Int) : TaxonListIntent
    data class ToggleFavorite(val key: Int) : TaxonListIntent
    data class ToggleFavoritesFilter(val showFavorites: Boolean) : TaxonListIntent
    data class QueryChanged(val query: String) : TaxonListIntent
    data object ExportFavorites : TaxonListIntent
    data object LoadMore : TaxonListIntent
    data object Retry : TaxonListIntent
    data object Refresh : TaxonListIntent
}
