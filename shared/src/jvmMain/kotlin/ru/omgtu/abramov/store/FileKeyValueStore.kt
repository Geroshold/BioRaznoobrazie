package ru.omgtu.abramov.store

import java.io.File
import java.util.Properties

class FileKeyValueStore(private val file: File) : KeyValueStore {
    private val lock = Any()
    private val properties = Properties().apply {
        if (file.isFile) {
            try {
                file.inputStream().use { load(it) }
            } catch (_: Throwable) {
                clear()
            }
        }
    }

    override fun getString(key: String): String? = synchronized(lock) {
        properties.getProperty(key)
    }

    override fun putString(key: String, value: String) {
        synchronized(lock) {
            properties.setProperty(key, value)
            flush()
        }
    }

    override fun remove(key: String) {
        synchronized(lock) {
            properties.remove(key)
            flush()
        }
    }

    private fun flush() {
        try {
            file.parentFile?.mkdirs()
            file.outputStream().use { properties.store(it, STORE_NAME) }
        } catch (_: Throwable) {
        }
    }
}
