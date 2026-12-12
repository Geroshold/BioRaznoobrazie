package ru.omgtu.abramov.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import ru.omgtu.abramov.data.FavoritesStore
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.ui.navigation.Navigator
import kotlin.reflect.KClass

class TaxonDetailViewModelFactory(
    private val navigator: Navigator,
    private val repository: TaxonRepository,
    private val favoritesStore: FavoritesStore,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val taxonKey = checkNotNull(extras[TaxonKeyArg])
        @Suppress("UNCHECKED_CAST")
        return TaxonDetailViewModel(
            key = taxonKey,
            navigator = navigator,
            repository = repository,
            favoritesStore = favoritesStore,
        ) as T
    }

    companion object {
        val TaxonKeyArg = CreationExtras.Key<Int>()

        fun extrasFor(key: Int): CreationExtras =
            MutableCreationExtras().apply { set(TaxonKeyArg, key) }
    }
}
