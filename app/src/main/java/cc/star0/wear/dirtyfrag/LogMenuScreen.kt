package cc.star0.wear.dirtyfrag

import android.content.ClipData
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import kotlinx.coroutines.launch

@Composable
fun LogMenuScreen(
    rawText: String,
    logFileNames: List<String>,
    selectedLogFileName: String?,
    onSelectLog: (String) -> Unit,
    onCopied: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transformationSpec = rememberTransformationSpec()
    var showLogPicker by rememberSaveable { mutableStateOf(false) }
    var pendingLogFileName by rememberSaveable { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val hasLogText = rawText.isNotBlank()
    val clipLabel = stringResource(R.string.last_run_log)

    WearScreenList(stringResource(R.string.log_menu), modifier, onBack = onBack) { spec ->
        item(key = "select-log", contentType = "action-button") {
            FilledTonalButton(
                enabled = logFileNames.isNotEmpty(),
                onClick = {
                    pendingLogFileName = selectedLogFileName
                    showLogPicker = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(
                    text = stringResource(R.string.select_log),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "copy", contentType = "action-button") {
            FilledTonalButton(
                enabled = hasLogText,
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText(clipLabel, rawText)),
                        )
                        onCopied()
                    }
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(
                    text = stringResource(R.string.copy_log),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "save", contentType = "action-button") {
            FilledTonalButton(
                enabled = hasLogText,
                onClick = onSave,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(
                    text = stringResource(R.string.save_log),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "export", contentType = "action-button") {
            FilledTonalButton(
                enabled = hasLogText,
                onClick = onExport,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(
                    text = stringResource(R.string.share_log),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    AlertDialog(
        visible = showLogPicker && logFileNames.isNotEmpty(),
        onDismissRequest = { showLogPicker = false },
        transformationSpec = transformationSpec,
        title = { Text(stringResource(R.string.select_recent_log)) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    val selected = pendingLogFileName?.takeIf { it in logFileNames }
                    showLogPicker = false
                    selected?.let(onSelectLog)
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = { showLogPicker = false })
        },
    ) {
        items(
            count = logFileNames.size,
            key = { index -> logFileNames[index] },
            contentType = { "log-radio" },
        ) { index ->
            val fileName = logFileNames[index]
            RadioButton(
                selected = pendingLogFileName == fileName,
                onSelect = { pendingLogFileName = fileName },
                modifier = buttonListItem(transformationSpec),
                transformation = SurfaceTransformation(transformationSpec),
                label = {
                    Text(
                        text = fileName,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
