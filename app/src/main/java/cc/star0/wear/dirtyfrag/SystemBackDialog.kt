package cc.star0.wear.dirtyfrag

import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.delay

/** Full-screen Wear content without the Wear dialog's built-in swipe-to-dismiss layer. */
@Composable
internal fun SystemBackDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    durationMillis: Long? = null,
    content: @Composable () -> Unit,
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    val dismiss = rememberUpdatedState(onDismissRequest)
    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(visible, durationMillis, accessibilityManager) {
        if (visible && durationMillis != null) {
            delay(accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = durationMillis,
                containsIcons = true,
                containsText = true,
                containsControls = false,
            ) ?: durationMillis)
            dismiss.value()
        }
    }
    if (!visibility.currentState && !visibility.targetState) return
    val reduceMotion = LocalReduceMotion.current
    Dialog(
        onDismissRequest = { if (visible) dismiss.value() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            // Compose owns the full-screen transition; a platform dim layer would outlive its fade.
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window?.setWindowAnimations(0)
        }
        AnimatedVisibility(
            visibleState = visibility,
            enter = if (reduceMotion) fadeIn() else fadeIn() + scaleIn(initialScale = 0.9f),
            exit = if (reduceMotion) fadeOut() else fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                content()
            }
        }
    }
}
