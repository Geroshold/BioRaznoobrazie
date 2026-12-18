package ru.omgtu.abramov.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.omgtu.abramov.data.cache.CachedTaxonDto
import ru.omgtu.abramov.data.cache.toCachedDto
import ru.omgtu.abramov.data.cache.toDomain
import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.platform.ExportResult
import ru.omgtu.abramov.platform.exportFavoritesFile
import ru.omgtu.abramov.store.KeyValueStore
import ru.omgtu.abramov.store.createKeyValueStore

class FavoritesStore(
    private val store: KeyValueStore = createKeyValueStore(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private val _favorites = MutableStateFlow(read())
    val favorites: StateFlow<List<Taxon>> = _favorites.asStateFlow()

    fun isFavorite(key: Int): Boolean = _favorites.value.any { it.key == key }

    fun findByKey(key: Int): Taxon? = _favorites.value.firstOrNull { it.key == key }

    suspend fun toggle(taxon: Taxon) {
        mutex.withLock {
            val current = _favorites.value
            val next = if (current.any { it.key == taxon.key }) {
                current.filterNot { it.key == taxon.key }
            } else {
                current + taxon
            }
            _favorites.value = next
            write(next)
        }
    }

    suspend fun updateIfFavorite(taxon: Taxon) {
        mutex.withLock {
            val current = _favorites.value
            val index = current.indexOfFirst { it.key == taxon.key }
            if (index == -1) return
            val existing = current[index]
            val merged = taxon.copy(
                description = taxon.description ?: existing.description,
            )
            if (merged == existing) return
            val next = current.toMutableList().apply { set(index, merged) }
            _favorites.value = next
            write(next)
        }
    }

    suspend fun exportCsv(): ExportResult {
        val snapshot = mutex.withLock { _favorites.value }
        return exportFavoritesFile(EXPORT_FILE_NAME, buildCsv(snapshot))
    }

    private fun buildCsv(items: List<Taxon>): String {
        val lines = buildList {
            add("key,scientificName,canonicalName,rank,numDescendants,kingdom,phylum")
            items.forEach { item ->
                add(
                    listOf(
                        item.key.toString(),
                        csvCell(item.scientificName),
                        csvCell(item.canonicalName.orEmpty()),
                        item.rank.name,
                        item.numDescendants.toString(),
                        csvCell(item.kingdom.orEmpty()),
                        csvCell(item.phylum.orEmpty()),
                    ).joinToString(","),
                )
            }
        }
        return lines.joinToString("\n") + "\n"
    }

    private fun csvCell(value: String): String {
        if (!value.contains(',') && !value.contains('"') && !value.contains('\n') && !value.contains('\r')) {
            return value
        }
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun read(): List<Taxon> = try {
        val raw = store.getString(KEY_FAVORITES) ?: return emptyList()
        json.decodeFromString<List<CachedTaxonDto>>(raw).map { it.toDomain() }
    } catch (_: Throwable) {
        emptyList()
    }

    private fun write(items: List<Taxon>) {
        try {
            if (items.isEmpty()) {
                store.remove(KEY_FAVORITES)
            } else {
                store.putString(KEY_FAVORITES, json.encodeToString(items.map { it.toCachedDto() }))
            }
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val EXPORT_FILE_NAME = "taxon_favorites.csv"
    }
}
