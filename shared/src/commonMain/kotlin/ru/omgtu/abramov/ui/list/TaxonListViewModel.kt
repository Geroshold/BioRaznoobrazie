package ru.omgtu.abramov.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.omgtu.abramov.Screen
import ru.omgtu.abramov.data.FavoritesStore
import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.platform.ExportResult
import ru.omgtu.abramov.ui.model.toCardsUi
import ru.omgtu.abramov.ui.navigation.Navigator

private const val SEARCH_DEBOUNCE_MS = 400L
private const val PAGE_SIZE = 50

@OptIn(FlowPreview::class)
class TaxonListViewModel(
    private val navigator: Navigator,
    private val repository: TaxonRepository,
    private val favoritesStore: FavoritesStore,
    private val parentKey: Int? = null,
) : ViewModel() {

    private sealed interface CatalogSnapshot {
        data object Loading : CatalogSnapshot
        data class Error(val throwable: Throwable) : CatalogSnapshot
        data class Content(
            val loadedQuery: String?,
            val items: List<Taxon>,
            val isLoadingMore: Boolean = false,
            val loadMoreError: Throwable? = null,
            val endOfRecords: Boolean = false,
            val fromCache: Boolean = false,
        ) : CatalogSnapshot
    }

    private val supportsFavoritesFilter = parentKey == null
    private var showFavorites = false
    private var catalogQuery = ""
    private var favoritesQuery = ""
    private var lastDispatchedSearchQuery: String? = null
    private var catalogSnapshot: CatalogSnapshot = CatalogSnapshot.Loading
    private var isExporting = false
    private var catalogGeneration = 0L
    private var loadMoreGeneration = 0L
    private val domainTaxonsByKey = LinkedHashMap<Int, Taxon>()

    private val _state = MutableStateFlow<TaxonListState>(
        TaxonListState.Loading(
            favoritesCount = favoritesStore.favorites.value.size,
            supportsFavoritesFilter = supportsFavoritesFilter,
        ),
    )
    val state: StateFlow<TaxonListState> = _state.asStateFlow()

    private val _exportEvents = MutableSharedFlow<ExportResult>(extraBufferCapacity = 1)
    val exportEvents: SharedFlow<ExportResult> = _exportEvents.asSharedFlow()

    private val queryFlow = MutableStateFlow("")
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        loadFirstPage(query = null)

        viewModelScope.launch {
            favoritesStore.favorites.collect { favorites ->
                for (taxon in favorites) {
                    domainTaxonsByKey[taxon.key] = taxon
                }
                publishState()
            }
        }

        if (parentKey == null) {
            viewModelScope.launch {
                queryFlow
                    .drop(1)
                    .map { it.trim().ifBlank { null } }
                    .debounce(SEARCH_DEBOUNCE_MS)
                    .collectLatest { debouncedQuery ->
                        if (showFavorites) return@collectLatest
                        if (debouncedQuery == lastDispatchedSearchQuery &&
                            catalogSnapshot !is CatalogSnapshot.Error
                        ) {
                            return@collectLatest
                        }
                        loadFirstPage(query = debouncedQuery)
                    }
            }
        }
    }

    private fun filterTaxons(items: List<Taxon>, query: String): List<Taxon> {
        val needle = query.trim()
        if (needle.isEmpty()) return items
        return items.filter { taxon ->
            taxon.scientificName.contains(needle, ignoreCase = true) ||
                (taxon.canonicalName?.contains(needle, ignoreCase = true) == true)
        }
    }

    private fun publishState() {
        val favorites = favoritesStore.favorites.value
        val favoriteKeys = favorites.mapTo(HashSet()) { it.key }

        if (showFavorites && supportsFavoritesFilter) {
            val allFavoritesCards = favorites.toCardsUi(favoriteKeys)
            val filteredCards = filterTaxons(favorites, favoritesQuery).toCardsUi(favoriteKeys)
            val cachedBanner = (catalogSnapshot as? CatalogSnapshot.Content)?.fromCache == true ||
                catalogSnapshot is CatalogSnapshot.Error
            _state.value = TaxonListState.Content(
                query = favoritesQuery,
                showFavorites = true,
                favoritesCount = favorites.size,
                supportsFavoritesFilter = true,
                isExporting = isExporting,
                allItems = allFavoritesCards,
                items = filteredCards,
                isLoadingMore = false,
                loadMoreError = null,
                endOfRecords = true,
                fromCache = cachedBanner,
            )
            return
        }

        _state.value = when (val snapshot = catalogSnapshot) {
            CatalogSnapshot.Loading -> TaxonListState.Loading(
                query = catalogQuery,
                showFavorites = false,
                favoritesCount = favorites.size,
                supportsFavoritesFilter = supportsFavoritesFilter,
                isExporting = isExporting,
            )

            is CatalogSnapshot.Error -> TaxonListState.Error(
                query = catalogQuery,
                showFavorites = false,
                favoritesCount = favorites.size,
                supportsFavoritesFilter = supportsFavoritesFilter,
                isExporting = isExporting,
                throwable = snapshot.throwable,
            )

            is CatalogSnapshot.Content -> {
                val allCards = snapshot.items.toCardsUi(favoriteKeys)
                val visibleCards = if (parentKey == null) {
                    allCards
                } else {
                    filterTaxons(snapshot.items, catalogQuery).toCardsUi(favoriteKeys)
                }
                TaxonListState.Content(
                    query = catalogQuery,
                    showFavorites = false,
                    favoritesCount = favorites.size,
                    supportsFavoritesFilter = supportsFavoritesFilter,
                    isExporting = isExporting,
                    allItems = allCards,
                    items = visibleCards,
                    isLoadingMore = snapshot.isLoadingMore,
                    loadMoreError = snapshot.loadMoreError,
                    endOfRecords = snapshot.endOfRecords,
                    fromCache = snapshot.fromCache,
                )
            }
        }
    }

    private fun loadFirstPage(query: String?) {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        val generation = ++catalogGeneration
        lastDispatchedSearchQuery = query
        catalogSnapshot = CatalogSnapshot.Loading
        publishState()

        loadJob = viewModelScope.launch {
            val result = if (parentKey == null) {
                repository.getTaxonsPage(offset = 0, limit = PAGE_SIZE, query = query)
            } else {
                repository.getChildrenPage(parentKey = parentKey, offset = 0, limit = PAGE_SIZE)
            }

            if (generation != catalogGeneration) return@launch

            result.fold(
                onSuccess = { page ->
                    for (item in page.items) {
                        domainTaxonsByKey[item.key] = item
                    }
                    catalogSnapshot = CatalogSnapshot.Content(
                        loadedQuery = query,
                        items = page.items,
                        endOfRecords = page.endOfRecords,
                        fromCache = page.fromCache,
                    )
                    publishState()
                },
                onFailure = { throwable ->
                    catalogSnapshot = CatalogSnapshot.Error(throwable)
                    publishState()
                },
            )
        }
    }

    private fun loadMore() {
        if (showFavorites) return
        val current = catalogSnapshot as? CatalogSnapshot.Content ?: return
        if (current.isLoadingMore || current.endOfRecords || loadMoreJob?.isActive == true) return
        val activeQuery = catalogQuery.trim().ifBlank { null }
        if (parentKey == null && activeQuery != current.loadedQuery) return

        val expectedCatalogGen = catalogGeneration
        val expectedMoreGen = ++loadMoreGeneration
        catalogSnapshot = current.copy(isLoadingMore = true, loadMoreError = null)
        publishState()

        loadMoreJob = viewModelScope.launch {
            val result = if (parentKey == null) {
                repository.getTaxonsPage(
                    offset = current.items.size,
                    limit = PAGE_SIZE,
                    query = current.loadedQuery,
                )
            } else {
                repository.getChildrenPage(
                    parentKey = parentKey,
                    offset = current.items.size,
                    limit = PAGE_SIZE,
                )
            }

            if (expectedCatalogGen != catalogGeneration || expectedMoreGen != loadMoreGeneration) {
                return@launch
            }

            val latest = catalogSnapshot as? CatalogSnapshot.Content ?: return@launch

            result.fold(
                onSuccess = { page ->
                    for (item in page.items) {
                        domainTaxonsByKey[item.key] = item
                    }
                    val seenKeys = latest.items.mapTo(HashSet()) { it.key }
                    val uniqueNewItems = page.items.filter { seenKeys.add(it.key) }
                    catalogSnapshot = latest.copy(
                        items = latest.items + uniqueNewItems,
                        isLoadingMore = false,
                        loadMoreError = null,
                        endOfRecords = page.endOfRecords,
                        fromCache = latest.fromCache || page.fromCache,
                    )
                    publishState()
                },
                onFailure = { throwable ->
                    catalogSnapshot = latest.copy(
                        isLoadingMore = false,
                        loadMoreError = throwable,
                    )
                    publishState()
                },
            )
        }
    }

    private fun toggleFavorite(key: Int) {
        val taxon = domainTaxonsByKey[key] ?: favoritesStore.findByKey(key) ?: return
        viewModelScope.launch {
            favoritesStore.toggle(taxon)
        }
    }

    private fun exportFavorites() {
        if (isExporting) return
        isExporting = true
        publishState()
        viewModelScope.launch {
            try {
                val result = favoritesStore.exportCsv()
                _exportEvents.emit(result)
            } finally {
                isExporting = false
                publishState()
            }
        }
    }

    fun onIntent(intent: TaxonListIntent) {
        when (intent) {
            is TaxonListIntent.CardClicked -> {
                if (parentKey == null) {
                    navigator.selectFromMaster(intent.key)
                } else {
                    navigator.addToBackStack(Screen.Detail(intent.key))
                }
            }

            is TaxonListIntent.ToggleFavorite -> toggleFavorite(intent.key)

            is TaxonListIntent.ToggleFavoritesFilter -> {
                if (!supportsFavoritesFilter || showFavorites == intent.showFavorites) return
                showFavorites = intent.showFavorites
                if (!showFavorites) {
                    val targetQuery = catalogQuery.trim().ifBlank { null }
                    val currentContent = catalogSnapshot as? CatalogSnapshot.Content
                    if (currentContent == null || currentContent.loadedQuery != targetQuery) {
                        loadFirstPage(query = targetQuery)
                        return
                    }
                }
                publishState()
            }

            is TaxonListIntent.QueryChanged -> {
                if (showFavorites && supportsFavoritesFilter) {
                    favoritesQuery = intent.query
                    publishState()
                } else {
                    catalogQuery = intent.query
                    if (parentKey == null) {
                        val trimmed = intent.query.trim().ifBlank { null }
                        val currentContent = catalogSnapshot as? CatalogSnapshot.Content
                        if (currentContent != null && trimmed != currentContent.loadedQuery) {
                            loadMoreJob?.cancel()
                            if (currentContent.isLoadingMore || currentContent.loadMoreError != null) {
                                catalogSnapshot = currentContent.copy(
                                    isLoadingMore = false,
                                    loadMoreError = null,
                                )
                            }
                        }
                        queryFlow.value = intent.query
                    }
                    publishState()
                }
            }

            TaxonListIntent.ExportFavorites -> exportFavorites()

            TaxonListIntent.LoadMore -> loadMore()

            TaxonListIntent.Retry -> {
                if (showFavorites) return
                when (val snapshot = catalogSnapshot) {
                    is CatalogSnapshot.Error -> {
                        val activeQuery = catalogQuery.trim().ifBlank { null }
                        loadFirstPage(query = activeQuery)
                    }
                    is CatalogSnapshot.Content -> {
                        if (snapshot.loadMoreError != null) {
                            loadMore()
                        }
                    }
                    CatalogSnapshot.Loading -> Unit
                }
            }

            TaxonListIntent.Refresh -> {
                if (!showFavorites) {
                    val activeQuery = catalogQuery.trim().ifBlank { null }
                    loadFirstPage(query = activeQuery)
                }
            }
        }
    }
}
