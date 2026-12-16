package cc.star0.wear.dirtyfrag

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.wear.compose.material3.SurfaceTransformation

@Composable
fun StatusCard(
    state: UiState,
    onRunConfirmed: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenManager: () -> Unit,
    onPickSuManager: () -> Unit,
    onRequestPackageVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
) {
    val status = homeStatusModel(state)
    val dialog = homeStatusDialogModel(state)
    var dialogVisible by remember(status.kind) { mutableStateOf(false) }
    HomeStatusBar(
        model = status,
        onClick = {
            when (status.kind) {
                HomeStatusKind.Running -> onOpenProgress()
                HomeStatusKind.Rooted -> onOpenManager()
                HomeStatusKind.AuthPending -> if (state.hideWarnings) onOpenManager() else dialogVisible = true
                HomeStatusKind.Ready, HomeStatusKind.Unverified ->
                    if (state.hideWarnings) onRunConfirmed() else dialogVisible = true
                HomeStatusKind.RebootRequired -> if (!state.hideWarnings) dialogVisible = true
                else -> dialogVisible = true
            }
        },
        modifier = modifier,
        transformation = transformation,
    )
    if (dialog != null) {
        HomeStatusDialog(
            dialog = dialog,
            visible = dialogVisible,
            onConfirm = {
                dialogVisible = false
                when (status.kind) {
                    HomeStatusKind.SetupPermission, HomeStatusKind.SetupBoth ->
                        onRequestPackageVisibility()
                    HomeStatusKind.SetupManager -> onPickSuManager()
                    HomeStatusKind.AuthPending -> onOpenManager()
                    HomeStatusKind.Ready, HomeStatusKind.Unverified -> onRunConfirmed()
                    else -> Unit
                }
            },
            onDismiss = { dialogVisible = false },
        )
    }
}
