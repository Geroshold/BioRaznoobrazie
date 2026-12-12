package ru.omgtu.abramov.data

import ru.omgtu.abramov.store.KeyValueStore
import ru.omgtu.abramov.store.createKeyValueStore

class SettingsStore(
    private val store: KeyValueStore = createKeyValueStore(),
) {
    fun isDarkTheme(): Boolean = store.getString(KEY_DARK_THEME) == "true"

    fun setDarkTheme(enabled: Boolean) {
        store.putString(KEY_DARK_THEME, enabled.toString())
    }

    fun getLocale(): String? =
        store.getString(KEY_LOCALE)?.takeIf { it == "ru" || it == "en" }

    fun setLocale(locale: String?) {
        if (locale == null) {
            store.remove(KEY_LOCALE)
        } else {
            store.putString(KEY_LOCALE, locale)
        }
    }

    private companion object {
        const val KEY_DARK_THEME = "theme_dark"
        const val KEY_LOCALE = "locale"
    }
}
