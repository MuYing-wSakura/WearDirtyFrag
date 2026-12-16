package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.launch

@Composable
fun LogScreen(
    lines: List<LogLine>,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    WearScreenList(
        title = stringResource(R.string.last_run_log),
        modifier = modifier,
        onBack = onBack,
        listState = listState,
    ) { spec ->
        item(key = "log-menu") {
            Button(
                onClick = onOpenMenu,
                colors = ButtonDefaults.filledVariantButtonColors(),
                icon = { Icon(Icons.Rounded.MoreVert, null, Modifier.size(ButtonDefaults.IconSize)) },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            ) { Text(stringResource(R.string.log_menu)) }
        }
        if (lines.isNotEmpty()) {
            item(key = "jump-to-end") {
                Button(
                    onClick = { scope.launch { listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1) } },
                    enabled = listState.canScrollForward,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = { Icon(Icons.Rounded.ArrowDownward, null, Modifier.size(ButtonDefaults.IconSize)) },
                    modifier = listItem(spec, minListPadding = true),
                    transformation = SurfaceTransformation(spec),
                ) { Text(stringResource(R.string.scroll_to_bottom)) }
            }
        }
        if (lines.isEmpty()) {
            item {
                Box(modifier = listTextItem(spec)) { LogEmptyState() }
            }
        }
        items(lines.size) { index ->
            val line = lines[index]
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
        if (lines.isNotEmpty()) {
            item(key = "jump-to-start") {
                Button(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    enabled = listState.canScrollBackward,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = { Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(ButtonDefaults.IconSize)) },
                    modifier = listItem(spec, minListPadding = true),
                    transformation = SurfaceTransformation(spec),
                ) { Text(stringResource(R.string.scroll_to_top)) }
            }
        }
    }
}

data class LogLine(
    val text: String,
    val header: Boolean,
)
