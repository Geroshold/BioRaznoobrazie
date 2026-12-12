package ru.omgtu.abramov.data.cache

import kotlinx.serialization.Serializable
import ru.omgtu.abramov.domain.Rank
import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.domain.TaxonPage

@Serializable
data class CachedTaxonDto(
    val key: Int,
    val scientificName: String,
    val canonicalName: String? = null,
    val rank: String = Rank.SPECIES.name,
    val parentKey: Int? = null,
    val numDescendants: Int = 0,
    val kingdom: String? = null,
    val phylum: String? = null,
    val description: String? = null,
)

@Serializable
data class CachedTaxonPageDto(
    val items: List<CachedTaxonDto>,
    val endOfRecords: Boolean = false,
)

fun Taxon.toCachedDto(): CachedTaxonDto = CachedTaxonDto(
    key = key,
    scientificName = scientificName,
    canonicalName = canonicalName,
    rank = rank.name,
    parentKey = parentKey,
    numDescendants = numDescendants,
    kingdom = kingdom,
    phylum = phylum,
    description = description,
)

fun CachedTaxonDto.toDomain(): Taxon = Taxon(
    key = key,
    scientificName = scientificName,
    canonicalName = canonicalName,
    rank = Rank.entries.find { it.name == rank } ?: Rank.SPECIES,
    parentKey = parentKey,
    numDescendants = numDescendants,
    kingdom = kingdom,
    phylum = phylum,
    description = description,
)

fun TaxonPage.toCachedDto(): CachedTaxonPageDto = CachedTaxonPageDto(
    items = items.map { it.toCachedDto() },
    endOfRecords = endOfRecords,
)

fun CachedTaxonPageDto.toDomain(fromCache: Boolean): TaxonPage = TaxonPage(
    items = items.map { it.toDomain() },
    endOfRecords = endOfRecords,
    fromCache = fromCache,
)
