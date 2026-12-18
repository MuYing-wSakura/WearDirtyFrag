package cc.star0.wear.dirtyfrag

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AppRoute : NavKey {
    @Serializable
    data object Root : AppRoute

    @Serializable
    data object RunProgress : AppRoute

    @Serializable
    data object RunLog : AppRoute

    @Serializable
    data object Log : AppRoute

    @Serializable
    data object LogMenu : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object AboutTip : AppRoute

    @Serializable
    data class AboutQr(val url: String) : AppRoute
}

internal fun NavBackStack<NavKey>.navigateFrom(from: NavKey, to: NavKey) {
    if (lastOrNull() != from) return
    add(to)
}

internal fun NavBackStack<NavKey>.navigateToRunProgress() {
    when (lastOrNull()) {
        AppRoute.RunProgress, AppRoute.RunLog -> return
        else -> add(AppRoute.RunProgress)
    }
}

internal fun NavBackStack<NavKey>.popFrom(from: NavKey? = null) {
    if (size <= 1) return
    if (from != null && lastOrNull() != from) return
    removeLastOrNull()
}

internal fun NavBackStack<NavKey>.popToRoot() {
    while (size > 1) {
        removeLastOrNull()
    }
}
