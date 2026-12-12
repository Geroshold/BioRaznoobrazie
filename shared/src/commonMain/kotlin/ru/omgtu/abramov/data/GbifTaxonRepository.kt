package ru.omgtu.abramov.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import ru.omgtu.abramov.core.suspendRunCatching
import ru.omgtu.abramov.data.cache.TaxonCacheStore
import ru.omgtu.abramov.data.network.GbifApi
import ru.omgtu.abramov.data.network.toDomain
import ru.omgtu.abramov.domain.TaxonDetailResult
import ru.omgtu.abramov.domain.TaxonPage
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.utils.stripHtml

class GbifTaxonRepository(
    private val api: GbifApi,
    private val cacheStore: TaxonCacheStore,
    private val favoritesStore: FavoritesStore,
) : TaxonRepository {

    override suspend fun getTaxon(key: Int): Result<TaxonDetailResult> = withContext(Dispatchers.Default) {
        suspendRunCatching {
            val networkResult = suspendRunCatching {
                coroutineScope {
                    val detailDeferred = async { api.getTaxon(key) }
                    val descriptionsDeferred = async { api.getDescriptions(key) }

                    val detailDto = detailDeferred.await().getOrThrow()
                    val rawDescription = descriptionsDeferred.await()
                        .getOrNull()
                        ?.results
                        ?.firstOrNull { !it.description.isNullOrBlank() }
                        ?.description

                    val cleanDescription = rawDescription?.stripHtml()
                    val taxon = detailDto.copy(description = cleanDescription).toDomain()
                    if (taxon != null) {
                        cacheStore.saveTaxon(taxon)
                        favoritesStore.updateIfFavorite(taxon)
                    }
                    TaxonDetailResult(taxon = taxon, fromCache = false)
                }
            }

            networkResult.getOrElse { error ->
                val cached = cacheStore.getTaxon(key) ?: favoritesStore.findByKey(key)
                if (cached != null) {
                    TaxonDetailResult(taxon = cached, fromCache = true)
                } else {
                    throw error
                }
            }
        }
    }

    override suspend fun getTaxonsPage(offset: Int, limit: Int, query: String?): Result<TaxonPage> =
        withContext(Dispatchers.Default) {
            suspendRunCatching {
                val normalizedQuery = query?.trim()?.takeIf { it.isNotEmpty() }
                val networkResult = suspendRunCatching {
                    val pageDto = api.searchTaxons(
                        query = normalizedQuery,
                        offset = offset,
                        limit = limit,
                        rank = null,
                    ).getOrThrow()

                    val page = TaxonPage(
                        items = pageDto.results.toDomain(),
                        endOfRecords = pageDto.endOfRecords,
                        fromCache = false,
                    )
                    if (normalizedQuery == null) {
                        cacheStore.savePage(offset, limit, page)
                    }
                    page
                }

                networkResult.getOrElse { error ->
                    val cached = when {
                        normalizedQuery == null -> cacheStore.getPage(offset, limit)
                        offset == 0 -> cacheStore.searchCached(normalizedQuery, favoritesStore.favorites.value)
                        else -> null
                    }
                    cached ?: throw error
                }
            }
        }

    override suspend fun getChildrenPage(parentKey: Int, offset: Int, limit: Int): Result<TaxonPage> =
        withContext(Dispatchers.Default) {
            suspendRunCatching {
                val networkResult = suspendRunCatching {
                    val pageDto = api.getChildren(
                        parentKey = parentKey,
                        offset = offset,
                        limit = limit,
                    ).getOrThrow()

                    val page = TaxonPage(
                        items = pageDto.results.toDomain(),
                        endOfRecords = pageDto.endOfRecords,
                        fromCache = false,
                    )
                    cacheStore.saveChildrenPage(parentKey, offset, limit, page)
                    page
                }

                networkResult.getOrElse { error ->
                    cacheStore.getChildrenPage(parentKey, offset, limit) ?: throw error
                }
            }
        }
}
