package cc.star0.wear.dirtyfrag

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text

@Composable
internal fun QrCodeScreen(
    url: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(url) {
        try {
            LinkQrCode.encode(url)
        } catch (e: Exception) {
            Log.e("QrCodeScreen", "Failed to encode QR code for $url", e)
            null
        }
    }
    val description = stringResource(R.string.qr_code_description, url)
    val backLabel = stringResource(R.string.back)
    KeepScreenBrightEffect()
    ScreenScaffold(
        modifier = modifier.fillMaxSize().background(Color.White),
        timeText = {},
        scrollIndicator = {},
    ) { contentPadding ->
        if (matrix == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(onClickLabel = backLabel, onClick = onBack)
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
            }
            return@ScreenScaffold
        }
        // Cache all QR modules in a single Path per layout size to avoid per-frame layout math and drawRect loops.
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClickLabel = backLabel, onClick = onBack)
                .semantics { contentDescription = description }
                .drawWithCache {
                    val qrPath = try {
                        val layout = LinkQrCode.layout(size.width.toInt(), size.height.toInt(), matrix.width)
                        val unit = layout.unit.toFloat()
                        Path().apply {
                            for (y in 0 until matrix.height) {
                                val top = layout.top + y * unit
                                val bottom = top + unit
                                for (x in 0 until matrix.width) {
                                    if (matrix[x, y]) {
                                        val left = layout.left + x * unit
                                        addRect(Rect(left, top, left + unit, bottom))
                                    }
                                }
                            }
                        }
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                    onDrawBehind {
                        if (qrPath != null) {
                            drawPath(path = qrPath, color = Color.Black)
                        }
                    }
                },
        )
    }
}

@Composable
internal fun KeepScreenBrightEffect() {
    val context = LocalContext.current
    val window = remember(context) { context.activity()?.window } ?: return
    DisposableEffect(window) {
        val previousBrightness = window.attributes.screenBrightness
        val keptScreenOn = (window.attributes.flags and
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        val attributes = window.attributes
        attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        window.attributes = attributes
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            val restoreAttributes = window.attributes
            restoreAttributes.screenBrightness = previousBrightness
            window.attributes = restoreAttributes
            if (!keptScreenOn) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
