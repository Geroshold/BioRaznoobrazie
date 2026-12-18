package ru.omgtu.abramov.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.omgtu.abramov.Screen

class Navigator {
    private val _navStack: MutableStateFlow<List<Screen>> = MutableStateFlow(listOf(Screen.List))
    val navStack = _navStack.asStateFlow()

    fun selectFromMaster(key: Int) {
        _navStack.update { current ->
            val currentDetail = current.getOrNull(1) as? Screen.Detail
            if (current.size == 2 && currentDetail?.key == key) {
                current
            } else {
                listOf(Screen.List, Screen.Detail(key))
            }
        }
    }

    fun addToBackStack(screen: Screen) {
        _navStack.update { current ->
            if (current.lastOrNull() == screen) current else current + screen
        }
    }

    fun back() {
        _navStack.update { currentStack ->
            if (currentStack.size > 1) currentStack.dropLast(1) else currentStack
        }
    }
}
