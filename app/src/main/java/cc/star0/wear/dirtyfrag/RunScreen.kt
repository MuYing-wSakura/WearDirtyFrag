package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.drawCircularProgressIndicator
import androidx.wear.compose.material3.lazy.TransformationSpec
import kotlinx.coroutines.flow.first

@Composable
fun RunScreen(
    state: UiState,
    onBack: () -> Unit,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    val pending = state.rootAuthorizationPending || state.hookedNoRoot
    val title = stringResource(
        when {
            state.running -> R.string.running
            state.rooted -> R.string.rooted
            pending -> R.string.status_root_check_manager
            else -> R.string.progress_failure
        },
    )
    val indicatorColor = when {
        state.running || pending -> MaterialTheme.colorScheme.primary
        state.rooted -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    LaunchedEffect(state.running, state.logLines.size) {
        if (!state.running) {
            listState.scrollToItem(0)
            return@LaunchedEffect
        }
        if (state.logLines.isNotEmpty()) {
            // Wait for layout to include the latest log batch before choosing the last item.
            val totalItemsCount = snapshotFlow { listState.layoutInfo.totalItemsCount }
                .first { it >= state.logLines.size + 1 }
            listState.animateScrollToItem(totalItemsCount - 1)
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        RunScreenList(
            modifier = Modifier,
            onBack = onBack.takeUnless { state.running },
            listState = listState,
        ) { spec, viewportHeight ->
            item(key = "progress") {
                val configuration = LocalConfiguration.current
                val density = LocalDensity.current
                val textMeasurer = rememberTextMeasurer()
                val phase = when (state.exploitPhase) {
                    "setup" -> stringResource(R.string.run_step_phase_setup)
                    "exploit" -> stringResource(R.string.run_step_phase_exploit)
                    "init" -> stringResource(R.string.run_step_phase_init)
                    "cleanup" -> stringResource(R.string.run_step_phase_cleanup)
                    else -> ""
                }
                val step = stringResource(R.string.run_step_short, state.runStep, UiState.RUN_STEPS)
                val compact = configuration.screenWidthDp < 180
                val contentInset = if (compact) 20.dp else 28.dp
                val titleStyle = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                    .copy(fontWeight = FontWeight.Bold)
                val phaseStyle = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelMedium
                val stepStyle = titleStyle
                val sidePadding = (configuration.screenWidthDp * 0.14f).dp
                val constraints = Constraints(maxWidth = with(density) {
                    (configuration.screenWidthDp.dp - sidePadding * 2).roundToPx()
                })
                val titleHeight = textMeasurer.measure(title, titleStyle, maxLines = 2, constraints = constraints).size.height
                val phaseHeight = if (phase.isEmpty()) 0 else textMeasurer.measure(phase, phaseStyle, maxLines = 2, constraints = constraints).size.height
                val stepHeight = textMeasurer.measure(step, stepStyle, maxLines = 1, constraints = constraints).size.height
                val textHeight = with(density) { (titleHeight + phaseHeight + stepHeight).toDp() } + WearLayout.itemSpacing * 3
                val iconSize = minOf((configuration.screenWidthDp * 0.32f).dp, (viewportHeight - contentInset * 2 - textHeight).coerceAtLeast(32.dp))
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .height(maxOf(viewportHeight, textHeight + iconSize + contentInset * 2))
                        .padding(horizontal = sidePadding, vertical = contentInset)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(WearLayout.itemSpacing, Alignment.CenterVertically),
                ) {
                    Icon(Icons.Rounded.Watch, null, Modifier.size(iconSize), tint = indicatorColor)
                    Text(
                        text = title,
                        style = titleStyle,
                        color = indicatorColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.fillMaxWidth().height(with(density) { phaseHeight.toDp() }), contentAlignment = Alignment.Center) {
                        if (phase.isNotEmpty()) {
                            Text(
                                text = phase,
                                style = phaseStyle,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.run_step_short, state.runStep, UiState.RUN_STEPS),
                        style = stepStyle,
                        fontWeight = FontWeight.Bold,
                        color = indicatorColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (pending && !state.running && !state.rooted) {
                item(key = "authorization-hint") {
                    Text(
                        text = stringResource(R.string.root_manager_authorization_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = listTextItem(spec).padding(horizontal = (LocalConfiguration.current.screenWidthDp * 0.14f).dp),
                    )
                }
            }

            if (!state.running && (state.rooted || pending)) {
                item(key = "open-manager") {
                    Button(
                        onClick = onOpenManager,
                        colors = ButtonDefaults.filledVariantButtonColors(),
                        icon = { Icon(Icons.Rounded.Terminal, null, Modifier.size(ButtonDefaults.IconSize)) },
                        modifier = listItem(spec, minListPadding = true),
                        transformation = SurfaceTransformation(spec),
                    ) { Text(stringResource(R.string.open_su_manager)) }
                }
            }
            items(state.logLines.size) { index ->
                val line = state.logLines[index]
                Text(
                    text = line.text,
                    color = if (line.header) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = if (line.header) MaterialTheme.typography.labelMedium
                        else MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = listTextItem(spec).padding(horizontal = WearLayout.sectionPadding),
                )
            }
        }
        RunEdgeProgressIndicator(
            progress = state.runStep.toFloat() / UiState.RUN_STEPS,
            indicatorColor = indicatorColor,
        )
    }
}

@Composable
private fun RunScreenList(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    content: TransformingLazyColumnScope.(TransformationSpec, Dp) -> Unit,
) {
    val spec = rememberWearTransformationSpec()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val fling = ScrollableDefaults.flingBehavior()
    val behavior = RotaryScrollableDefaults.behavior(listState, fling)
    // The 1.7.2 factory also creates a new accumulator on every call.
    // Keep crown scroll animations alive across recompositions.
    val rotaryBehavior = remember(listState, fling, density, configuration) { behavior }
    val hasFooter = onBack != null
    val footerIcon = Icons.AutoMirrored.Rounded.ArrowBack
    val footerLabel = stringResource(R.string.back)
    val footerAction: () -> Unit = { onBack?.invoke() }
    val round = configuration.isScreenRound
    val listContent: @Composable (PaddingValues) -> Unit = { contentPadding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight - contentPadding.calculateTopPadding()
            TransformingLazyColumn(
                state = listState,
                flingBehavior = fling,
                rotaryScrollableBehavior = rotaryBehavior,
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WearLayout.itemSpacing),
            ) {
                content(spec, viewportHeight)
                if (!round && hasFooter) {
                    item(key = "page-back") {
                        Button(
                            colors = ButtonDefaults.filledVariantButtonColors(),
                            onClick = footerAction,
                            icon = { Icon(footerIcon, contentDescription = null) },
                            modifier = listItem(spec, minListPadding = true),
                            transformation = SurfaceTransformation(spec),
                        ) { Text(footerLabel) }
                    }
                }
            }
        }
    }
    if (round && hasFooter) {
        ScreenScaffold(
            scrollState = listState,
            modifier = modifier,
            scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
            edgeButton = {
                EdgeButton(
                    onClick = footerAction,
                    modifier = Modifier.scrollable(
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
        scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
    ) { listContent(it) }
}

@Composable
private fun RunEdgeProgressIndicator(progress: Float, indicatorColor: Color) {
    val colors = ProgressIndicatorDefaults.colors(
        indicatorColor = indicatorColor,
        trackColor = indicatorColor.copy(alpha = 0.4f),
    )
    val strokeWidth = CircularProgressIndicatorDefaults.smallStrokeWidth
    val round = LocalConfiguration.current.isScreenRound
    Spacer(
        Modifier.fillMaxSize()
            .padding(CircularProgressIndicatorDefaults.FullScreenPadding)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) }
            .drawWithCache {
                if (round) {
                    return@drawWithCache onDrawBehind {
                        drawCircularProgressIndicator(
                            progress = progress,
                            colors = colors,
                            strokeWidth = strokeWidth,
                            startAngle = 300f,
                            endAngle = 240f,
                        )
                    }
                }
                val inset = strokeWidth.toPx() / 2f
                val right = size.width - inset
                val bottom = size.height - inset
                val radius = minOf(right - inset, bottom - inset) * 0.12f
                // Static half-width notch leaves room for the scaffold's square-screen time.
                val outline = Path().apply {
                    moveTo(size.width * 0.75f, inset)
                    lineTo(right - radius, inset)
                    arcTo(Rect(right - radius * 2, inset, right, inset + radius * 2), 270f, 90f, false)
                    lineTo(right, bottom - radius)
                    arcTo(Rect(right - radius * 2, bottom - radius * 2, right, bottom), 0f, 90f, false)
                    lineTo(inset + radius, bottom)
                    arcTo(Rect(inset, bottom - radius * 2, inset + radius * 2, bottom), 90f, 90f, false)
                    lineTo(inset, inset + radius)
                    arcTo(Rect(inset, inset, inset + radius * 2, inset + radius * 2), 180f, 90f, false)
                    lineTo(size.width * 0.25f, inset)
                }
                val measure = PathMeasure().apply { setPath(outline, false) }
                val segment = Path()
                measure.getSegment(0f, measure.length * progress, segment, true)
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(outline, colors.trackBrush, style = stroke)
                    drawPath(segment, colors.indicatorBrush, style = stroke)
                }
            },
    )
}
