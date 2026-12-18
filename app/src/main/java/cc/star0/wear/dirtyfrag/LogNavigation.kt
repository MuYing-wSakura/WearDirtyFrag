package cc.star0.wear.dirtyfrag

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList

internal class LogNavigation(initialRoutes: List<String> = listOf("root")) {
    private val routes = initialRoutes.toMutableStateList()

    val backStack: List<String>
        get() = routes

    fun navigate(from: String, to: String) {
        if (routes.last() != from) return
        routes.add(to)
    }

    fun popBackStack(from: String) {
        if (routes.size == 1 || routes.last() != from) return
        routes.removeAt(routes.lastIndex)
    }

    fun popToRoot() {
        while (routes.size > 1) {
            routes.removeAt(routes.lastIndex)
        }
    }

    companion object {
        val Saver = listSaver<LogNavigation, String>(
            save = { it.backStack.toList() },
            restore = { LogNavigation(it) },
        )
    }
}

@Composable
internal fun rememberLogNavigation() = rememberSaveable(saver = LogNavigation.Saver) {
    LogNavigation()
}
