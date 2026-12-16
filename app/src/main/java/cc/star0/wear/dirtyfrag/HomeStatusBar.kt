package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogContent
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import kotlin.math.ceil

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
internal fun homeStatusDialogModel(state: UiState): HomeStatusDialogModel? {
    val status = homeStatusModel(state)
    return when (status.kind) {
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
}

// Matches BakaSU Wear's home warning colors on the round watch.
private val WarningContainer = Color(0xFFFFD54F)
private val OnWarningContainer = Color(0xFF231B00)

@Composable
private fun homeStatusButtonColors(tone: HomeStatusTone): ButtonColors {
    val colors = MaterialTheme.colorScheme
    return when (tone) {
        HomeStatusTone.Ready, HomeStatusTone.Success -> ButtonDefaults.buttonColors()
        HomeStatusTone.Neutral -> ButtonDefaults.filledTonalButtonColors()
        HomeStatusTone.Caution -> ButtonDefaults.buttonColors(
            containerColor = WarningContainer,
            contentColor = OnWarningContainer,
            secondaryContentColor = OnWarningContainer,
            iconColor = OnWarningContainer,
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
        shape = ButtonDefaults.shape,
        colors = homeStatusButtonColors(model.tone),
        icon = {
            Icon(
                imageVector = model.icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        },
        secondaryLabel = {
            HomeAutoMarqueeText(
                text = model.detail,
                maxLines = 2,
                style = MaterialTheme.typography.bodyExtraSmall,
            )
        },
    ) {
        HomeAutoMarqueeText(
            text = model.title,
            maxLines = 1,
        )
    }
}

internal val HomeDialogVerticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top)

@Composable
internal fun homeDialogContentPadding(edgeButton: Boolean = false): PaddingValues {
    val padding = if (edgeButton) {
        AlertDialogDefaults.contentWithIconPadding()
    } else {
        AlertDialogDefaults.confirmDismissWithIconContentPadding()
    }
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = padding.calculateStartPadding(direction),
        end = padding.calculateEndPadding(direction),
        top = AlertDialogDefaults.contentPadding().calculateTopPadding(),
        bottom = padding.calculateBottomPadding(),
    )
}

private class HomeStatusDialogSlots(
    val title: @Composable () -> Unit,
    val icon: @Composable () -> Unit,
    val text: @Composable () -> Unit,
    val confirmButton: @Composable RowScope.() -> Unit,
    val dismissButton: @Composable RowScope.() -> Unit,
    val edgeButton: @Composable BoxScope.() -> Unit,
)

@Composable
private fun homeStatusDialogSlots(
    dialog: HomeStatusDialogModel,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
): HomeStatusDialogSlots {
    val iconTint = if (dialog.tone == HomeStatusTone.Error) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    return HomeStatusDialogSlots(
        title = { Text(dialog.title) },
        icon = {
            Icon(
                imageVector = dialog.icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.LargeIconSize),
                tint = iconTint,
            )
        },
        text = {
            Text(listOfNotNull(dialog.body, dialog.note).joinToString("\n\n"))
        },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(onClick = onConfirm)
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismiss)
        },
        edgeButton = {
            EdgeButton(onClick = onDismiss, buttonSize = EdgeButtonSize.Medium) {
                AlertDialogDefaults.ConfirmIcon(this)
            }
        },
    )
}

@Composable
internal fun HomeStatusDialog(
    dialog: HomeStatusDialogModel,
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val slots = homeStatusDialogSlots(dialog, onConfirm, onDismiss)
    if (dialog.hasActions) {
        AlertDialog(
            visible = true,
            onDismissRequest = onDismiss,
            verticalArrangement = HomeDialogVerticalArrangement,
            contentPadding = homeDialogContentPadding(),
            title = slots.title,
            icon = slots.icon,
            text = slots.text,
            confirmButton = slots.confirmButton,
            dismissButton = slots.dismissButton,
        )
    } else {
        AlertDialog(
            visible = true,
            onDismissRequest = onDismiss,
            verticalArrangement = HomeDialogVerticalArrangement,
            contentPadding = homeDialogContentPadding(edgeButton = true),
            title = slots.title,
            icon = slots.icon,
            text = slots.text,
            edgeButton = slots.edgeButton,
        )
    }
}

