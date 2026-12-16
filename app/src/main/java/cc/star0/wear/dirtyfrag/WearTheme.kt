package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeTonalSpot

private fun dirtyFragColors(seed: Int): ColorScheme {
    val scheme = SchemeTonalSpot(
        Hct.fromInt(seed),
        true,
        0.0,
        ColorSpec.SpecVersion.SPEC_2021,
        DynamicScheme.Platform.WATCH,
    )
    val surface = Hct.fromInt(scheme.surfaceContainer)
    val seedChroma = (scheme.sourceColorHct.chroma / 3).coerceAtMost(24.0)
    val surfaces = TonalPalette.fromHueAndChroma(
        surface.hue,
        maxOf(surface.chroma, seedChroma),
    )
    // SPEC_2021 uses fixed/dim/onFixed pairs for Watch accent roles.
    return ColorScheme(
        primary = Color(scheme.primaryFixed),
        primaryDim = Color(scheme.primaryFixedDim),
        onPrimary = Color(scheme.onPrimaryFixed),
        primaryContainer = Color(scheme.primaryContainer),
        onPrimaryContainer = Color(scheme.onPrimaryContainer),
        secondary = Color(scheme.secondaryFixed),
        secondaryDim = Color(scheme.secondaryFixedDim),
        onSecondary = Color(scheme.onSecondaryFixed),
        secondaryContainer = Color(scheme.secondaryContainer),
        onSecondaryContainer = Color(scheme.onSecondaryContainer),
        tertiary = Color(scheme.tertiaryFixed),
        tertiaryDim = Color(scheme.tertiaryFixedDim),
        onTertiary = Color(scheme.onTertiaryFixed),
        tertiaryContainer = Color(scheme.tertiaryContainer),
        onTertiaryContainer = Color(scheme.onTertiaryContainer),
        surfaceContainerLow = Color(surfaces.tone(15)),
        surfaceContainer = Color(surfaces.tone(20)),
        surfaceContainerHigh = Color(surfaces.tone(30)),
        onSurface = Color(scheme.onSurface),
        onSurfaceVariant = Color(scheme.onSurfaceVariant),
        outline = Color(scheme.outline),
        outlineVariant = Color(scheme.outlineVariant),
        background = Color.Black,
        onBackground = Color(scheme.onBackground),
        error = Color(scheme.error),
        errorDim = Color(Hct.fromInt(scheme.errorContainer).withTone(68.0).toInt()),
        errorContainer = Color(scheme.errorContainer),
        onError = Color(scheme.onError),
        onErrorContainer = Color(scheme.onErrorContainer),
    )
}

internal object WearLayout {
    val itemSpacing = 4.dp
    val compactSpacing = 2.dp
    val cardPadding = CardDefaults.ContentPadding
    val sectionPadding = ButtonDefaults.ContentPadding.calculateStartPadding(LayoutDirection.Ltr)
}

@Composable
fun WearDirtyFragTheme(content: @Composable () -> Unit) {
    val seed = colorResource(android.R.color.system_accent1_500).toArgb()
    val colorScheme = remember(seed) { dirtyFragColors(seed) }
    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
