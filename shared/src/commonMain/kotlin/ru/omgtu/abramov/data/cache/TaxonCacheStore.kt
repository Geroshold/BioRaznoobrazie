package ru.omgtu.abramov.data.cache

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.domain.TaxonPage
import ru.omgtu.abramov.store.KeyValueStore
import ru.omgtu.abramov.store.createKeyValueStore

class TaxonCacheStore(
    private val store: KeyValueStore = createKeyValueStore(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    suspend fun savePage(offset: Int, limit: Int, page: TaxonPage) {
        mutex.withLock {
            val key = pageKey(offset, limit)
            writePage(key, page)
            rememberPageKey(key)
        }
    }

    suspend fun getPage(offset: Int, limit: Int): TaxonPage? = mutex.withLock {
        readPage(pageKey(offset, limit))
    }

    suspend fun saveChildrenPage(parentKey: Int, offset: Int, limit: Int, page: TaxonPage) {
        mutex.withLock {
            val key = childrenPageKey(parentKey, offset, limit)
            writePage(key, page)
            rememberPageKey(key)
        }
    }

    suspend fun getChildrenPage(parentKey: Int, offset: Int, limit: Int): TaxonPage? = mutex.withLock {
        readPage(childrenPageKey(parentKey, offset, limit))
    }

    suspend fun saveTaxon(taxon: Taxon) {
        mutex.withLock {
            try {
                store.putString(taxonKey(taxon.key), json.encodeToString(taxon.toCachedDto()))
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun getTaxon(key: Int): Taxon? = mutex.withLock {
        readTaxon(taxonKey(key)) ?: findTaxonInCachedPages(key)
    }

    suspend fun searchCached(query: String, extraTaxons: List<Taxon>): TaxonPage? = mutex.withLock {
        val allCached = collectCachedTaxons(extraTaxons)
        if (allCached.isEmpty()) return@withLock null
        val needle = query.trim()
        val filtered = if (needle.isEmpty()) {
            allCached
        } else {
            allCached.filter { taxon ->
                taxon.scientificName.contains(needle, ignoreCase = true) ||
                    (taxon.canonicalName?.contains(needle, ignoreCase = true) == true)
            }
        }
        TaxonPage(
            items = filtered,
            endOfRecords = true,
            fromCache = true,
        )
    }

    private fun readPage(key: String): TaxonPage? = try {
        val raw = store.getString(key) ?: return null
        json.decodeFromString<CachedTaxonPageDto>(raw).toDomain(fromCache = true)
    } catch (_: Throwable) {
        null
    }

    private fun writePage(key: String, page: TaxonPage) {
        try {
            store.putString(key, json.encodeToString(page.toCachedDto()))
        } catch (_: Throwable) {
        }
    }

    private fun readTaxon(key: String): Taxon? = try {
        val raw = store.getString(key) ?: return null
        json.decodeFromString<CachedTaxonDto>(raw).toDomain()
    } catch (_: Throwable) {
        null
    }

    private fun readPageKeys(): List<String> = try {
        val raw = store.getString(KEY_PAGE_INDEX) ?: return emptyList()
        json.decodeFromString<List<String>>(raw)
    } catch (_: Throwable) {
        emptyList()
    }

    private fun rememberPageKey(key: String) {
        try {
            val keys = readPageKeys()
            if (key in keys) return
            val updated = (keys + key).takeLast(MAX_CACHED_PAGES)
            store.putString(KEY_PAGE_INDEX, json.encodeToString(updated))
        } catch (_: Throwable) {
        }
    }

    private fun findTaxonInCachedPages(key: Int): Taxon? {
        for (pageKey in readPageKeys()) {
            val match = readPage(pageKey)?.items?.firstOrNull { it.key == key }
            if (match != null) return match
        }
        return null
    }

    private fun collectCachedTaxons(extraTaxons: List<Taxon>): List<Taxon> {
        val result = LinkedHashMap<Int, Taxon>()
        for (pageKey in readPageKeys()) {
            val page = readPage(pageKey) ?: continue
            for (item in page.items) {
                if (item.key !in result) result[item.key] = item
            }
        }
        for (item in extraTaxons) {
            if (item.key !in result) result[item.key] = item
        }
        return result.values.toList()
    }

    private fun pageKey(offset: Int, limit: Int) = "cache_page_${offset}_$limit"

    private fun childrenPageKey(parentKey: Int, offset: Int, limit: Int) =
        "cache_children_${parentKey}_${offset}_$limit"

    private fun taxonKey(key: Int) = "cache_taxon_$key"

    private companion object {
        const val KEY_PAGE_INDEX = "cache_page_keys"
        const val MAX_CACHED_PAGES = 30
    }
}
