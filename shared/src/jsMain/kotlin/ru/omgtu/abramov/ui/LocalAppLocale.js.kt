package ru.omgtu.abramov.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.browser.window

actual object LocalAppLocale {
    private val LocalAppLocale = staticCompositionLocalOf { window.navigator.language }

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val new = value ?: window.navigator.language
        window.asDynamic().__customLocale = value
        return LocalAppLocale.provides(new)
    }
}
