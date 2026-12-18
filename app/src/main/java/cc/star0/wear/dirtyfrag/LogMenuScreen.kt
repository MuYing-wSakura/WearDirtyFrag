package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.wear.compose.material3.AlertDialogContent
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec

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
    var showLogPicker by remember { mutableStateOf(false) }
    var pendingLogFileName by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    WearScreenList(stringResource(R.string.log_menu), modifier, onBack = onBack) { spec ->
        item(key = "select-log") {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = {
                    pendingLogFileName = selectedLogFileName
                    showLogPicker = true
                },
                icon = {
                    Icon(
                        Icons.Filled.Description,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(stringResource(R.string.select_log))
            }
        }
        item(key = "copy") {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = {
                    clipboard.setText(AnnotatedString(rawText))
                    onCopied()
                },
                icon = {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(stringResource(R.string.copy_log))
            }
        }
        item(key = "save") {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = onSave,
                icon = {
                    Icon(
                        Icons.Filled.Save,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(stringResource(R.string.save_log))
            }
        }
        item(key = "export") {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = onExport,
                icon = {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            ) {
                Text(stringResource(R.string.share_log))
            }
        }
    }
    SystemBackDialog(
        visible = showLogPicker,
        onDismissRequest = { showLogPicker = false },
    ) {
        AlertDialogContent(
            transformationSpec = transformationSpec,
            title = { Text(stringResource(R.string.select_recent_log)) },
            confirmButton = {
                AlertDialogDefaults.ConfirmButton(
                    onClick = {
                        val selected = pendingLogFileName
                            ?.takeIf { it in logFileNames }
                        showLogPicker = false
                        selected?.let(onSelectLog)
                    },
                )
            },
            dismissButton = {
                AlertDialogDefaults.DismissButton(onClick = { showLogPicker = false })
            },
        ) {
            items(logFileNames.size) { index ->
                val fileName = logFileNames[index]
                RadioButton(
                    selected = pendingLogFileName == fileName,
                    onSelect = { pendingLogFileName = fileName },
                    modifier = listItem(transformationSpec, minListPadding = true),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = { Text(fileName) },
                )
            }
        }
    }
}
