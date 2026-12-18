package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.flow.first

@Composable
fun RunProgressScreen(
    state: UiState,
    onOpenLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    val progress = (state.runStep.toFloat() / UiState.RUN_STEPS).coerceIn(0f, 1f)
    val compact = LocalConfiguration.current.screenWidthDp < 210
    val iconContainerSize = if (compact) 36.dp else 44.dp
    val iconSize = if (compact) 20.dp else 24.dp

    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        scrollIndicator = {},
    ) { contentPadding ->
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    WearLayout.compactSpacing,
                    Alignment.CenterVertically,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .size(iconContainerSize)
                        .background(
                            color = if (!state.running && !state.rooted && !pending) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = MaterialTheme.shapes.medium,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = indicatorIcon,
                        contentDescription = null,
                        modifier = Modifier.size(iconSize),
                        tint = indicatorColor,
                    )
                }
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.titleSmall
                    else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = indicatorColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (phase.isNotEmpty()) {
                    Text(
                        text = phase,
                        style = if (compact) MaterialTheme.typography.bodySmall
                        else MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = step,
                    style = if (compact) MaterialTheme.typography.titleSmall
                    else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = indicatorColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (authorizationHint.isNotEmpty()) {
                    Text(
                        text = authorizationHint,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CompactButton(
                    onClick = onOpenLog,
                    colors = ButtonDefaults.childButtonColors(),
                    label = {
                        Text(
                            text = stringResource(R.string.run_view_log),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(CircularProgressIndicatorDefaults.FullScreenPadding),
                startAngle = 300f,
                endAngle = 240f,
                colors = ProgressIndicatorDefaults.colors(
                    indicatorColor = indicatorColor,
                    trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f),
                ),
                strokeWidth = CircularProgressIndicatorDefaults.smallStrokeWidth,
            )
        }
    }
}

@Composable
fun RunLogScreen(
    state: UiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    LaunchedEffect(state.running, state.logLines.size) {
        if (!state.running) {
            listState.scrollToItem(0)
            return@LaunchedEffect
        }
        if (state.logLines.isNotEmpty()) {
            // Wait for layout to include the latest log batch before scrolling to the end.
            val totalItemsCount = snapshotFlow { listState.layoutInfo.totalItemsCount }
                .first { it >= state.logLines.size + 1 }
            listState.animateScrollToItem((totalItemsCount - 1).coerceAtLeast(0))
        }
    }

    WearScreenList(
        title = stringResource(R.string.run_log_title),
        modifier = modifier,
        onBack = onBack,
        listState = listState,
    ) { spec ->
        if (state.logLines.isEmpty()) {
            item(key = "run-log-empty") {
                Box(modifier = listTextItem(spec).fillMaxWidth()) { LogEmptyState() }
            }
        } else {
            logLineItems(state.logLines, spec)
        }
    }
}
