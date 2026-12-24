package cc.star0.wear.dirtyfrag

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.confirmationDialogCurvedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal class MainUiViewModel : ViewModel() {
    val state = UiState()
    var initialized = false
    var startingRun = false
    var suManagerLoadGen = 0
    var logLoadGen = 0
    var suManagers by mutableStateOf(listOf<SuManagerEntry>())
    var showSuManagerDialog by mutableStateOf(false)
    var showRunSuccessDialog by mutableStateOf(false)
    var pendingOpenRunProgress by mutableStateOf(false)
    var pendingReturnHome by mutableStateOf(false)
    var returnHomeJob: Job? = null
}

class MainActivity : ComponentActivity() {

    private lateinit var ui: MainUiViewModel
    private var deCtx: Context? = null
    private var skipNextResumeVisibilityCheck = false

    private val packageVisibilityLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshPackageVisibility(
            requestIfDenied = false,
            forceReloadManagers = true,
            showDeniedToast = true,
        )
    }

    private val state: UiState
        get() = ui.state

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        ui = ViewModelProvider(this)[MainUiViewModel::class.java]
        deCtx = createDeviceProtectedStorageContext()

        if (!ui.initialized) {
            ui.initialized = true
            skipNextResumeVisibilityCheck = true
            state.kernelSupport = kernelSupportNow(this)
            loadPrefs()
            refreshPackageVisibility(
                requestIfDenied = true,
                forceReloadManagers = true,
                showDeniedToast = false,
            )
        }

        setContent {
            WearDirtyFragTheme {
                AppScaffold(modifier = Modifier.fillMaxSize()) {
                    AppNavHost()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (skipNextResumeVisibilityCheck) {
            skipNextResumeVisibilityCheck = false
            return
        }
        if (deCtx != null) {
            refreshPackageVisibility(
                requestIfDenied = false,
                forceReloadManagers = false,
                showDeniedToast = false,
            )
        }
    }

    @Composable
    private fun AppNavHost() {
        val backStack = rememberNavBackStack(AppRoute.Root)
        if (ui.pendingOpenRunProgress) {
            SideEffect(Unit) {
                ui.pendingOpenRunProgress = false
                backStack.navigateToRunProgress()
            }
        }
        if (ui.pendingReturnHome) {
            SideEffect(Unit) {
                backStack.popToRoot()
            }
        }

        val entries = entryProvider<NavKey> {
            entry<AppRoute.Root> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    RootScreen(
                        state = state,
                        onRefreshStatus = { refreshStatus() },
                        onRunConfirmed = { startRun() },
                        onOpenProgress = { backStack.navigateFrom(AppRoute.Root, AppRoute.RunProgress) },
                        onOpenManager = { openSuManager() },
                        onPickSuManager = {
                            if (state.hasPackageVisibility) ui.showSuManagerDialog = true
                            else requestPackageVisibility()
                        },
                        onOpenLog = {
                            openLatestLog { backStack.navigateFrom(AppRoute.Root, AppRoute.Log) }
                        },
                        onRequestPackageVisibility = { requestPackageVisibility() },
                        onAutorunChange = { checked ->
                            state.autorun = checked
                            persistBootSettings(autorun = checked)
                            setBootReceiverEnabled(checked)
                        },
                        onAutoRebootChange = { checked ->
                            state.autoReboot = checked
                            persistBootSettings(autoSoftReboot = checked)
                        },
                        onModulesChange = { checked -> applyModuleState(checked) },
                        onPartitionsReadOnlyChange = { checked ->
                            state.partitionsReadOnly = checked
                            deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putBoolean(PREF_PARTITIONS_READ_ONLY, checked).apply()
                        },
                        onHideWarningsChange = { checked ->
                            state.hideWarnings = checked
                            prefs().edit().putBoolean(PREF_HIDE_WARNINGS, checked).apply()
                        },
                        onOpenAbout = { backStack.navigateFrom(AppRoute.Root, AppRoute.About) },
                        pendingReturnHome = ui.pendingReturnHome,
                        onReturnHomeHandled = { ui.pendingReturnHome = false },
                    )
                }
            }
            entry<AppRoute.RunProgress> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    RunProgressScreen(
                        state = state,
                        onOpenLog = { backStack.navigateFrom(AppRoute.RunProgress, AppRoute.RunLog) },
                    )
                }
            }
            entry<AppRoute.RunLog> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    RunLogScreen(
                        state = state,
                        onBack = { backStack.popFrom(AppRoute.RunLog) },
                    )
                }
            }
            entry<AppRoute.Log> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    LogScreen(
                        lines = state.selectedLogLines,
                        selectedLogFileName = state.selectedLogFileName,
                        onOpenMenu = { backStack.navigateFrom(AppRoute.Log, AppRoute.LogMenu) },
                        onBack = { backStack.popFrom(AppRoute.Log) },
                    )
                }
            }
            entry<AppRoute.LogMenu> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    LogMenuScreen(
                        rawText = state.selectedLogRawText,
                        logFileNames = state.availableLogFileNames,
                        selectedLogFileName = state.selectedLogFileName,
                        onSelectLog = { fileName ->
                            selectLog(fileName)
                            backStack.popFrom(AppRoute.LogMenu)
                        },
                        onCopied = {
                            Toast.makeText(this@MainActivity, R.string.log_copied, Toast.LENGTH_SHORT).show()
                        },
                        onSave = { saveLogToDownloads() },
                        onExport = { shareLogText() },
                        onBack = { backStack.popFrom(AppRoute.LogMenu) },
                    )
                }
            }
            entry<AppRoute.About> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    AboutScreen(
                        onOpenUrl = { url -> openUrl(url) },
                        onShowQrCode = { url -> backStack.navigateFrom(AppRoute.About, AppRoute.AboutQr(url)) },
                        onShowTipCode = { backStack.navigateFrom(AppRoute.About, AppRoute.AboutTip) },
                        onBack = { backStack.popFrom(AppRoute.About) },
                    )
                }
            }
            entry<AppRoute.AboutTip> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    TipCodeScreen(onBack = { backStack.popFrom(AppRoute.AboutTip) })
                }
            }
            entry<AppRoute.AboutQr> { route ->
                WearNavEntry(backStack = backStack, route = route) {
                    QrCodeScreen(
                        url = route.url,
                        onBack = { backStack.popFrom(route) },
                    )
                }
            }
        }

        NavDisplay(
            backStack = backStack,
            onBack = { backStack.popFrom() },
            transitionSpec = { navForwardTransition },
            popTransitionSpec = { navPopTransition },
            predictivePopTransitionSpec = { navPopTransition },
            entryProvider = entries,
        )

        SuManagerDialogHost()
        RunSuccessDialogHost()
    }

    @Composable
    private fun SuManagerDialogHost() {
        SuManagerDialog(
            visible = ui.showSuManagerDialog,
            managers = ui.suManagers,
            selectedPkg = state.suManagerPkg,
            onConfirm = { entry ->
                entry?.let { selectSuManager(it) }
                ui.showSuManagerDialog = false
            },
            onDismiss = { ui.showSuManagerDialog = false },
        )
    }

    @Composable
    private fun RunSuccessDialogHost() {
        val runSuccessText = stringResource(R.string.run_success_confirmation)
        val curvedTextStyle = ConfirmationDialogDefaults.curvedTextStyle
        SuccessConfirmationDialog(
            visible = ui.showRunSuccessDialog,
            onDismissRequest = { dismissRunSuccess() },
            curvedText = { confirmationDialogCurvedText(runSuccessText, curvedTextStyle) },
        )
    }

    @Composable
    private fun WearNavEntry(
        backStack: NavBackStack<NavKey>,
        route: NavKey,
        content: @Composable () -> Unit,
    ) {
        val active = backStack.lastOrNull() == route
        val screenActive = active && LocalScreenIsActive.current
        CompositionLocalProvider(LocalScreenIsActive provides screenActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .hierarchicalFocusGroup(active = active),
            ) {
                content()
            }
        }
    }

    private fun dismissRunSuccess() {
        if (!ui.showRunSuccessDialog) return
        ui.showRunSuccessDialog = false
        ui.returnHomeJob?.cancel()
        ui.returnHomeJob = ui.viewModelScope.launch {
            delay(RUN_SUCCESS_DISMISS_DELAY_MS)
            ui.pendingReturnHome = true
        }
    }

    private fun openUrl(url: String): Boolean {
        return try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun openSuManager() {
        val pkg = state.suManagerPkg ?: return
        try {
            packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "open SU manager failed: $pkg", e)
        } catch (e: SecurityException) {
            Log.e(TAG, "open SU manager denied: $pkg", e)
        }
    }

    private fun startRun() {
        if (!state.runEnabled || ui.startingRun) return
        ui.startingRun = true
        val appCtx = applicationContext
        val currentBoot = bootCount()
        lifecycleScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                if (!RunLog.beginRun(appCtx)) return@withContext null
                RunLog.append(appCtx, LOG_HEADER)
                val recent = RunLog.recentFileNames(appCtx)
                val raw = RunLog.read(appCtx, RunLog.CURRENT_FILE_NAME)
                val parsed = parseRunLogText(appCtx, raw)
                Triple(recent, raw, parsed)
            }
            ui.startingRun = false
            if (prepared == null) {
                Toast.makeText(this@MainActivity, R.string.log_prepare_failed, Toast.LENGTH_LONG).show()
                return@launch
            }
            val (recent, raw, parsed) = prepared
            ui.logLoadGen++
            state.running = true
            state.failed = false
            state.rootAuthorizationPending = false
            ui.showRunSuccessDialog = false
            ui.returnHomeJob?.cancel()
            ui.returnHomeJob = null
            ui.pendingReturnHome = false
            state.runStep = 0
            state.logLines = listOf(LogLine(LOG_HEADER, true))
            state.availableLogFileNames = recent
            state.selectedLogFileName = RunLog.CURRENT_FILE_NAME
            state.lastRunLines = parsed
            state.selectedLogLines = parsed
            state.selectedLogRawText = raw
            prefs().edit().putInt(PREF_LOG_BOOT_COUNT, currentBoot).apply()
            prefs().edit().putBoolean(PREF_LAST_RUN_SUCCESS, false).apply()
            ui.pendingOpenRunProgress = true
            val intent = Intent(this@MainActivity, JailbreakService::class.java)
                .putExtra(JailbreakService.EXTRA_AUTO_REBOOT, state.autoReboot)
                .putExtra(
                    JailbreakService.EXTRA_REPLY,
                    Messenger(object : Handler(Looper.getMainLooper()) {
                        override fun handleMessage(m: Message) {
                            when (m.what) {
                                JailbreakService.MSG_LOG -> onReportText(m.data.getString("log") ?: "")
                                JailbreakService.MSG_DONE -> finishRun(m.arg1)
                            }
                        }
                    }),
                )
            startService(intent)
        }
    }

    private fun finishRun(rc: Int) {
        state.running = false
        val rooted = rc == 0 || RootState.state() == RootState.State.ROOTED
        val hooked = !rooted && RootState.hooked()
        state.rooted = rooted
        state.rootAuthorizationPending = hooked
        state.hookedNoRoot = hooked
        state.failed = !rooted && !hooked
        if (rooted) {
            ui.showRunSuccessDialog = true
        }
        val appCtx = applicationContext
        val gen = ++ui.logLoadGen
        ui.viewModelScope.launch {
            val (recent, raw, parsed) = withContext(Dispatchers.IO) {
                val names = RunLog.recentFileNames(appCtx)
                val currentRaw = RunLog.read(appCtx, RunLog.CURRENT_FILE_NAME)
                val currentParsed = parseRunLogText(appCtx, currentRaw)
                Triple(names, currentRaw, currentParsed)
            }
            if (gen != ui.logLoadGen) return@launch
            state.availableLogFileNames = recent
            if (state.selectedLogFileName !in recent) {
                state.selectedLogFileName = recent.firstOrNull()
            }
            state.lastRunLines = parsed
            if (state.selectedLogFileName == RunLog.CURRENT_FILE_NAME) {
                state.selectedLogLines = parsed
                state.selectedLogRawText = raw
            }
        }
    }

    private fun onReportText(msg: String) {
        val rawLines = msg.split("\n")
        val appended = ArrayList<LogLine>(rawLines.size)
        for (rawLine in rawLines) {
            val t = rawLine.trim()
            if (t.isEmpty()) continue
            driveProgress(t)
            if (LOG_STEP_DOTS_REGEX.matches(t) ||
                t.contains("hook=") ||
                t == "ksud start: SUCCESS" ||
                t.contains("ERROR - ")
            ) {
                continue
            }
            val stripped = LOG_OFFSET_REGEX.replace(t, "")
            val clean = stripHeader(stripped)
            appended.add(LogLine(localizeLogLine(clean), isHeader(clean)))
        }
        if (appended.isNotEmpty()) {
            state.logLines = state.logLines + appended
        }
    }

    private fun driveProgress(t: String) {
        if (t.isEmpty()) return
        when (t) {
            "=== setup ===" -> state.exploitPhase = "setup"
            "=== exploit (patching files) ===" -> state.exploitPhase = "exploit"
            "=== init  ===" -> state.exploitPhase = "init"
            "=== cleanup ===" -> state.exploitPhase = "cleanup"
        }
        val step = when {
            t.startsWith("=== setup") -> 1
            t.startsWith("found ko_target:") -> 2
            t.startsWith("patch: crash_dump64") || t.startsWith("patch: crash_dump32") -> 3
            t.contains("<- dfroot.ko") -> 4
            t.startsWith("Finding symbol offsets") -> 5
            t.contains("<- shellcode") -> 6
            t.startsWith("selfmap shell") -> 7
            t.contains("<- trampoline") -> 8
            t.startsWith("selfmap hook") -> 9
            t.startsWith("Triggering hook") -> 10
            t.startsWith("libc++: loading custom module") -> 11
            t.startsWith("blob: gate") -> 12
            t.startsWith("blob: grandchild execve insmod") -> 13
            t.startsWith("kernel module: launching bootstrap") -> 14
            t.startsWith("bootstrap: loading app preferences file") -> 15
            t.startsWith("bootstrap: cloning zygote env") ||
                t.startsWith("bootstrap: WARNING - clone zygote env failed") -> 16
            t.startsWith("bootstrap: setting partitions ro") ||
                t.startsWith("bootstrap: WARNING - set partitions ro failed") -> 17
            t.startsWith("bootstrap: disabling ksu modules") -> 18
            t.startsWith("bootstrap: starting SU daemon") -> 19
            t == "ksud start: SUCCESS" -> UiState.RUN_STEPS
            else -> 0
        }
        if (step > state.runStep) state.runStep = step
    }

    private fun stripHeader(t: String): String {
        val m = LOG_HEADER_REGEX.find(t) ?: return t
        return m.groupValues[1].uppercase().let {
            if (it == "EXPLOIT (PATCHING FILES)") "PATCHING" else it
        }
    }

    private fun isHeader(line: String): Boolean =
        line == "SETUP" || line == "PATCHING" || line == "EXPLOIT (PATCHING FILES)" ||
            line == "INIT" || line == "CLEANUP" || line.startsWith("EXPLOIT FAILED") ||
            line == "SYSTEM"

    private fun localizeLogLine(line: String): String =
        LocalizedLogLines.localize(this, line)

    private fun bootCount(): Int =
        try {
            Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT)
        } catch (_: Exception) {
            -1
        }

    private fun refreshStatus() {
        if (state.refreshingStatus || state.running) return
        state.refreshingStatus = true
        val appCtx = applicationContext
        val currentBoot = bootCount()
        state.kernelSupport = kernelSupportNow(this)
        val visibilityJob = refreshPackageVisibility(
            requestIfDenied = false,
            forceReloadManagers = true,
            showDeniedToast = false,
        )
        ui.viewModelScope.launch {
            try {
                val startedAt = System.currentTimeMillis()
                val (rootState, bootAutorunOk) = withContext(Dispatchers.IO) {
                    val rs = RootState.state()
                    val autorunOk = rs == RootState.State.NOT_HOOKED &&
                        bootAutorunSucceededThisBoot(appCtx, currentBoot)
                    rs to autorunOk
                }
                visibilityJob?.join()
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < MIN_REFRESH_DURATION_MS) {
                    delay(MIN_REFRESH_DURATION_MS - elapsed)
                }
                if (!state.running) {
                    applyRestoredStatus(rootState, bootAutorunOk)
                }
            } finally {
                state.refreshingStatus = false
            }
        }
    }

    private fun restoreLastLogAndStatusAsync() {
        val appCtx = applicationContext
        val currentBoot = bootCount()
        val savedBoot = prefs().getInt(PREF_LOG_BOOT_COUNT, -1)
        val gen = ++ui.logLoadGen
        ui.viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                var recent = RunLog.recentFileNames(appCtx)
                var latestFileName = recent.firstOrNull()
                if (latestFileName != null && savedBoot != currentBoot) {
                    try {
                        RunLog.append(
                            appCtx,
                            latestFileName,
                            "=== log preserved from a previous boot (device restarted mid-run) ===",
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "append preserved marker failed", e)
                    }
                    appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putInt(PREF_LOG_BOOT_COUNT, currentBoot)
                        .putBoolean(PREF_LAST_RUN_SUCCESS, false)
                        .apply()
                    recent = RunLog.recentFileNames(appCtx)
                    latestFileName = recent.firstOrNull() ?: latestFileName
                }
                val raw = if (latestFileName != null) RunLog.read(appCtx, latestFileName) else ""
                val parsed = if (latestFileName != null) {
                    try {
                        parseRunLogText(appCtx, raw)
                    } catch (e: Exception) {
                        Log.e(TAG, "restore latest run log failed", e)
                        emptyList()
                    }
                } else {
                    emptyList()
                }
                val rootState = RootState.state()
                val bootAutorunOk = rootState == RootState.State.NOT_HOOKED &&
                    bootAutorunSucceededThisBoot(appCtx, currentBoot)
                InitialDiskState(
                    recent = recent,
                    latestFileName = latestFileName,
                    raw = raw,
                    parsed = parsed,
                    rootState = rootState,
                    bootAutorunOk = bootAutorunOk,
                )
            }
            if (state.running) return@launch
            if (gen == ui.logLoadGen) {
                state.availableLogFileNames = loaded.recent
                state.selectedLogFileName = loaded.latestFileName
                state.lastRunLines = loaded.parsed
                state.logLines = loaded.parsed
                state.selectedLogLines = loaded.parsed
                state.selectedLogRawText = loaded.raw
            }
            applyRestoredStatus(loaded.rootState, loaded.bootAutorunOk)
        }
    }

    private fun parseRunLogText(ctx: Context, raw: String): List<LogLine> {
        val normalized = LOG_RESULT_HEADER_REGEX.replace(raw.trim()) { m -> m.value.lowercase() }
        return normalized.split("\n").mapNotNull { line ->
            val t = line.trim()
            when {
                t.isEmpty() || t == "LAST RUN" || t == "EXPLOIT SUCCESS" -> null
                else -> LogLine(LocalizedLogLines.localize(ctx, t), isHeader(t))
            }
        }
    }

    private fun openLatestLog(openPage: () -> Unit) {
        val appCtx = applicationContext
        val gen = ++ui.logLoadGen
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val recent = RunLog.recentFileNames(appCtx)
                val latest = recent.firstOrNull() ?: return@withContext null
                val raw = RunLog.read(appCtx, latest)
                val parsed = parseRunLogText(appCtx, raw)
                LoadedLog(recent = recent, fileName = latest, raw = raw, parsed = parsed)
            } ?: return@launch
            if (gen != ui.logLoadGen) return@launch
            state.availableLogFileNames = loaded.recent
            state.selectedLogFileName = loaded.fileName
            state.selectedLogLines = loaded.parsed
            state.selectedLogRawText = loaded.raw
            openPage()
        }
    }

    private fun selectLog(fileName: String) {
        if (fileName !in state.availableLogFileNames) return
        val appCtx = applicationContext
        val gen = ++ui.logLoadGen
        state.selectedLogFileName = fileName
        ui.viewModelScope.launch {
            val (raw, parsed) = withContext(Dispatchers.IO) {
                val text = RunLog.read(appCtx, fileName)
                text to parseRunLogText(appCtx, text)
            }
            if (gen != ui.logLoadGen) return@launch
            state.selectedLogLines = parsed
            state.selectedLogRawText = raw
        }
    }

    private fun saveLogToDownloads() {
        val log = state.selectedLogRawText
        if (log.isBlank()) return
        val displayName = state.selectedLogFileName ?: RunLog.CURRENT_FILE_NAME
        val resolver = applicationContext.contentResolver
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext false
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(log.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (e: Exception) {
                    Log.e(TAG, "save log failed", e)
                    false
                }
            }
            if (!saved) return@launch
            Toast.makeText(this@MainActivity, R.string.log_saved, Toast.LENGTH_SHORT).show()
            try {
                startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
            } catch (_: ActivityNotFoundException) {
                // Wear devices often do not ship a Downloads viewer activity.
            } catch (_: SecurityException) {
                // Ignore if launching Downloads is restricted.
            }
        }
    }

    private fun shareLogText() {
        val log = state.selectedLogRawText
        if (log.isBlank()) return
        try {
            Toast.makeText(this, R.string.log_sharing, Toast.LENGTH_SHORT).show()
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    state.selectedLogFileName ?: RunLog.CURRENT_FILE_NAME,
                )
                putExtra(Intent.EXTRA_TEXT, log)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_log)))
        } catch (e: Exception) {
            Log.e(TAG, "share log failed", e)
        }
    }

    private fun prefs() = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun loadPrefs() {
        val sp = prefs()
        state.hideWarnings = sp.getBoolean(PREF_HIDE_WARNINGS, false)
        state.autoReboot = sp.getBoolean(PREF_AUTO_SOFT_REBOOT, false)
        state.autorun = if (sp.contains(PREF_AUTORUN)) {
            sp.getBoolean(PREF_AUTORUN, false)
        } else {
            sp.getBoolean(PREF_AUTORUN_LEGACY, false)
        }
        state.modulesEnabled = !deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("disable_modules", false)
        state.partitionsReadOnly = deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(PREF_PARTITIONS_READ_ONLY, true)
        state.running = false
        persistBootSettings(autorun = state.autorun, autoSoftReboot = state.autoReboot)
        setBootReceiverEnabled(state.autorun)
        restoreLastLogAndStatusAsync()
    }

    private fun persistBootSettings(
        autorun: Boolean? = null,
        autoSoftReboot: Boolean? = null,
    ) {
        val ce = prefs().edit()
        val de = deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        autorun?.let {
            ce.putBoolean(PREF_AUTORUN, it)
            de.putBoolean(PREF_AUTORUN, it)
        }
        autoSoftReboot?.let {
            ce.putBoolean(PREF_AUTO_SOFT_REBOOT, it)
            de.putBoolean(PREF_AUTO_SOFT_REBOOT, it)
        }
        ce.apply()
        de.apply()
    }

    private fun setBootReceiverEnabled(enabled: Boolean) {
        packageManager.setComponentEnabledSetting(
            ComponentName(this, BootReceiver::class.java),
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            },
            PackageManager.DONT_KILL_APP,
        )
    }

    private fun applyRestoredStatus(rootState: RootState.State, bootAutorunOk: Boolean) {
        state.rooted = false
        state.hookedNoRoot = false
        state.rootAuthorizationPending = false
        state.failed = false
        when (rootState) {
            RootState.State.ROOTED -> {
                state.rooted = true
            }
            RootState.State.HOOKED_NO_ROOT -> {
                state.rootAuthorizationPending = true
                state.hookedNoRoot = true
            }
            RootState.State.NOT_HOOKED -> {
                if (bootAutorunOk) {
                    state.rootAuthorizationPending = true
                }
            }
        }
    }

    private fun bootAutorunSucceededThisBoot(appCtx: Context, currentBoot: Int): Boolean {
        if (currentBoot < 0) return false
        val bootPrefs = appCtx.createDeviceProtectedStorageContext()
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return bootPrefs.getBoolean(PREF_BOOT_AUTORUN_SUCCESS, false) &&
            bootPrefs.getInt(PREF_BOOT_AUTORUN_COUNT, -1) == currentBoot
    }

    private fun applyModuleState(on: Boolean) {
        state.modulesEnabled = on
        val e = deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (on) e.remove("disable_modules") else e.putBoolean("disable_modules", true)
        e.apply()
    }

    private fun scanSuManagers(ctx: Context, apps: List<ApplicationInfo>): List<SuManagerEntry> {
        val pm = ctx.packageManager
        val self = ctx.packageName
        val found = mutableListOf<SuManagerEntry>()
        for (ai in apps) {
            if (ai.packageName == self) continue
            val dir = ai.nativeLibraryDir ?: continue
            if (!File(dir, "libksud.so").exists()) continue
            found.add(
                SuManagerEntry(
                    packageName = ai.packageName,
                    label = pm.getApplicationLabel(ai).toString(),
                    icon = try {
                        pm.getApplicationIcon(ai)
                    } catch (_: Exception) {
                        null
                    },
                ),
            )
        }
        return found.sortedBy { it.label.lowercase() }
    }

    private fun refreshPackageVisibility(
        requestIfDenied: Boolean,
        forceReloadManagers: Boolean,
        showDeniedToast: Boolean,
    ): Job? {
        val gen = ++ui.suManagerLoadGen
        val hadVisibility = state.hasPackageVisibility
        val permissionGranted = try {
            checkSelfPermission(android.Manifest.permission.QUERY_ALL_PACKAGES) ==
                PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
        if (!permissionGranted) {
            state.hasPackageVisibility = false
            ui.suManagers = emptyList()
            if (requestIfDenied) requestPackageVisibility()
            if (showDeniedToast) {
                Toast.makeText(this, R.string.query_all_packages_denied, Toast.LENGTH_LONG).show()
            }
            return null
        }
        val appCtx = applicationContext
        val shouldScanManagers = forceReloadManagers || !hadVisibility
        return lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val apps = try {
                    appCtx.packageManager.getInstalledApplications(0)
                } catch (_: Exception) {
                    emptyList()
                }
                val visible = apps.size > 1
                if (!visible) {
                    return@withContext PackageVisibilityResult(
                        hasVisibility = false,
                        managers = emptyList(),
                        matched = null,
                        managersUpdated = true,
                    )
                }
                if (!shouldScanManagers) {
                    return@withContext PackageVisibilityResult(
                        hasVisibility = true,
                        managers = emptyList(),
                        matched = null,
                        managersUpdated = false,
                    )
                }
                val scanned = scanSuManagers(appCtx, apps)
                val cePrefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val dePrefs = appCtx.createDeviceProtectedStorageContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val saved = cePrefs.getString(PREF_SU_MANAGER, null)
                val matched = saved?.let { pkg -> scanned.firstOrNull { it.packageName == pkg } }
                if (saved != null) {
                    if (matched != null) {
                        dePrefs.edit().putString(PREF_SU_MANAGER, matched.packageName).apply()
                    } else {
                        cePrefs.edit().remove(PREF_SU_MANAGER).apply()
                        dePrefs.edit().remove(PREF_SU_MANAGER).apply()
                    }
                }
                PackageVisibilityResult(
                    hasVisibility = true,
                    managers = scanned,
                    matched = matched,
                    managersUpdated = true,
                )
            }
            if (gen != ui.suManagerLoadGen) return@launch
            state.hasPackageVisibility = result.hasVisibility
            if (result.managersUpdated) {
                ui.suManagers = result.managers
                if (result.hasVisibility) {
                    state.suManagerPkg = result.matched?.packageName
                    state.suManagerLabel = result.matched?.label
                    state.suManagerIcon = result.matched?.icon
                }
            }
            if (!result.hasVisibility) {
                if (requestIfDenied) requestPackageVisibility()
                if (showDeniedToast) {
                    Toast.makeText(this@MainActivity, R.string.query_all_packages_denied, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun selectSuManager(entry: SuManagerEntry) {
        prefs().edit().putString(PREF_SU_MANAGER, entry.packageName).apply()
        deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(PREF_SU_MANAGER, entry.packageName).apply()
        state.suManagerPkg = entry.packageName
        state.suManagerLabel = entry.label
        state.suManagerIcon = entry.icon
    }

    private fun requestPackageVisibility() {
        packageVisibilityLauncher.launch(android.Manifest.permission.QUERY_ALL_PACKAGES)
    }

    private data class PackageVisibilityResult(
        val hasVisibility: Boolean,
        val managers: List<SuManagerEntry>,
        val matched: SuManagerEntry?,
        val managersUpdated: Boolean,
    )

    private data class InitialDiskState(
        val recent: List<String>,
        val latestFileName: String?,
        val raw: String,
        val parsed: List<LogLine>,
        val rootState: RootState.State,
        val bootAutorunOk: Boolean,
    )

    private data class LoadedLog(
        val recent: List<String>,
        val fileName: String,
        val raw: String,
        val parsed: List<LogLine>,
    )

    companion object {
        private const val TAG = "dfroot"
        private const val PREFS = "dfroot"
        private const val PREF_SU_MANAGER = "su_manager"
        private const val PREF_HIDE_WARNINGS = "hide_warnings"
        private const val PREF_PARTITIONS_READ_ONLY = "partitions_read_only"
        private const val PREF_AUTO_SOFT_REBOOT = "auto_soft_reboot"
        private const val PREF_AUTORUN = "autorun"
        private const val PREF_AUTORUN_LEGACY = "autorun_expert_hint"
        private const val PREF_LAST_RUN_SUCCESS = "last_run_success"
        private const val PREF_LOG_BOOT_COUNT = "log_boot_count"
        private const val PREF_BOOT_AUTORUN_SUCCESS = "boot_autorun_success"
        private const val PREF_BOOT_AUTORUN_COUNT = "boot_autorun_boot_count"
        private const val LOG_HEADER = "SYSTEM"
        private const val RUN_SUCCESS_DISMISS_DELAY_MS = 350L
        private const val MIN_REFRESH_DURATION_MS = 350L

        private val LOG_STEP_DOTS_REGEX = Regex("\\d+\\s*([\u2026]|\\.{3})?")
        private val LOG_OFFSET_REGEX = Regex("\\+0x[0-9a-fA-F]+$")
        private val LOG_HEADER_REGEX = Regex("^===\\s*(.*?)\\s*===$")
        private val LOG_RESULT_HEADER_REGEX = Regex("(===\\s*exploit\\s+(?:success|failed[^=]*)\\s*===)")

        private val navForwardTransition =
            (slideInHorizontally(spring(0.8f, 300f)) { it / 2 } +
                scaleIn(spring(1f, 500f), initialScale = 0.8f) +
                fadeIn(spring(1f, 1500f))) togetherWith
                (scaleOut(spring(1f, 150f), targetScale = 0.85f) +
                    slideOutHorizontally(spring(0.8f, 200f)) { -it / 2 } +
                    fadeOut(spring(1f, 1500f)))

        private val navPopTransition =
            (slideInHorizontally(tween(easing = LinearEasing)) { -it / 2 } +
                scaleIn(tween(easing = LinearEasing), initialScale = 0.8f) +
                fadeIn(tween(easing = LinearEasing), initialAlpha = 0.5f)) togetherWith
                (slideOutHorizontally(tween(easing = LinearEasing)) { it } +
                    scaleOut(tween(easing = LinearEasing), targetScale = 0.8f))
    }
}
