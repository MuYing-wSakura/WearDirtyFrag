package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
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
    val canScrollForward by remember(listState) { derivedStateOf { listState.canScrollForward } }
    val canScrollBackward by remember(listState) { derivedStateOf { listState.canScrollBackward } }

    LaunchedEffect(selectedLogFileName) {
        listState.scrollToItem(0)
    }

    WearScreenList(
        title = stringResource(R.string.last_run_log),
        modifier = modifier,
        onBack = onBack,
        listState = listState,
    ) { spec ->
        item(key = "log-menu") {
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
            item(key = "jump-to-end") {
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val lastIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                            listState.animateScrollToItem(lastIndex)
                        }
                    },
                    enabled = canScrollForward,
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
            logLineItems(lines, spec)
            item(key = "jump-to-start") {
                FilledTonalButton(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    enabled = canScrollBackward,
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
            item(key = "log-empty") {
                Box(modifier = listTextItem(spec)) { LogEmptyState() }
            }
        }
    }
}

data class LogLine(
    val text: String,
    val header: Boolean,
)
