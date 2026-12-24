package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import androidx.wear.compose.ui.tooling.preview.WearPreviewLargeRound
import androidx.wear.compose.ui.tooling.preview.WearPreviewSmallRound

private fun previewState(): UiState = UiState().apply {
    hasPackageVisibility = true
    suManagerPkg = "me.weishu.kernelsu"
    suManagerLabel = "KernelSU"
    kernelSupport = KernelSupport.SUPPORTED
    availableLogFileNames = listOf("run-latest.log")
    lastRunLines = listOf(
        LogLine("SYSTEM", header = true),
        LogLine("kernel version: 6.1.75", header = false),
    )
    logLines = lastRunLines
    selectedLogFileName = "run-latest.log"
    selectedLogLines = lastRunLines
    running = true
    runStep = 8
    exploitPhase = "exploit"
}

@WearPreviewSmallRound
@WearPreviewLargeRound
@WearPreviewFontScales
@Composable
private fun RootScreenPreview() {
    val state = remember { previewState().apply { running = false } }
    WearDirtyFragTheme {
        AppScaffold(modifier = Modifier.fillMaxSize()) {
            RootScreen(
                state = state,
                onRefreshStatus = {},
                onRunConfirmed = {},
                onOpenProgress = {},
                onOpenManager = {},
                onPickSuManager = {},
                onOpenLog = {},
                onRequestPackageVisibility = {},
                onAutorunChange = {},
                onAutoRebootChange = {},
                onModulesChange = {},
                onPartitionsReadOnlyChange = {},
                onHideWarningsChange = {},
                onOpenAbout = {},
            )
        }
    }
}

@WearPreviewSmallRound
@WearPreviewLargeRound
@WearPreviewFontScales
@Composable
private fun RunProgressScreenPreview() {
    val state = remember { previewState() }
    WearDirtyFragTheme {
        AppScaffold(modifier = Modifier.fillMaxSize()) {
            RunProgressScreen(
                state = state,
                onOpenLog = {},
            )
        }
    }
}

@WearPreviewSmallRound
@WearPreviewLargeRound
@Composable
private fun LogScreenPreview() {
    val state = remember { previewState() }
    WearDirtyFragTheme {
        AppScaffold(modifier = Modifier.fillMaxSize()) {
            LogScreen(
                lines = state.selectedLogLines,
                selectedLogFileName = state.selectedLogFileName,
                onOpenMenu = {},
                onBack = {},
            )
        }
    }
}

@WearPreviewSmallRound
@WearPreviewLargeRound
@Composable
private fun AboutScreenPreview() {
    WearDirtyFragTheme {
        AppScaffold(modifier = Modifier.fillMaxSize()) {
            AboutScreen(
                onOpenUrl = { true },
                onShowQrCode = {},
                onShowTipCode = {},
                onBack = {},
            )
        }
    }
}
