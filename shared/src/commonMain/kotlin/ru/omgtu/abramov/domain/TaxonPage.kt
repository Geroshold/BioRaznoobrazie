package ru.omgtu.abramov.domain

data class TaxonPage(
    val items: List<Taxon>,
    val endOfRecords: Boolean,
    val fromCache: Boolean = false,
)

data class TaxonDetailResult(
    val taxon: Taxon?,
    val fromCache: Boolean = false,
)
