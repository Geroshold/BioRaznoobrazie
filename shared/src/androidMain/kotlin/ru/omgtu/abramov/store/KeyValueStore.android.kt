package ru.omgtu.abramov.store

import android.content.Context
import ru.omgtu.abramov.platform.AndroidStoreContext

actual fun createKeyValueStore(): KeyValueStore {
    val context = requireNotNull(AndroidStoreContext.value)
    return SharedPreferencesKeyValueStore(
        prefs = context.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE),
    )
}
