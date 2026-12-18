package cc.star0.wear.dirtyfrag

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy

internal class RunPageNavigation(pages: List<String> = listOf("progress")) {
    val backStack = mutableStateListOf(*pages.toTypedArray())

    fun openLog() {
        if (backStack.last() != "progress") return
        backStack.add("log")
    }

    fun backFrom(page: String) {
        if (page != "log" || backStack.last() != page) return
        backStack.removeAt(backStack.lastIndex)
    }

    companion object {
        val Saver = listSaver<RunPageNavigation, String>(
            save = { it.backStack.toList() },
            restore = { RunPageNavigation(it) },
        )
    }
}

@Composable
internal fun RunPages(
    modifier: Modifier = Modifier,
    progress: @Composable (openLog: () -> Unit) -> Unit,
    log: @Composable (closeLog: () -> Unit) -> Unit,
) {
    val navigation = rememberSaveable(saver = RunPageNavigation.Saver) { RunPageNavigation() }
    val currentPage = navigation.backStack.last()
    val closeLog = remember(navigation) { { navigation.backFrom("log") } }
    NavDisplay(
        modifier = modifier,
        backStack = navigation.backStack,
        onBack = { navigation.backFrom(currentPage) },
        sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy(isUserSwipeEnabled = false)),
        entryProvider = entryProvider<String> {
            entry("progress") { progress(navigation::openLog) }
            entry("log") { log(closeLog) }
        },
    )
}
