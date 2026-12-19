package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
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
    var pendingPkg by rememberSaveable { mutableStateOf(selectedPkg) }
    if (visible) {
        SideEffect(selectedPkg) {
            pendingPkg = selectedPkg
        }
    }

    val spec = rememberTransformationSpec()
    val iconSlot: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.LargeIconSize),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    val titleSlot: @Composable () -> Unit = { Text(stringResource(R.string.su_manager)) }

    if (managers.isEmpty()) {
        AlertDialog(
            visible = visible,
            onDismissRequest = onDismiss,
            transformationSpec = spec,
            icon = iconSlot,
            title = titleSlot,
            text = {
                Text(
                    text = stringResource(R.string.su_manager_not_found),
                    textAlign = TextAlign.Center,
                )
            },
            edgeButton = { AlertDialogDefaults.EdgeButton(onClick = onDismiss) },
        )
    } else {
        AlertDialog(
            visible = visible,
            onDismissRequest = onDismiss,
            transformationSpec = spec,
            icon = iconSlot,
            title = titleSlot,
            dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
            confirmButton = {
                AlertDialogDefaults.ConfirmButton(
                    onClick = {
                        onConfirm(managers.firstOrNull { it.packageName == pendingPkg })
                    },
                )
            },
        ) {
            items(
                count = managers.size,
                key = { index -> managers[index].packageName },
                contentType = { "su-manager-radio" },
            ) { index ->
                val entry = managers[index]
                val selected = entry.packageName == pendingPkg
                RadioButton(
                    selected = selected,
                    onSelect = { pendingPkg = entry.packageName },
                    icon = { ManagerIcon(entry.icon, Modifier.size(ButtonDefaults.IconSize)) },
                    label = { Text(entry.label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = entry.packageName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    transformation = SurfaceTransformation(spec),
                    modifier = buttonListItem(spec),
                )
            }
        }
    }
}
