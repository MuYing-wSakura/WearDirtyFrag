package cc.star0.wear.dirtyfrag

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.lazy.ResponsiveTransformationSpec
import androidx.wear.compose.material3.lazy.TransformationVariableSpec
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import kotlinx.coroutines.launch
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

@Composable
internal fun TransformingLazyColumnItemScope.listItem(
    spec: TransformationSpec,
    minListPadding: Boolean = false,
): Modifier {
    val transformed = Modifier.transformedHeight(this, spec)
    val padded = if (minListPadding) {
        transformed.minimumVerticalContentPadding(
            ButtonDefaults.minimumVerticalListContentPadding,
        )
    } else {
        transformed
    }
    return padded.fillMaxWidth()
}

@Composable
fun ManagerIcon(drawable: Drawable?, modifier: Modifier = Modifier) {
    if (drawable == null) return
    val bitmap = remember(drawable) {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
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
    backToTop: Boolean = false,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    timeText: (@Composable () -> Unit)? = null,
    bottomInset: Dp = 0.dp,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val spec = rememberWearTransformationSpec()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val fling = ScrollableDefaults.flingBehavior()
    val behavior = RotaryScrollableDefaults.behavior(listState, fling)
    // The 1.7.2 factory also creates a new accumulator on every call.
    // Keep crown scroll animations alive across recompositions.
    val rotaryBehavior = remember(listState, fling, density, configuration) { behavior }
    val scope = rememberCoroutineScope()
    val hasFooter = onBack != null || backToTop
    val footerIcon = if (backToTop) Icons.Rounded.VerticalAlignTop else Icons.AutoMirrored.Rounded.ArrowBack
    val footerLabel = stringResource(if (backToTop) R.string.back_to_top else R.string.back)
    val footerAction: () -> Unit = {
        if (backToTop) scope.launch { listState.animateScrollToItem(0) }
        if (!backToTop) onBack?.invoke()
    }
    val footerEnabled = !backToTop || listState.canScrollBackward
    val round = configuration.isScreenRound
    val layoutDirection = LocalLayoutDirection.current
    val listContent: @Composable (PaddingValues) -> Unit = { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            flingBehavior = fling,
            rotaryScrollableBehavior = rotaryBehavior,
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + if (round && hasFooter) 0.dp else bottomInset,
            ),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(WearLayout.itemSpacing),
        ) {
            item(key = "page-header") { PageHeader(title, spec) }
            content(spec)
            if (!round && hasFooter) {
                item(key = "page-back") {
                    Button(
                        colors = ButtonDefaults.filledVariantButtonColors(),
                        onClick = footerAction,
                        enabled = footerEnabled,
                        icon = { Icon(footerIcon, contentDescription = null) },
                        modifier = listItem(spec, minListPadding = true),
                        transformation = SurfaceTransformation(spec),
                    ) { Text(footerLabel) }
                }
            }
        }
    }
    if (round && hasFooter) {
        ScreenScaffold(
            scrollState = listState,
            modifier = modifier,
            timeText = timeText,
            scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
            edgeButton = {
                EdgeButton(
                    onClick = footerAction,
                    enabled = footerEnabled,
                    modifier = Modifier.padding(bottom = bottomInset).scrollable(
                        listState,
                        orientation = Orientation.Vertical,
                        reverseDirection = true,
                        overscrollEffect = rememberOverscrollEffect(),
                    ),
                ) { Icon(footerIcon, contentDescription = footerLabel) }
            },
        ) { listContent(it) }
        return
    }
    ScreenScaffold(
        scrollState = listState,
        modifier = modifier,
        timeText = timeText,
        scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
    ) { listContent(it) }
}

@Composable
private fun TransformingLazyColumnItemScope.PageHeader(title: String, spec: TransformationSpec) {
    val side = maxOf(14.dp, (LocalConfiguration.current.screenWidthDp * 0.073f).dp)
    ListHeader(
        modifier = Modifier.fillMaxWidth()
            .transformedHeight(this, spec)
            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
        contentPadding = PaddingValues(
            start = side,
            end = side,
            top = ListHeaderDefaults.ContentPadding.calculateTopPadding(),
            bottom = ListHeaderDefaults.ContentPadding.calculateBottomPadding(),
        ),
        transformation = SurfaceTransformation(spec),
    ) { Text(title, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
}

@Composable
internal fun TransformingLazyColumnItemScope.listTextItem(spec: TransformationSpec): Modifier =
    listItem(spec).graphicsLayer {
        with(spec) {
            applyContainerTransformation(scrollProgress)
            applyContentTransformation(scrollProgress)
        }
    }

@Composable
internal fun LogEmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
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

@Composable
internal fun rememberWearTransformationSpec(): TransformationSpec {
    if (LocalConfiguration.current.isScreenRound) return rememberTransformationSpec()
    return rememberTransformationSpec(SquareSmallScreenSpec, SquareLargeScreenSpec)
}

private val SquareItemSpec = TransformationVariableSpec(1f)
private val SquareSmallScreenSpec = ResponsiveTransformationSpec.smallScreen(
    containerAlpha = SquareItemSpec,
    contentAlpha = SquareItemSpec,
    scale = SquareItemSpec,
)
private val SquareLargeScreenSpec = ResponsiveTransformationSpec.largeScreen(
    containerAlpha = SquareItemSpec,
    contentAlpha = SquareItemSpec,
    scale = SquareItemSpec,
)
