package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec

internal enum class HomeStatusKind {
    SetupPermission,
    SetupManager,
    SetupBoth,
    Running,
    Rooted,
    AuthPending,
    RebootRequired,
    Failed,
    Unsupported,
    Unverified,
    Ready,
}

internal enum class HomeStatusTone {
    Ready,
    Success,
    Caution,
    Error,
    Neutral,
}

internal data class HomeStatusModel(
    val kind: HomeStatusKind,
    val title: String,
    val detail: String,
    val tone: HomeStatusTone,
    val icon: ImageVector,
)

internal data class HomeStatusDialogModel(
    val title: String,
    val body: String,
    val note: String?,
    val hasActions: Boolean,
    val tone: HomeStatusTone,
    val icon: ImageVector,
)

@Composable
internal fun homeStatusModel(state: UiState): HomeStatusModel {
    val permissionMissing = !state.hasPackageVisibility
    val managerMissing = state.suManagerPkg == null
    return when {
        permissionMissing || managerMissing -> {
            val kind = when {
                permissionMissing && managerMissing -> HomeStatusKind.SetupBoth
                permissionMissing -> HomeStatusKind.SetupPermission
                else -> HomeStatusKind.SetupManager
            }
            HomeStatusModel(
                kind = kind,
                title = stringResource(R.string.status_bar_setup_title),
                detail = stringResource(
                    when (kind) {
                        HomeStatusKind.SetupBoth -> R.string.status_bar_setup_both
                        HomeStatusKind.SetupPermission -> R.string.status_bar_setup_permission
                        else -> R.string.status_bar_setup_manager
                    },
                ),
                tone = HomeStatusTone.Caution,
                icon = Icons.Rounded.Settings,
            )
        }
        state.running -> HomeStatusModel(
            kind = HomeStatusKind.Running,
            title = stringResource(R.string.status_bar_running_title),
            detail = stringResource(R.string.status_bar_running_sub),
            tone = HomeStatusTone.Neutral,
            icon = Icons.Rounded.Autorenew,
        )
        state.rooted -> HomeStatusModel(
            kind = HomeStatusKind.Rooted,
            title = stringResource(R.string.status_bar_rooted_title),
            detail = stringResource(R.string.status_bar_rooted_sub),
            tone = HomeStatusTone.Success,
            icon = Icons.Rounded.CheckCircle,
        )
        state.rootAuthorizationPending -> HomeStatusModel(
            kind = HomeStatusKind.AuthPending,
            title = stringResource(R.string.status_bar_auth_title),
            detail = stringResource(R.string.status_bar_auth_sub),
            tone = HomeStatusTone.Caution,
            icon = Icons.Rounded.HourglassTop,
        )
        state.hookedNoRoot -> HomeStatusModel(
            kind = HomeStatusKind.RebootRequired,
            title = stringResource(R.string.status_bar_reboot_title),
            detail = stringResource(R.string.status_bar_reboot_sub),
            tone = HomeStatusTone.Caution,
            icon = Icons.Rounded.RestartAlt,
        )
        state.failed -> HomeStatusModel(
            kind = HomeStatusKind.Failed,
            title = stringResource(R.string.status_bar_failed_title),
            detail = stringResource(R.string.status_bar_failed_sub),
            tone = HomeStatusTone.Error,
            icon = Icons.Rounded.Error,
        )
        !state.kernelKmiSupported -> HomeStatusModel(
            kind = HomeStatusKind.Unsupported,
            title = stringResource(R.string.status_bar_unsupported_title),
            detail = stringResource(R.string.status_bar_unsupported_sub),
            tone = HomeStatusTone.Error,
            icon = Icons.Rounded.Block,
        )
        !state.kernelSupported -> HomeStatusModel(
            kind = HomeStatusKind.Unverified,
            title = stringResource(R.string.status_bar_unverified_title),
            detail = stringResource(R.string.status_bar_unverified_sub),
            tone = HomeStatusTone.Caution,
            icon = Icons.Rounded.Warning,
        )
        else -> HomeStatusModel(
            kind = HomeStatusKind.Ready,
            title = stringResource(R.string.status_bar_ready_title),
            detail = stringResource(R.string.status_bar_ready_sub),
            tone = HomeStatusTone.Ready,
            icon = Icons.Rounded.PlayArrow,
        )
    }
}

