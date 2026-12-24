package cc.star0.wear.dirtyfrag

import android.os.Build
import android.system.Os
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import kotlinx.coroutines.launch

@Composable
fun RootScreen(
    state: UiState,
    onRefreshStatus: () -> Unit,
    onRunConfirmed: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenManager: () -> Unit,
    onPickSuManager: () -> Unit,
    onOpenLog: () -> Unit,
    onRequestPackageVisibility: () -> Unit,
    onAutorunChange: (Boolean) -> Unit,
    onAutoRebootChange: (Boolean) -> Unit,
    onModulesChange: (Boolean) -> Unit,
    onPartitionsReadOnlyChange: (Boolean) -> Unit,
    onHideWarningsChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    pendingReturnHome: Boolean = false,
    onReturnHomeHandled: () -> Unit = {},
) {
    val pager = rememberPagerState(pageCount = { 2 })
    val latestOnReturnHomeHandled by rememberUpdatedState(onReturnHomeHandled)
    PagerBackHandler(pager = pager)
    if (pendingReturnHome) {
        LaunchedEffect(Unit) {
            if (pager.currentPage != 0) pager.scrollToPage(0)
            latestOnReturnHomeHandled()
        }
    }
    val homeListState = rememberTransformingLazyColumnState()
    val settingsListState = rememberTransformingLazyColumnState()
    val model = Build.MODEL
    val kernel = remember {
        try {
            val uname = Os.uname()
            "${uname.release} ${uname.version}"
        } catch (_: RuntimeException) {
            System.getProperty("os.version").orEmpty()
        }
    }
    val androidVersion = Build.VERSION.RELEASE

    HorizontalPagerScaffold(pagerState = pager) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            flingBehavior = PagerScaffoldDefaults.snapWithSpringFlingBehavior(pager),
            rotaryScrollableBehavior = null,
            key = { it },
        ) { page ->
            AnimatedPage(pageIndex = page, pagerState = pager) {
                when (page) {
                    0 -> WearPullToRefreshBox(
                        isRefreshing = state.refreshingStatus,
                        onRefresh = onRefreshStatus,
                        enabled = !state.running,
                    ) {
                        WearScreenList(
                            title = stringResource(R.string.home_page),
                            listState = homeListState,
                            bottomInset = 20.dp,
                        ) { transformationSpec ->
                            item(key = "status-card", contentType = "status-card") {
                                StatusCard(
                                    state = state,
                                    onRunConfirmed = onRunConfirmed,
                                    onOpenProgress = onOpenProgress,
                                    onOpenManager = onOpenManager,
                                    onPickSuManager = onPickSuManager,
                                    onRequestPackageVisibility = onRequestPackageVisibility,
                                    transformation = SurfaceTransformation(transformationSpec),
                                    modifier = buttonListItem(transformationSpec),
                                )
                            }
                            item(key = "device-info-header", contentType = "section-header") {
                                HomeSectionHeader(
                                    title = stringResource(R.string.device_info),
                                    spec = transformationSpec,
                                )
                            }
                            item(key = "device-model", contentType = "device-row") {
                                HomeDeviceRow(
                                    label = stringResource(R.string.device_model),
                                    value = model,
                                    transformation = SurfaceTransformation(transformationSpec),
                                    modifier = cardListItem(transformationSpec),
                                )
                            }
                            item(key = "device-kernel", contentType = "device-row-multiline") {
                                HomeDeviceRow(
                                    label = stringResource(R.string.device_kernel),
                                    value = kernel,
                                    transformation = SurfaceTransformation(transformationSpec),
                                    modifier = cardListItem(transformationSpec),
                                    icon = Icons.Rounded.DeveloperBoard,
                                    multilineValue = true,
                                )
                            }
                            item(key = "device-android", contentType = "device-row") {
                                HomeDeviceRow(
                                    label = stringResource(R.string.device_android),
                                    value = androidVersion,
                                    transformation = SurfaceTransformation(transformationSpec),
                                    modifier = cardListItem(transformationSpec),
                                    icon = Icons.Rounded.Android,
                                )
                            }
                        }
                    }
                    else -> RootSettingsPage(
                        state = state,
                        settingsListState = settingsListState,
                        onPickSuManager = onPickSuManager,
                        onOpenLog = onOpenLog,
                        onAutorunChange = onAutorunChange,
                        onAutoRebootChange = onAutoRebootChange,
                        onModulesChange = onModulesChange,
                        onPartitionsReadOnlyChange = onPartitionsReadOnlyChange,
                        onHideWarningsChange = onHideWarningsChange,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }
        }
    }
}

@Composable
private fun PagerBackHandler(pager: PagerState) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = pager.currentPage != 0) {
        scope.launch { pager.animateScrollToPage(0) }
    }
}

