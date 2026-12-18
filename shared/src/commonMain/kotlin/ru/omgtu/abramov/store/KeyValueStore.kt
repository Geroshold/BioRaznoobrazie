package ru.omgtu.abramov.store

interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

expect fun createKeyValueStore(): KeyValueStore

internal const val STORE_NAME = "bioraznoobrazie"
