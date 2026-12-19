package cc.star0.wear.dirtyfrag

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.material3.ScreenScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun TipCodeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val description = stringResource(R.string.wechat_tip_description)
    val backLabel = stringResource(R.string.back)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(context.resources, R.drawable.tipcode)?.asImageBitmap()
        }
    }
    KeepScreenBrightEffect()
    ScreenScaffold(
        modifier = modifier.fillMaxSize().background(Color.White),
        timeText = {},
        scrollIndicator = {},
    ) {
        val loadedBitmap = bitmap
        if (loadedBitmap != null) {
            Image(
                bitmap = loadedBitmap,
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
                    .clickable(onClickLabel = backLabel, onClick = onBack),
            )
        } else {
            Spacer(
                modifier = Modifier.fillMaxSize()
                    .clickable(onClickLabel = backLabel, onClick = onBack)
                    .semantics { contentDescription = description },
            )
        }
    }
}