@Composable
internal fun homeStatusDialogModel(status: HomeStatusModel): HomeStatusDialogModel? =
    when (status.kind) {
        HomeStatusKind.SetupPermission, HomeStatusKind.SetupManager, HomeStatusKind.SetupBoth -> {
            val body = when (status.kind) {
                HomeStatusKind.SetupBoth -> stringResource(
                    R.string.status_permission_and_manager_missing,
                    stringResource(R.string.permission_read_app_list),
                )
                HomeStatusKind.SetupPermission -> stringResource(
                    R.string.status_permission_missing,
                    stringResource(R.string.permission_read_app_list),
                )
                else -> stringResource(R.string.status_manager_missing)
            }
            HomeStatusDialogModel(
                title = status.title,
                body = body,
                note = null,
                hasActions = true,
                tone = status.tone,
                icon = status.icon,
            )
        }
        HomeStatusKind.Running, HomeStatusKind.Rooted -> null
        HomeStatusKind.AuthPending -> HomeStatusDialogModel(
            title = status.title,
            body = stringResource(R.string.root_manager_authorization_hint),
            note = null,
            hasActions = true,
            tone = status.tone,
            icon = status.icon,
        )
        HomeStatusKind.RebootRequired -> HomeStatusDialogModel(
            title = status.title,
            body = stringResource(R.string.status_reboot_reason),
            note = null,
            hasActions = false,
            tone = status.tone,
            icon = status.icon,
        )
        HomeStatusKind.Failed -> HomeStatusDialogModel(
            title = status.title,
            body = stringResource(R.string.status_dialog_failed_body),
            note = null,
            hasActions = false,
            tone = status.tone,
            icon = status.icon,
        )
        HomeStatusKind.Unsupported -> HomeStatusDialogModel(
            title = status.title,
            body = stringResource(R.string.status_dialog_unsupported_body),
            note = null,
            hasActions = false,
            tone = status.tone,
            icon = status.icon,
        )
        HomeStatusKind.Unverified -> HomeStatusDialogModel(
            title = stringResource(R.string.notice_risk_title),
            body = stringResource(R.string.notice_risk_body),
            note = stringResource(R.string.status_dialog_risk_note_unverified),
            hasActions = true,
            tone = HomeStatusTone.Caution,
            icon = Icons.Rounded.Warning,
        )
        HomeStatusKind.Ready -> HomeStatusDialogModel(
            title = stringResource(R.string.notice_risk_title),
            body = stringResource(R.string.notice_risk_body),
            note = null,
            hasActions = true,
            tone = HomeStatusTone.Caution,
            icon = Icons.Rounded.Warning,
        )
    }

@Composable
private fun homeStatusButtonColors(tone: HomeStatusTone): ButtonColors {
    val colors = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    return when (tone) {
        HomeStatusTone.Ready, HomeStatusTone.Success -> ButtonDefaults.buttonColors()
        HomeStatusTone.Neutral -> ButtonDefaults.filledTonalButtonColors()
        HomeStatusTone.Caution -> ButtonDefaults.buttonColors(
            containerColor = semantic.warningContainer,
            contentColor = semantic.onWarningContainer,
            secondaryContentColor = semantic.onWarningContainer,
            iconColor = semantic.onWarningContainer,
        )
        HomeStatusTone.Error -> ButtonDefaults.buttonColors(
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
            secondaryContentColor = colors.onErrorContainer,
            iconColor = colors.onErrorContainer,
        )
    }
}

@Composable
internal fun HomeStatusBar(
    model: HomeStatusModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        transformation = transformation,
        colors = homeStatusButtonColors(model.tone),
        icon = {
            Icon(
                imageVector = model.icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        },
        secondaryLabel = {
            WearMarqueeText(
                text = model.detail,
                maxLines = 2,
                style = MaterialTheme.typography.bodyExtraSmall,
            )
        },
    ) {
        WearMarqueeText(
            text = model.title,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HomeStatusDialog(
    dialog: HomeStatusDialogModel,
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val transformationSpec = rememberTransformationSpec()
    val iconTint = if (dialog.tone == HomeStatusTone.Error) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val iconSlot: @Composable () -> Unit = {
        Icon(
            imageVector = dialog.icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.LargeIconSize),
            tint = iconTint,
        )
    }
    val titleSlot: @Composable () -> Unit = { Text(dialog.title) }
    val textSlot: @Composable () -> Unit = {
        Text(listOfNotNull(dialog.body, dialog.note).joinToString("\n\n"))
    }
    if (dialog.hasActions) {
        AlertDialog(
            visible = visible,
            onDismissRequest = onDismiss,
            transformationSpec = transformationSpec,
            icon = iconSlot,
            title = titleSlot,
            text = textSlot,
            confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onConfirm) },
            dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
        )
    } else {
        AlertDialog(
            visible = visible,
            onDismissRequest = onDismiss,
            transformationSpec = transformationSpec,
            icon = iconSlot,
            title = titleSlot,
            text = textSlot,
            edgeButton = { AlertDialogDefaults.EdgeButton(onClick = onDismiss) },
        )
    }
}
