package ru.omgtu.abramov.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import ru.omgtu.abramov.data.FavoritesStore
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.ui.navigation.Navigator
import kotlin.reflect.KClass

class TaxonListViewModelFactory(
    private val navigator: Navigator,
    private val repository: TaxonRepository,
    private val favoritesStore: FavoritesStore,
    private val parentKey: Int? = null,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        @Suppress("UNCHECKED_CAST")
        return TaxonListViewModel(
            navigator = navigator,
            repository = repository,
            favoritesStore = favoritesStore,
            parentKey = parentKey,
        ) as T
    }
}
