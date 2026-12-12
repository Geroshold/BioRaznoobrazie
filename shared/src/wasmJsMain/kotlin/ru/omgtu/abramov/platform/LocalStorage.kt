@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.omgtu.abramov.platform

fun localStorageGetItem(key: String): String? = js("window.localStorage.getItem(key)")

fun localStorageSetItem(key: String, value: String) {
    js("window.localStorage.setItem(key, value)")
}

fun localStorageRemoveItem(key: String) {
    js("window.localStorage.removeItem(key)")
}
