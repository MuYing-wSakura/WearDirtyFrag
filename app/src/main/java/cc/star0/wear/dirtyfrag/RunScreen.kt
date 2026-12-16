package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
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
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScrollProgress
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
    val (indicatorColor, indicatorIcon) = when {
        state.running || pending -> MaterialTheme.colorScheme.primary to Icons.Rounded.Watch
        state.rooted -> MaterialTheme.colorScheme.primary to Icons.Rounded.Check
        else -> MaterialTheme.colorScheme.error to Icons.Rounded.PriorityHigh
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
    RunPages(
        modifier = modifier,
        progress = { openLog ->
            ScreenScaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                scrollIndicator = {},
            ) { contentPadding ->
                Box(Modifier.fillMaxSize()) {
                    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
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
                        val authorizationHint = if (pending && !state.running && !state.rooted) {
                            stringResource(R.string.root_manager_authorization_hint)
                        } else {
                            ""
                        }
                        val step = stringResource(R.string.run_step_short, state.runStep, UiState.RUN_STEPS)
                        val compact = configuration.screenWidthDp < 210
                        val contentInset = if (compact) 4.dp else 8.dp
                        val titleStyle = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                            .copy(fontWeight = FontWeight.Bold)
                        val phaseStyle = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelMedium
                        val hintStyle = MaterialTheme.typography.bodySmall
                        val stepStyle = titleStyle
                        val sidePadding = maxWidth * 0.14f
                        val constraints = Constraints(maxWidth = with(density) {
                            (maxWidth - sidePadding * 2).roundToPx()
                        })
                        val titleHeight = textMeasurer.measure(title, titleStyle, maxLines = 2, constraints = constraints).size.height
                        val phaseHeight = if (phase.isEmpty()) 0 else textMeasurer.measure(phase, phaseStyle, maxLines = 2, constraints = constraints).size.height
                        val stepHeight = textMeasurer.measure(step, stepStyle, maxLines = 1, constraints = constraints).size.height
                        val hintHeight = if (authorizationHint.isEmpty()) 0 else textMeasurer.measure(authorizationHint, hintStyle, maxLines = 3, constraints = constraints).size.height
                        val hintLineHeight = if (authorizationHint.isEmpty()) 0 else textMeasurer.measure(authorizationHint, hintStyle, maxLines = 1, constraints = constraints).size.height
                        val textHeight = with(density) { (titleHeight + phaseHeight + stepHeight).toDp() }
                        val gapCount = 3 + (if (phase.isEmpty()) 0 else 1) + (if (authorizationHint.isEmpty()) 0 else 1)
                        // Prioritize progress and the log action, then fit the hint and decorative icon.
                        val availableTextHeight = (maxHeight - contentInset * 2 - 48.dp - 4.dp * gapCount).coerceAtLeast(0.dp)
                        val textScale = if (textHeight > 0.dp) (availableTextHeight / textHeight).coerceAtMost(1f) else 1f
                        val remainingHeight = (availableTextHeight - textHeight).coerceAtLeast(0.dp)
                        val visibleHintHeight = with(density) {
                            minOf(hintHeight.toDp(), remainingHeight).takeIf { it >= hintLineHeight.toDp() } ?: 0.dp
                        }
                        val iconSize = minOf(maxWidth * 0.26f, remainingHeight - visibleHintHeight)
                        val fittedTitleStyle = titleStyle.copy(
                            fontSize = titleStyle.fontSize * textScale,
                            lineHeight = titleStyle.lineHeight * textScale,
                        )
                        val fittedPhaseStyle = phaseStyle.copy(
                            fontSize = phaseStyle.fontSize * textScale,
                            lineHeight = phaseStyle.lineHeight * textScale,
                        )
                        Column(
                            modifier = Modifier.fillMaxSize()
                                .padding(horizontal = sidePadding, vertical = contentInset)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            if (iconSize > 0.dp) {
                                Box(
                                    modifier = Modifier.size(iconSize).background(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        RoundedCornerShape(iconSize * 18f / 52f),
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(indicatorIcon, null, Modifier.size(iconSize * 0.55f), tint = indicatorColor)
                                }
                            }
                            Text(
                                text = title,
                                modifier = Modifier.height(with(density) { titleHeight.toDp() } * textScale),
                                style = fittedTitleStyle,
                                color = indicatorColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (phase.isNotEmpty()) {
                                Text(
                                    text = phase,
                                    modifier = Modifier.height(with(density) { phaseHeight.toDp() } * textScale),
                                    style = fittedPhaseStyle,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = step,
                                modifier = Modifier.height(with(density) { stepHeight.toDp() } * textScale),
                                style = fittedTitleStyle,
                                fontWeight = FontWeight.Bold,
                                color = indicatorColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (visibleHintHeight > 0.dp) {
                                Text(
                                    text = authorizationHint,
                                    modifier = Modifier.height(visibleHintHeight),
                                    style = hintStyle,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = stringResource(R.string.run_view_log),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.width(104.dp)
                                    .heightIn(min = 48.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = openLog,
                                    )
                                    .wrapContentHeight(Alignment.CenterVertically),
                            )
                        }
                    }
                    RunEdgeProgressIndicator(
                        progress = state.runStep.toFloat() / UiState.RUN_STEPS,
                        indicatorColor = indicatorColor,
                    )
                }
            }
        },
        log = { closeLog ->
            RunScreenList(onBack = closeLog, listState = listState) { spec, _ ->
                item(key = "log-title") {
                    Text(
                        text = stringResource(R.string.run_log_title),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = listTextItem(spec).padding(horizontal = WearLayout.sectionPadding),
                    )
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
                        modifier = logTextItem(spec).padding(horizontal = WearLayout.sectionPadding),
                    )
                }
            }
        },
    )
}

@Composable
private fun TransformingLazyColumnItemScope.logTextItem(spec: TransformationSpec): Modifier {
    val top = remember { mutableFloatStateOf(0f) }
    val viewportHeight = with(LocalDensity.current) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    return listItem(spec).graphicsLayer {
        with(spec) { applyContainerTransformation(scrollProgress) }
        // Fade the text by position, not the entire (possibly multi-line) item.
        alpha = 1f
        compositingStrategy = CompositingStrategy.Offscreen
    }.onGloballyPositioned { top.floatValue = it.positionInRoot().y }.drawWithCache {
        val layer = GraphicsLayerScope()
        val colorStops = Array(33) { index ->
            val fraction = index / 32f
            with(spec) {
                layer.applyContentTransformation(
                    TransformingLazyColumnItemScrollProgress(fraction, fraction),
                )
            }
            fraction to Color.White.copy(alpha = layer.alpha)
        }
        onDrawWithContent {
            with(spec) { layer.applyContainerTransformation(scrollProgress) }
            val startY = -top.floatValue / layer.scaleY
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    *colorStops,
                    startY = startY,
                    endY = startY + viewportHeight / layer.scaleY,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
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
private fun RunEdgeProgressIndicator(
    progress: Float,
    indicatorColor: Color,
) {
    val colors = ProgressIndicatorDefaults.colors(
        indicatorColor = indicatorColor,
        trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f),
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