@Composable
internal fun HomeStatusDialogContent(
    dialog: HomeStatusDialogModel,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = homeStatusDialogSlots(dialog, onConfirm, onDismiss)
    if (dialog.hasActions) {
        AlertDialogContent(
            confirmButton = slots.confirmButton,
            title = slots.title,
            dismissButton = slots.dismissButton,
            modifier = modifier,
            icon = slots.icon,
            text = slots.text,
            verticalArrangement = HomeDialogVerticalArrangement,
            contentPadding = homeDialogContentPadding(),
        )
    } else {
        AlertDialogContent(
            edgeButton = slots.edgeButton,
            title = slots.title,
            modifier = modifier,
            icon = slots.icon,
            text = slots.text,
            verticalArrangement = HomeDialogVerticalArrangement,
            contentPadding = homeDialogContentPadding(edgeButton = true),
        )
    }
}

@Composable
private fun HomeAutoMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    color: Color = Color.Unspecified,
    style: TextStyle = androidx.wear.compose.material3.LocalTextStyle.current,
    textDecoration: TextDecoration? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val measurer = rememberTextMeasurer()
    val resolvedStyle = androidx.wear.compose.material3.LocalTextStyle.current.merge(style)
    val textIntrinsics = remember(measurer, text, resolvedStyle, maxLines, reduceMotion) {
        object : LayoutModifier {
            private fun measure(width: Int = Constraints.Infinity) = measurer.measure(
                AnnotatedString(text),
                style = resolvedStyle,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = width),
            )

            private fun height(width: Int): Int {
                val wrapped = measure(width)
                return if (wrapped.hasVisualOverflow && !reduceMotion) {
                    measurer.measure(
                        AnnotatedString(text.replace('\n', ' ').replace('\r', ' ')),
                        style = resolvedStyle,
                        maxLines = 1,
                    ).size.height
                } else {
                    wrapped.size.height
                }
            }

            override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints) =
                measurable.measure(constraints).let {
                    layout(it.width, it.height) { it.placeRelative(0, 0) }
                }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurable: IntrinsicMeasurable,
                height: Int,
            ) = ceil(measure().multiParagraph.minIntrinsicWidth).toInt()

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(
                measurable: IntrinsicMeasurable,
                height: Int,
            ) = ceil(measure().multiParagraph.maxIntrinsicWidth).toInt()

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurable: IntrinsicMeasurable,
                width: Int,
            ) = height(width)

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurable: IntrinsicMeasurable,
                width: Int,
            ) = height(width)
        }
    }
    BoxWithConstraints(modifier.then(textIntrinsics).clipToBounds(), propagateMinConstraints = true) {
        val overflowing = constraints.hasBoundedWidth && measurer.measure(
            AnnotatedString(text),
            style = resolvedStyle,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = constraints.maxWidth),
        ).hasVisualOverflow
        val scrolling = overflowing && !reduceMotion
        Text(
            text = if (scrolling) text.replace('\n', ' ').replace('\r', ' ') else text,
            modifier = if (scrolling) {
                Modifier.marqueeEdgeFade().basicMarquee(iterations = Int.MAX_VALUE)
            } else {
                Modifier
            },
            maxLines = if (scrolling) 1 else maxLines,
            softWrap = !scrolling,
            overflow = TextOverflow.Ellipsis,
            color = color,
            style = resolvedStyle,
            textDecoration = textDecoration,
        )
    }
}

private fun Modifier.marqueeEdgeFade(edge: Dp = 4.dp): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val fraction = minOf(edge.toPx() / size.width.coerceAtLeast(1f), 0.5f)
    drawRect(
        Brush.horizontalGradient(
            0f to Color.Transparent,
            fraction to Color.Black,
            1f - fraction to Color.Black,
            1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
    )
}
