package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ScreenScaffold

@Composable
internal fun TipCodeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepScreenBrightEffect()
    ScreenScaffold(
        modifier = modifier.fillMaxSize().background(Color.White),
        timeText = {},
        scrollIndicator = {},
    ) {
        Image(
            painter = painterResource(R.drawable.tipcode),
            contentDescription = stringResource(R.string.wechat_tip_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
                .clickable(onClickLabel = stringResource(R.string.back), onClick = onBack),
        )
    }
}
