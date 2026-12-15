package cc.star0.wear.dirtyfrag

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text

private const val HoldToConfirmMillis = 1200
private const val HoldReleaseMillis = 180

@Composable
fun StatusCard(
    state: UiState,
    onRunConfirmed: () -> Unit,
    onOpenManager: () -> Unit,
    onPickSuManager: () -> Unit,
    onRequestPackageVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
) {
    val permissionMissing = !state.hasPackageVisibility
    val managerMissing = state.suManagerPkg == null
    val setupRequired = permissionMissing || managerMissing
    val actionable = setupRequired || state.rooted || state.rootAuthorizationPending
    val red = setupRequired ||
        (!state.rooted && !state.rootAuthorizationPending &&
            (state.hookedNoRoot || state.failed || !state.kernelSupported))
    val statusBackground = when {
        setupRequired -> MaterialTheme.colorScheme.errorContainer
        state.rooted -> MaterialTheme.colorScheme.tertiaryContainer
        state.rootAuthorizationPending -> MaterialTheme.colorScheme.primaryContainer
        red -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val statusContent = when {
        setupRequired -> MaterialTheme.colorScheme.onErrorContainer
        state.rooted -> MaterialTheme.colorScheme.onTertiaryContainer
        state.rootAuthorizationPending -> MaterialTheme.colorScheme.onPrimaryContainer
        red -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }
    var showAccessibleConfirmation by remember { mutableStateOf(false) }
    val runLabel = stringResource(R.string.run_exploit)
    val interactionSource = remember { MutableInteractionSource() }
    val buttonPressed by interactionSource.collectIsPressedAsState()
    var cardPressed by remember { mutableStateOf(false) }
    val pressed = buttonPressed || cardPressed
    val hold = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed, state.runEnabled) {
        if (pressed && state.runEnabled) {
            hold.snapTo(0f)
            hold.animateTo(1f, tween(HoldToConfirmMillis, easing = LinearEasing))
            if (state.runEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunConfirmed()
            }
            return@LaunchedEffect
        }
        hold.animateTo(0f, tween(HoldReleaseMillis, easing = LinearEasing))
    }
    val statusPainter = remember(statusBackground, statusContent) {
        object : Painter() {
            override val intrinsicSize = Size.Unspecified

            override fun DrawScope.onDraw() {
                drawRect(statusBackground)
                if (hold.value > 0f) {
                    drawRect(
                        color = statusContent,
                        topLeft = Offset(0f, size.height - 4.dp.toPx()),
                        size = Size(size.width * hold.value, 4.dp.toPx()),
                    )
                }
            }
        }
    }
    val statusModifier = modifier.fillMaxWidth().semantics {
        if (state.runEnabled) {
            customActions = listOf(CustomAccessibilityAction(runLabel) {
                showAccessibleConfirmation = true
                true
            })
        }
    }
    val statusIcon: @Composable () -> Unit = {
        Icon(
            imageVector = statusGlyph(state),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
    }
    val statusLabel: @Composable () -> Unit = {
        HomeStatusLabel(
            title = statusTitle(state),
            subtitle = if (state.runEnabled) stringResource(R.string.run_hold_hint) else statusSubtitle(state),
            tag = if (state.runEnabled && state.kernelSupported) stringResource(R.string.status_matched) else null,
            color = statusContent,
            secondaryStyle = if (!red && !state.rootAuthorizationPending && !state.hookedNoRoot)
                MaterialTheme.typography.bodyExtraSmall else MaterialTheme.typography.labelSmall,
        )
    }
    if (actionable) {
        Button(
            onClick = {
                when {
                    permissionMissing -> onRequestPackageVisibility()
                    managerMissing -> onPickSuManager()
                    state.rooted || state.rootAuthorizationPending -> onOpenManager()
                }
            },
            interactionSource = interactionSource,
            containerPainter = statusPainter,
            colors = ButtonDefaults.buttonColors(
                containerColor = statusBackground,
                contentColor = statusContent,
                secondaryContentColor = statusContent,
                iconColor = statusContent,
            ),
            transformation = transformation,
            modifier = statusModifier,
            icon = { statusIcon() },
            label = { statusLabel() },
        )
    }
    if (!actionable) {
        HomeChipSurface(
            containerPainter = statusPainter,
            contentColor = statusContent,
            transformation = transformation,
            modifier = statusModifier.then(
                if (state.runEnabled) {
                    // Observe holds without adding a tap action to the non-clickable card.
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            cardPressed = true
                            try {
                                tryAwaitRelease()
                            } finally {
                                cardPressed = false
                            }
                        })
                    }
                } else {
                    Modifier
                },
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
            ) {
                statusIcon()
                Column(Modifier.weight(1f)) {
                    statusLabel()
                }
            }
        }
    }
    AlertDialog(
        visible = showAccessibleConfirmation && state.runEnabled,
        onDismissRequest = { showAccessibleConfirmation = false },
        title = { Text(runLabel) },
        text = { Text(stringResource(R.string.run_confirmation)) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    showAccessibleConfirmation = false
                    onRunConfirmed()
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = { showAccessibleConfirmation = false })
        },
    )
}

@Composable
private fun statusGlyph(state: UiState): ImageVector = when {
    !state.hasPackageVisibility -> Icons.Filled.Error
    state.suManagerPkg == null -> Icons.Filled.Error
    state.rooted -> Icons.Filled.CheckCircle
    state.rootAuthorizationPending -> Icons.Filled.Info
    state.hookedNoRoot -> Icons.Filled.RestartAlt
    state.failed || !state.kernelSupported -> Icons.Filled.Error
    else -> Icons.Filled.Info
}

@Composable
private fun statusTitle(state: UiState): String = when {
    !state.hasPackageVisibility || state.suManagerPkg == null ->
        stringResource(R.string.status_permission_action)
    state.rooted -> stringResource(R.string.rooted)
    state.rootAuthorizationPending -> stringResource(R.string.status_waiting)
    state.hookedNoRoot -> stringResource(R.string.status_waiting)
    state.failed -> stringResource(R.string.progress_failure)
    state.running -> stringResource(R.string.running)
    !state.kernelKmiSupported -> stringResource(R.string.status_kernel_incompatible_title)
    state.kernelSupported -> stringResource(R.string.status_supported_title)
    else -> stringResource(R.string.status_unsupported_title)
}

@Composable
private fun statusSubtitle(state: UiState): String = when {
    !state.hasPackageVisibility && state.suManagerPkg == null -> stringResource(
        R.string.status_permission_and_manager_missing,
        stringResource(R.string.permission_read_app_list),
    )
    !state.hasPackageVisibility -> stringResource(
        R.string.status_permission_missing,
        stringResource(R.string.permission_read_app_list),
    )
    state.suManagerPkg == null -> stringResource(R.string.status_manager_missing)
    state.rootAuthorizationPending -> ""
    state.rooted -> stringResource(R.string.status_rooted_manager)
    state.hookedNoRoot -> ""
    !state.kernelKmiSupported -> stringResource(R.string.status_kernel_incompatible_sub)
    state.kernelSupported -> stringResource(R.string.status_supported_sub)
    else -> stringResource(R.string.status_unsupported_sub)
}
