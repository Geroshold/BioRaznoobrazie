package ru.omgtu.abramov.store

import ru.omgtu.abramov.platform.localStorageGetItem
import ru.omgtu.abramov.platform.localStorageRemoveItem
import ru.omgtu.abramov.platform.localStorageSetItem

class LocalStorageKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? = try {
        localStorageGetItem(scoped(key))
    } catch (_: Throwable) {
        null
    }

    override fun putString(key: String, value: String) {
        try {
            localStorageSetItem(scoped(key), value)
        } catch (_: Throwable) {
        }
    }

    override fun remove(key: String) {
        try {
            localStorageRemoveItem(scoped(key))
        } catch (_: Throwable) {
        }
    }

    private fun scoped(key: String) = "$STORE_NAME.$key"
}
