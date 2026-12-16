package cc.star0.wear.dirtyfrag

import android.os.Build
import android.system.Os
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.HorizontalPageIndicator
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text

@Composable
fun RootScreen(
    state: UiState,
    onRunConfirmed: () -> Unit,
    onOpenManager: () -> Unit,
    onPickSuManager: () -> Unit,
    onOpenLog: () -> Unit,
    onRequestPackageVisibility: () -> Unit,
    onExpertModeChange: (Boolean) -> Unit,
    onAutorunChange: (Boolean) -> Unit,
    onAutoRebootChange: (Boolean) -> Unit,
    onModulesChange: (Boolean) -> Unit,
    onHideWarningsChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
) {
    val pager = rememberPagerState(pageCount = { 2 })
    val homeListState = rememberTransformingLazyColumnState()
    val settingsListState = rememberTransformingLazyColumnState()
    val model = remember { Build.MODEL }
    val kernel = remember {
        try {
            val uname = Os.uname()
            "${uname.release} ${uname.version}"
        } catch (_: RuntimeException) {
            System.getProperty("os.version").orEmpty()
        }
    }
    val androidVersion = remember { Build.VERSION.RELEASE }
    HorizontalPagerScaffold(
        pagerState = pager,
        pageIndicator = { HorizontalPageIndicator(pager) },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { it }) { page ->
            if (page == 0) {
                WearScreenList(
                    title = stringResource(R.string.home_page),
                    listState = homeListState,
                    bottomInset = 20.dp,
                ) { transformationSpec ->
                    if (!state.hideWarnings) {
                        item {
                            HomeNoticeBar(
                                title = stringResource(R.string.notice_risk_title),
                                detail = stringResource(R.string.notice_risk_body),
                                additionalDetail = "",
                                transformation = SurfaceTransformation(transformationSpec),
                                modifier = listItem(transformationSpec, minListPadding = true),
                            )
                        }
                    }
                    if (
                        !state.hideWarnings && state.hasPackageVisibility && state.suManagerPkg != null && !state.rooted &&
                        (state.rootAuthorizationPending || state.hookedNoRoot)
                    ) {
                        item {
                            HomeNoticeBar(
                                title = stringResource(
                                    if (state.rootAuthorizationPending) R.string.notice_manager else R.string.notice_reboot,
                                ),
                                detail = stringResource(
                                    if (state.rootAuthorizationPending) R.string.status_root_check_manager_sub else R.string.status_reboot_reason,
                                ),
                                additionalDetail = stringResource(R.string.root_manager_authorization_hint),
                                dialogTitle = stringResource(
                                    if (state.rootAuthorizationPending) R.string.notice_manager_detail_title else R.string.notice_reboot,
                                ),
                                transformation = SurfaceTransformation(transformationSpec),
                                modifier = listItem(transformationSpec, minListPadding = true),
                            )
                        }
                    }
                    item {
                        StatusCard(
                            state = state,
                            onRunConfirmed = onRunConfirmed,
                            onOpenManager = onOpenManager,
                            onPickSuManager = onPickSuManager,
                            onRequestPackageVisibility = onRequestPackageVisibility,
                            transformation = SurfaceTransformation(transformationSpec),
                            modifier = listItem(transformationSpec, minListPadding = true),
                        )
                    }
                    item {
                        HomeSectionHeader(
                            title = stringResource(R.string.device_info),
                            modifier = listItem(transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                    item {
                        HomeDeviceRow(stringResource(R.string.device_model), model,
                            SurfaceTransformation(transformationSpec), listItem(transformationSpec, true))
                    }
                    item {
                        HomeDeviceRow(stringResource(R.string.device_kernel), kernel,
                            SurfaceTransformation(transformationSpec), listItem(transformationSpec, true), Icons.Rounded.DeveloperBoard, multilineValue = true)
                    }
                    item {
                        HomeDeviceRow(stringResource(R.string.device_android), androidVersion,
                            SurfaceTransformation(transformationSpec), listItem(transformationSpec, true), Icons.Rounded.Android)
                    }
                }
            }
            if (page == 1) {
                RootSettingsPage(state, settingsListState, onPickSuManager, onOpenLog,
                    onExpertModeChange, onAutorunChange, onAutoRebootChange, onModulesChange,
                    onHideWarningsChange, onOpenAbout)
            }
        }
    }
}

@Composable
private fun RootSettingsPage(
    state: UiState,
    settingsListState: TransformingLazyColumnState,
    onPickSuManager: () -> Unit,
    onOpenLog: () -> Unit,
    onExpertModeChange: (Boolean) -> Unit,
    onAutorunChange: (Boolean) -> Unit,
    onAutoRebootChange: (Boolean) -> Unit,
    onModulesChange: (Boolean) -> Unit,
    onHideWarningsChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
) {
    WearScreenList(
        title = stringResource(R.string.settings_page),
        listState = settingsListState,
        bottomInset = 20.dp,
    ) { transformationSpec ->
        item {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = onPickSuManager,
                icon = {
                    if (state.suManagerIcon != null) {
                        ManagerIcon(
                            state.suManagerIcon,
                            Modifier.size(ButtonDefaults.IconSize),
                        )
                    } else {
                        Icon(
                            Icons.Filled.Terminal,
                            contentDescription = null,
                            Modifier.size(ButtonDefaults.IconSize),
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
                    Text(
                        text = suManagerSubtitle(state),
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = listItem(transformationSpec, minListPadding = true),
            )
        }
        item {
            HomeSectionHeader(
                title = stringResource(R.string.run_settings),
                modifier = listItem(transformationSpec),
                transformation = SurfaceTransformation(transformationSpec),
            )
        }
        item {
            SwitchButton(
                checked = state.modulesEnabled,
                onCheckedChange = onModulesChange,
                icon = {
                    Icon(
                        Icons.Filled.Memory,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(R.string.ksu_modules)) },
                secondaryLabel = {
                    Text(
                        stringResource(
                            if (state.modulesEnabled) R.string.modules_enabled
                            else R.string.modules_disabled
                        )
                    )
                },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = listItem(transformationSpec, minListPadding = true),
            )
        }
        item {
            SwitchButton(
                checked = state.expertMode,
                onCheckedChange = onExpertModeChange,
                icon = {
                    Icon(
                        Icons.Filled.DeveloperMode,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(R.string.expert_mode)) },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = listItem(transformationSpec, minListPadding = true),
            )
        }
        if (state.expertMode) {
            item {
                HomeSectionHeader(
                    title = stringResource(R.string.boot_settings),
                    modifier = listItem(transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                )
            }
            item {
                SwitchButton(
                    checked = state.autorun,
                    onCheckedChange = onAutorunChange,
                    icon = {
                        Icon(
                            Icons.Filled.Power,
                            contentDescription = null,
                            Modifier.size(ButtonDefaults.IconSize),
                        )
                    },
                    label = { Text(stringResource(R.string.autorun)) },
                    secondaryLabel = { Text(stringResource(R.string.autorun_description)) },
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = listItem(transformationSpec, minListPadding = true),
                )
            }
            if (state.autorun) {
                item {
                    SwitchButton(
                        checked = state.autoReboot,
                        onCheckedChange = onAutoRebootChange,
                        icon = {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                Modifier.size(ButtonDefaults.IconSize),
                            )
                        },
                        label = { Text(stringResource(R.string.auto_reboot)) },
                        secondaryLabel = { Text(stringResource(R.string.auto_reboot_description)) },
                        transformation = SurfaceTransformation(transformationSpec),
                        modifier = listItem(transformationSpec, minListPadding = true),
                    )
                }
            }
        }
        item {
            val hasLogs = state.availableLogFileNames.isNotEmpty()
            val logContent: @Composable ColumnScope.() -> Unit = { LastRunLogContent(state) }
            if (hasLogs) {
                Card(
                    onClick = onOpenLog,
                    transformation = SurfaceTransformation(transformationSpec),
                    contentPadding = WearLayout.cardPadding,
                    modifier = listItem(transformationSpec, minListPadding = true),
                    content = logContent,
                )
                return@item
            }
            Card(
                transformation = SurfaceTransformation(transformationSpec),
                contentPadding = WearLayout.cardPadding,
                modifier = listItem(transformationSpec, minListPadding = true),
                content = logContent,
            )
        }
        item {
            SwitchButton(
                checked = state.hideWarnings,
                onCheckedChange = onHideWarningsChange,
                icon = {
                    Icon(
                        Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(R.string.hide_warnings)) },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = listItem(transformationSpec, minListPadding = true),
            )
        }
        item {
            Button(
                colors = ButtonDefaults.filledVariantButtonColors(),
                onClick = onOpenAbout,
                icon = {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(R.string.about), maxLines = 1) },
                transformation = SurfaceTransformation(transformationSpec),
                modifier = listItem(transformationSpec, minListPadding = true),
            )
        }
    }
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
    Column(verticalArrangement = Arrangement.spacedBy(WearLayout.compactSpacing)) {
        Text(
            text = stringResource(R.string.last_run_log),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (state.lastRunLines.isEmpty()) {
            Text(
                text = stringResource(R.string.no_logs),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            state.lastRunLines.takeLast(3).forEach { line ->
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
