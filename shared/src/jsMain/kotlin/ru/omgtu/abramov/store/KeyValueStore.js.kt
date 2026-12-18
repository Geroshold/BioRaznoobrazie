package ru.omgtu.abramov.store

actual fun createKeyValueStore(): KeyValueStore = LocalStorageKeyValueStore()
