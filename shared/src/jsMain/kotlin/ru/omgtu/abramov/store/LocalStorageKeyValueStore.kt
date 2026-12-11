package ru.omgtu.abramov.store

import kotlinx.browser.localStorage

class LocalStorageKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? = try {
        localStorage.getItem(scoped(key))
    } catch (_: Throwable) {
        null
    }

    override fun putString(key: String, value: String) {
        try {
            localStorage.setItem(scoped(key), value)
        } catch (_: Throwable) {
        }
    }

    override fun remove(key: String) {
        try {
            localStorage.removeItem(scoped(key))
        } catch (_: Throwable) {
        }
    }

    private fun scoped(key: String) = "$STORE_NAME.$key"
}
