package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.AlertDialogContent
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec

@Composable
fun SuManagerDialog(
    visible: Boolean,
    managers: List<SuManagerEntry>,
    selectedPkg: String?,
    onConfirm: (SuManagerEntry?) -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingPkg by remember { mutableStateOf(selectedPkg) }
    LaunchedEffect(visible, selectedPkg) {
        if (visible) pendingPkg = selectedPkg
    }

    val spec = rememberTransformationSpec()
    SystemBackDialog(
        visible = visible,
        onDismissRequest = onDismiss,
    ) {
        AlertDialogContent(
            transformationSpec = spec,
            verticalArrangement = HomeDialogVerticalArrangement,
            contentPadding = homeDialogContentPadding(),
            icon = {
                Icon(
                    Icons.Filled.Terminal,
                    contentDescription = null,
                    Modifier.size(ButtonDefaults.LargeIconSize),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(stringResource(R.string.su_manager)) },
            dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
            confirmButton = {
                AlertDialogDefaults.ConfirmButton(onClick = {
                    onConfirm(managers.firstOrNull { it.packageName == pendingPkg })
                })
            },
        ) {
            if (managers.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.su_manager_not_found),
                        modifier = listItem(spec),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            items(managers.size) { index ->
                val entry = managers[index]
                val selected = entry.packageName == pendingPkg
                RadioButton(
                    selected = selected,
                    onSelect = { pendingPkg = entry.packageName },
                    icon = { ManagerIcon(entry.icon, Modifier.size(ButtonDefaults.IconSize)) },
                    label = { Text(entry.label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = { Text(entry.packageName) },
                    transformation = SurfaceTransformation(spec),
                    modifier = listItem(spec, minListPadding = true),
                )
            }
        }
    }
}
