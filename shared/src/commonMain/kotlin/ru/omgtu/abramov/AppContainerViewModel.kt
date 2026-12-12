package ru.omgtu.abramov

import androidx.lifecycle.ViewModel
import ru.omgtu.abramov.config.ApiConfig
import ru.omgtu.abramov.data.FavoritesStore
import ru.omgtu.abramov.data.GbifTaxonRepository
import ru.omgtu.abramov.data.SettingsStore
import ru.omgtu.abramov.data.cache.TaxonCacheStore
import ru.omgtu.abramov.data.network.GbifApi
import ru.omgtu.abramov.data.network.gbifApiHttpClient
import ru.omgtu.abramov.domain.TaxonRepository
import ru.omgtu.abramov.store.createKeyValueStore
import ru.omgtu.abramov.ui.detail.TaxonDetailViewModelFactory
import ru.omgtu.abramov.ui.list.TaxonListViewModelFactory
import ru.omgtu.abramov.ui.navigation.Navigator

class AppContainerViewModel : ViewModel() {
    private val store = createKeyValueStore()
    val settingsStore = SettingsStore(store)
    val favoritesStore = FavoritesStore(store)
    private val cacheStore = TaxonCacheStore(store)
    private val api = GbifApi(gbifApiHttpClient(ApiConfig.BASE_URL))
    val repository: TaxonRepository = GbifTaxonRepository(api, cacheStore, favoritesStore)
    val navigator = Navigator()

    val listViewModelFactory = TaxonListViewModelFactory(navigator, repository, favoritesStore)
    val detailViewModelFactory = TaxonDetailViewModelFactory(navigator, repository, favoritesStore)

    fun childrenViewModelFactory(parentKey: Int): TaxonListViewModelFactory =
        TaxonListViewModelFactory(navigator, repository, favoritesStore, parentKey)
}
