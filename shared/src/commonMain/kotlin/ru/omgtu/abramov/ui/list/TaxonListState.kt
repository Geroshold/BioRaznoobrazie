package ru.omgtu.abramov.ui.list

import ru.omgtu.abramov.ui.model.TaxonCardUi

sealed interface TaxonListState {
    val query: String
    val showFavorites: Boolean
    val favoritesCount: Int
    val supportsFavoritesFilter: Boolean
    val isExporting: Boolean

    data class Loading(
        override val query: String = "",
        override val showFavorites: Boolean = false,
        override val favoritesCount: Int = 0,
        override val supportsFavoritesFilter: Boolean = true,
        override val isExporting: Boolean = false,
    ) : TaxonListState

    data class Error(
        override val query: String = "",
        override val showFavorites: Boolean = false,
        override val favoritesCount: Int = 0,
        override val supportsFavoritesFilter: Boolean = true,
        override val isExporting: Boolean = false,
        val throwable: Throwable,
    ) : TaxonListState

    data class Content(
        override val query: String = "",
        override val showFavorites: Boolean = false,
        override val favoritesCount: Int = 0,
        override val supportsFavoritesFilter: Boolean = true,
        override val isExporting: Boolean = false,
        val allItems: List<TaxonCardUi> = emptyList(),
        val items: List<TaxonCardUi> = emptyList(),
        val isLoadingMore: Boolean = false,
        val loadMoreError: Throwable? = null,
        val endOfRecords: Boolean = false,
        val fromCache: Boolean = false,
    ) : TaxonListState
}
