package ru.omgtu.abramov.ui.detail

import ru.omgtu.abramov.ui.model.TaxonDetailUi

sealed interface TaxonDetailState {
    data object Loading : TaxonDetailState
    data object NotFound : TaxonDetailState
    data class Error(val throwable: Throwable) : TaxonDetailState
    data class Content(
        val taxon: TaxonDetailUi,
        val fromCache: Boolean = false,
        val isFavorite: Boolean = false,
    ) : TaxonDetailState
}
