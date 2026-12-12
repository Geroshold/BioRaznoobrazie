package ru.omgtu.abramov

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import ru.omgtu.abramov.resources.Res
import ru.omgtu.abramov.resources.app_title

fun main() = application {
    val title = runBlocking { getString(Res.string.app_title) }
    val windowState = rememberWindowState(width = 960.dp, height = 720.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = title,
    ) {
        App()
    }
}
