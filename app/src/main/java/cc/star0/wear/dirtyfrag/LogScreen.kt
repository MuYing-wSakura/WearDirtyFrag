package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.launch

@Composable
fun LogScreen(
    lines: List<LogLine>,
    selectedLogFileName: String?,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    val headerColor = MaterialTheme.colorScheme.primary
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant
    val headerStyle = MaterialTheme.typography.labelMedium
    val bodyStyle = MaterialTheme.typography.bodySmall
    var lastSelectedLogFileName by rememberSaveable { mutableStateOf(selectedLogFileName) }

    if (selectedLogFileName != lastSelectedLogFileName) {
        LaunchedEffect(selectedLogFileName) {
            lastSelectedLogFileName = selectedLogFileName
            listState.scrollToItem(0)
        }
    }

    WearScreenList(
        title = stringResource(R.string.last_run_log),
        modifier = modifier,
        onBack = onBack,
        listState = listState,
    ) { spec ->
        item(key = "log-menu", contentType = "action-button") {
            FilledTonalButton(
                onClick = onOpenMenu,
                icon = { Icon(Icons.Rounded.MoreVert, null, Modifier.size(ButtonDefaults.IconSize)) },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(
                    text = stringResource(R.string.log_menu),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (lines.isNotEmpty()) {
            item(key = "jump-to-end", contentType = "action-button") {
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val info = listState.layoutInfo
                            val lastIndex = (info.totalItemsCount - 1).coerceAtLeast(0)
                            listState.animateScrollToItem(
                                index = lastIndex,
                                scrollOffset = info.viewportSize.height / 2,
                            )
                        }
                    },
                    enabled = listState.canScrollForward,
                    icon = { Icon(Icons.Rounded.ArrowDownward, null, Modifier.size(ButtonDefaults.IconSize)) },
                    modifier = buttonListItem(spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text(
                        text = stringResource(R.string.scroll_to_bottom),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            logLineItems(lines, spec, headerColor, bodyColor, headerStyle, bodyStyle)
            item(key = "jump-to-start", contentType = "action-button") {
                FilledTonalButton(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    enabled = listState.canScrollBackward,
                    icon = { Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(ButtonDefaults.IconSize)) },
                    modifier = buttonListItem(spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text(
                        text = stringResource(R.string.scroll_to_top),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            item(key = "log-empty", contentType = "empty-state") {
                LogEmptyState(modifier = listTextItem(spec))
            }
        }
    }
}

data class LogLine(
    val text: String,
    val header: Boolean,
)
