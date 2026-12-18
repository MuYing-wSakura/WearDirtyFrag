package cc.star0.wear.dirtyfrag

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
        // Draw whole modules at integer pixel coordinates without bitmap filtering.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClickLabel = backLabel, onClick = onBack)
                .semantics { contentDescription = description },
        ) {
            val layout = try {
                LinkQrCode.layout(size.width.toInt(), size.height.toInt(), matrix.width)
            } catch (_: IllegalArgumentException) {
                return@Canvas
            }
            val unit = layout.unit.toFloat()
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(layout.left + x * unit, layout.top + y * unit),
                            size = Size(unit, unit),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeepScreenBrightEffect() {
    val context = LocalContext.current
    val window = remember(context) { context.activity()?.window }
    DisposableEffect(window) {
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val keptScreenOn = ((window?.attributes?.flags ?: 0) and
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        window?.let {
            val attributes = it.attributes
            attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            it.attributes = attributes
            it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.let {
                val attributes = it.attributes
                attributes.screenBrightness = previousBrightness
                it.attributes = attributes
                if (!keptScreenOn) it.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
