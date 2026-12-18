package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.dynamicColorScheme

@Immutable
internal data class SemanticColors(
    val warningContainer: Color,
    val onWarningContainer: Color,
)

internal val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        warningContainer = Color(0xFFFFD54F),
        onWarningContainer = Color(0xFF231B00),
    )
}

internal object WearLayout {
    val itemSpacing = 4.dp
    val compactSpacing = 2.dp
    val sectionPadding = ButtonDefaults.ContentPadding.calculateStartPadding(LayoutDirection.Ltr)
}

@Composable
fun WearDirtyFragTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colorScheme = remember(context) {
        dynamicColorScheme(context) ?: ColorScheme()
    }
    CompositionLocalProvider(LocalSemanticColors provides LocalSemanticColors.current) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
