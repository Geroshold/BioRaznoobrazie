package ru.omgtu.abramov.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.omgtu.abramov.Screen
import ru.omgtu.abramov.data.FavoritesStore
import ru.omgtu.abramov.domain.Taxon
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.ui.model.toDetailUi
import ru.omgtu.abramov.ui.navigation.Navigator

class TaxonDetailViewModel(
    private val key: Int,
    private val navigator: Navigator,
    private val repository: TaxonRepository,
    private val favoritesStore: FavoritesStore,
) : ViewModel() {

    private var currentTaxon: Taxon? = null
    private var currentFromCache: Boolean = false
    private var loadGeneration: Long = 0L
    private var loadJob: Job? = null

    private val _state = MutableStateFlow<TaxonDetailState>(TaxonDetailState.Loading)
    val state: StateFlow<TaxonDetailState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            favoritesStore.favorites.collect { favorites ->
                val taxon = currentTaxon ?: return@collect
                val currentState = _state.value as? TaxonDetailState.Content ?: return@collect
                val isFavorite = favorites.any { it.key == taxon.key }
                if (currentState.isFavorite != isFavorite) {
                    _state.value = currentState.copy(isFavorite = isFavorite)
                }
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        val generation = ++loadGeneration
        _state.value = TaxonDetailState.Loading
        loadJob = viewModelScope.launch {
            repository.getTaxon(key).fold(
                onSuccess = { result ->
                    if (generation != loadGeneration) return@launch
                    val taxon = result.taxon
                    if (taxon == null) {
                        currentTaxon = null
                        _state.value = TaxonDetailState.NotFound
                    } else {
                        currentTaxon = taxon
                        currentFromCache = result.fromCache
                        _state.value = TaxonDetailState.Content(
                            taxon = taxon.toDetailUi(),
                            fromCache = currentFromCache,
                            isFavorite = favoritesStore.isFavorite(taxon.key),
                        )
                    }
                },
                onFailure = { throwable ->
                    if (generation != loadGeneration) return@launch
                    _state.value = TaxonDetailState.Error(throwable)
                },
            )
        }
    }

    fun onIntent(intent: TaxonDetailIntent) {
        when (intent) {
            TaxonDetailIntent.OpenChildren -> {
                val content = _state.value as? TaxonDetailState.Content ?: return
                navigator.addToBackStack(Screen.Children(content.taxon.key, content.taxon.name))
            }

            TaxonDetailIntent.ToggleFavorite -> {
                val taxon = currentTaxon ?: return
                viewModelScope.launch {
                    favoritesStore.toggle(taxon)
                }
            }

            TaxonDetailIntent.Retry -> load()
        }
    }
}
