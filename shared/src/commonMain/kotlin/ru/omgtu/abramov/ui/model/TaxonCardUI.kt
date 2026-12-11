package ru.omgtu.abramov.ui.model

import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.utils.displayTaxonName
import ru.omgtu.abramov.utils.displayTaxonNumber

data class TaxonCardUi(
    val key: Int,
    val name: String,
    val number: String,
    val ranks: List<RankUi>,
    val isFavorite: Boolean = false,
)

fun Taxon.toCardUi(isFavorite: Boolean = false): TaxonCardUi = TaxonCardUi(
    key = key,
    name = displayTaxonName(scientificName),
    number = displayTaxonNumber(key),
    ranks = listOf(rank.toUi()),
    isFavorite = isFavorite,
)

fun List<Taxon>.toCardsUi(favoriteKeys: Set<Int> = emptySet()): List<TaxonCardUi> =
    map { it.toCardUi(isFavorite = it.key in favoriteKeys) }