@Composable
private fun RootSettingsPage(
    state: UiState,
    settingsListState: TransformingLazyColumnState,
    onPickSuManager: () -> Unit,
    onOpenLog: () -> Unit,
    onAutorunChange: (Boolean) -> Unit,
    onAutoRebootChange: (Boolean) -> Unit,
    onModulesChange: (Boolean) -> Unit,
    onPartitionsReadOnlyChange: (Boolean) -> Unit,
    onHideWarningsChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
) {
    var showHideWarningsConfirmation by rememberSaveable { mutableStateOf(false) }
    var showDisablePartitionsReadOnlyConfirmation by rememberSaveable { mutableStateOf(false) }
    val dialogSpec = rememberTransformationSpec()

    WearScreenList(
        title = stringResource(R.string.settings_page),
        listState = settingsListState,
        bottomInset = 20.dp,
    ) { transformationSpec ->
        item(key = "su-manager", contentType = "action-button") {
            val suManagerIcon = state.suManagerIcon
            FilledTonalButton(
                onClick = onPickSuManager,
                icon = {
                    if (suManagerIcon != null) {
                        ManagerIcon(
                            drawable = suManagerIcon,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(R.string.su_manager),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    WearMarqueeText(
                        text = suManagerSubtitle(state),
                        maxLines = 1,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "run-settings-header", contentType = "section-header") {
            HomeSectionHeader(
                title = stringResource(R.string.run_settings),
                spec = transformationSpec,
            )
        }
        item(key = "ksu-modules", contentType = "switch-button") {
            val modulesEnabled = state.modulesEnabled
            SwitchButton(
                checked = modulesEnabled,
                onCheckedChange = onModulesChange,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.ksu_modules),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(
                            if (modulesEnabled) R.string.modules_enabled
                            else R.string.modules_disabled,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "partitions-read-only", contentType = "switch-button") {
            SwitchButton(
                checked = state.partitionsReadOnly,
                onCheckedChange = { checked ->
                    if (checked) onPartitionsReadOnlyChange(true)
                    else showDisablePartitionsReadOnlyConfirmation = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.partitions_read_only),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(
                            if (state.partitionsReadOnly) R.string.partitions_read_only_enabled
                            else R.string.partitions_read_only_disabled,
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "autorun", contentType = "switch-button") {
            SwitchButton(
                checked = state.autorun,
                onCheckedChange = onAutorunChange,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Power,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.autorun),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.autorun_description),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "auto-reboot", contentType = "switch-button") {
            SwitchButton(
                checked = state.autoReboot,
                onCheckedChange = onAutoRebootChange,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.auto_reboot),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.auto_reboot_description),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "last-run-log", contentType = "log-preview-card") {
            val hasLogs = state.availableLogFileNames.isNotEmpty()
            val cardModifier = cardListItem(transformationSpec)
            val cardTransformation = SurfaceTransformation(transformationSpec)
            val logContent: @Composable ColumnScope.() -> Unit = { LastRunLogContent(state) }
            if (hasLogs) {
                Card(
                    onClick = onOpenLog,
                    transformation = cardTransformation,
                    modifier = cardModifier,
                    content = logContent,
                )
            } else {
                Card(
                    transformation = cardTransformation,
                    modifier = cardModifier,
                    content = logContent,
                )
            }
        }
        item(key = "hide-warnings", contentType = "switch-button") {
            SwitchButton(
                checked = state.hideWarnings,
                onCheckedChange = { checked ->
                    if (checked) showHideWarningsConfirmation = true
                    else onHideWarningsChange(false)
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.hide_warnings),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
        item(key = "about", contentType = "action-button") {
            FilledTonalButton(
                onClick = onOpenAbout,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.about),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = buttonListItem(transformationSpec),
            )
        }
    }

    SettingsRiskConfirmationDialog(
        visible = showDisablePartitionsReadOnlyConfirmation,
        text = stringResource(R.string.partitions_read_only_disable_confirmation),
        transformationSpec = dialogSpec,
        onConfirm = {
            showDisablePartitionsReadOnlyConfirmation = false
            onPartitionsReadOnlyChange(false)
        },
        onDismiss = { showDisablePartitionsReadOnlyConfirmation = false },
    )

    SettingsRiskConfirmationDialog(
        visible = showHideWarningsConfirmation,
        text = stringResource(R.string.hide_warnings_confirmation),
        transformationSpec = dialogSpec,
        onConfirm = {
            showHideWarningsConfirmation = false
            onHideWarningsChange(true)
        },
        onDismiss = { showHideWarningsConfirmation = false },
    )
}

@Composable
private fun SettingsRiskConfirmationDialog(
    visible: Boolean,
    text: String,
    transformationSpec: TransformationSpec,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        transformationSpec = transformationSpec,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.LargeIconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(R.string.notice_risk_title)) },
        text = { Text(text) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(onClick = onConfirm)
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismiss)
        },
    )
}

@Composable
private fun suManagerSubtitle(state: UiState): String {
    if (!state.hasPackageVisibility) {
        return stringResource(R.string.su_manager_missing_permission)
    }
    val label = state.suManagerLabel
    return if (label != null) {
        stringResource(R.string.su_manager_selected, label, state.suManagerPkg ?: "")
    } else {
        stringResource(R.string.su_manager_required)
    }
}

@Composable
private fun LastRunLogContent(state: UiState) {
    val contentPadding = CardDefaults.ContentPadding
    val minContentHeight = (
        CardDefaults.Height -
            contentPadding.calculateTopPadding() -
            contentPadding.calculateBottomPadding()
        ).coerceAtLeast(0.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minContentHeight),
        verticalArrangement = Arrangement.spacedBy(WearLayout.compactSpacing, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.last_run_log),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val lastRunLines = state.lastRunLines
        if (lastRunLines.isEmpty()) {
            Text(
                text = stringResource(R.string.no_logs),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            val startIndex = (lastRunLines.size - 3).coerceAtLeast(0)
            for (i in startIndex until lastRunLines.size) {
                val line = lastRunLines[i]
                Text(
                    text = line.text,
                    color = if (line.header) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
