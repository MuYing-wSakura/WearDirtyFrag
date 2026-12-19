package cc.star0.wear.dirtyfrag

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

@Composable
internal fun TransformingLazyColumnItemScope.listItem(
    spec: TransformationSpec,
    minVerticalPadding: Dp? = null,
): Modifier {
    val transformed = Modifier.transformedHeight(this, spec)
    val padded = if (minVerticalPadding != null) {
        transformed.minimumVerticalContentPadding(minVerticalPadding)
    } else {
        transformed
    }
    return padded.fillMaxWidth()
}

@Composable
internal fun TransformingLazyColumnItemScope.buttonListItem(spec: TransformationSpec): Modifier =
    listItem(spec, ButtonDefaults.minimumVerticalListContentPadding)

@Composable
internal fun TransformingLazyColumnItemScope.cardListItem(spec: TransformationSpec): Modifier =
    listItem(spec, CardDefaults.minimumVerticalListContentPadding)

@Composable
internal fun TransformingLazyColumnItemScope.listTextItem(spec: TransformationSpec): Modifier =
    listItem(spec).graphicsLayer {
        with(spec) {
            applyContainerTransformation(scrollProgress)
            applyContentTransformation(scrollProgress)
        }
    }

@Composable
internal fun WearMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1,
) {
    val reduceMotion = LocalReduceMotion.current
    val marqueeModifier = if (!reduceMotion && maxLines == 1) {
        Modifier.basicMarquee(iterations = Int.MAX_VALUE)
    } else {
        Modifier
    }
    Text(
        text = text,
        modifier = modifier.then(marqueeModifier),
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun ManagerIcon(
    drawable: Drawable?,
    modifier: Modifier = Modifier,
    iconSize: Dp = ButtonDefaults.IconSize,
) {
    if (drawable == null) return
    val sizePx = with(LocalDensity.current) { iconSize.roundToPx().coerceAtLeast(1) }
    val bitmap = remember(drawable, sizePx) {
        val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        copy.setBounds(0, 0, sizePx, sizePx)
        copy.draw(canvas)
        bmp.asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
internal fun WearScreenList(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    bottomInset: Dp = 0.dp,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val spec = rememberTransformationSpec()
    val backLabel = stringResource(R.string.back)
    val layoutDirection = LocalLayoutDirection.current

    val listBody: @Composable BoxScope.(PaddingValues) -> Unit = { contentPadding ->
        val effectivePadding = if (bottomInset > 0.dp && onBack == null) {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + bottomInset,
            )
        } else {
            contentPadding
        }
        TransformingLazyColumn(
            state = listState,
            contentPadding = effectivePadding,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(WearLayout.itemSpacing),
        ) {
            item(key = "page-header", contentType = "page-header") { PageHeader(title, spec) }
            content(spec)
        }
    }

    val indicator: @Composable BoxScope.() -> Unit = {
        if (!LocalScrollCaptureInProgress.current) {
            ScrollIndicator(listState)
        }
    }

    if (onBack != null) {
        ScreenScaffold(
            scrollState = listState,
            modifier = modifier,
            scrollIndicator = indicator,
            edgeButton = {
                EdgeButton(
                    onClick = onBack,
                    modifier = Modifier.scrollable(
                        listState,
                        orientation = Orientation.Vertical,
                        reverseDirection = true,
                        overscrollEffect = rememberOverscrollEffect(),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backLabel,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                }
            },
            content = listBody,
        )
    } else {
        ScreenScaffold(
            scrollState = listState,
            modifier = modifier,
            scrollIndicator = indicator,
            content = listBody,
        )
    }
}

@Composable
private fun TransformingLazyColumnItemScope.PageHeader(title: String, spec: TransformationSpec) {
    ListHeader(
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
            .minimumVerticalContentPadding(
                ListHeaderDefaults.minimumTopListContentPadding,
                ListHeaderDefaults.minimumBottomListContentPadding,
            ),
        transformation = SurfaceTransformation(spec),
    ) {
        Text(
            text = title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun TransformingLazyColumnScope.logLineItems(
    lines: List<LogLine>,
    spec: TransformationSpec,
    headerColor: Color,
    bodyColor: Color,
    headerStyle: TextStyle,
    bodyStyle: TextStyle,
) {
    items(
        count = lines.size,
        key = { index -> index },
        contentType = { index -> if (lines[index].header) "log-header" else "log-line" },
    ) { index ->
        val line = lines[index]
        Text(
            text = line.text,
            color = if (line.header) headerColor else bodyColor,
            style = if (line.header) headerStyle else bodyStyle,
            fontFamily = FontFamily.Monospace,
            modifier = listTextItem(spec).padding(horizontal = WearLayout.sectionPadding),
        )
    }
}

@Composable
internal fun LogEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Description,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.LargeIconSize),
        )
        Text(
            text = stringResource(R.string.no_logs),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}
