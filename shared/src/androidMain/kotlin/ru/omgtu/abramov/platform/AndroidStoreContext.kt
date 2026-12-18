package ru.omgtu.abramov.platform

import android.content.Context

object AndroidStoreContext {
    internal var value: Context? = null
        private set

    fun install(context: Context) {
        value = context.applicationContext
    }
}
