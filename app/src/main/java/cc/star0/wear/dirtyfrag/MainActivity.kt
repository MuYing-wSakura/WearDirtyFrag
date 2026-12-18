package cc.star0.wear.dirtyfrag

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.entryProvider
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.SuccessConfirmationDialogContent
import androidx.wear.compose.material3.confirmationDialogCurvedText
import java.io.File
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val mainExecutor by lazy { Executors.newSingleThreadExecutor() }

    private var deCtx: Context? = null

    private var state = UiState()

    private var suManagers by mutableStateOf(listOf<SuManagerEntry>())

    private var showSuManagerDialog by mutableStateOf(false)
    private var showRunScreen by mutableStateOf(false)
    private var showRunSuccessDialog by mutableStateOf(false)
    private var pendingReturnHome by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        deCtx = createDeviceProtectedStorageContext()
        state.kernelSupport = kernelSupportNow(this)

        ensureQueryAllPackages()
        loadSuManagers()
        loadPrefs()

        setContent {
            WearDirtyFragTheme {
                AppScaffold(modifier = Modifier.fillMaxSize()) {
                    RootNavHost()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (deCtx != null) {
            val hadVisibility = state.hasPackageVisibility
            state.hasPackageVisibility = hasPackageVisibility()
            if (state.hasPackageVisibility && !hadVisibility) loadSuManagers()
        }
    }

    @androidx.compose.runtime.Composable
    private fun RootNavHost() {
        BackHandler(enabled = showRunScreen) { showRunScreen = false }
        when {
            showRunScreen -> RunScreen(
                state = state,
            )
            else -> LogNavHost()
        }

        SuManagerDialog(
            visible = showSuManagerDialog,
            managers = suManagers,
            selectedPkg = state.suManagerPkg,
            onConfirm = { entry ->
                entry?.let { selectSuManager(it) }
                showSuManagerDialog = false
            },
            onDismiss = { showSuManagerDialog = false },
        )

        val runSuccessText = stringResource(R.string.run_success_confirmation)
        val curvedTextStyle = ConfirmationDialogDefaults.curvedTextStyle
        SystemBackDialog(
            visible = showRunSuccessDialog,
            onDismissRequest = { dismissRunSuccess() },
            durationMillis = ConfirmationDialogDefaults.DurationMillis,
        ) {
            SuccessConfirmationDialogContent(
                curvedText = { confirmationDialogCurvedText(runSuccessText, curvedTextStyle) },
            )
        }
    }

    private fun dismissRunSuccess() {
        if (!showRunSuccessDialog) return
        showRunSuccessDialog = false
        if (showRunScreen) {
            showRunScreen = false
        } else {
            pendingReturnHome = true
        }
    }

    @androidx.compose.runtime.Composable
    private fun LogNavHost() {
        val navController = rememberLogNavigation()
        var qrUrl by rememberSaveable { mutableStateOf<String?>(null) }
        val currentRoute = navController.backStack.last()
        LaunchedEffect(pendingReturnHome) {
            if (pendingReturnHome) {
                navController.popToRoot()
            }
        }
        val entries = entryProvider<String> {
            entry("root") {
                RootScreen(
                    state = state,
                    onRunConfirmed = { startRun() },
                    onOpenProgress = { showRunScreen = true },
                    onOpenManager = { openSuManager() },
                    onPickSuManager = {
                        if (state.hasPackageVisibility) showSuManagerDialog = true
                        else requestPackageVisibility()
                    },
                    onOpenLog = { openLatestLog { navController.navigate("root", "log") } },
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
                    onHideWarningsChange = { checked ->
                        state.hideWarnings = checked
                        prefs().edit().putBoolean(PREF_HIDE_WARNINGS, checked).apply()
                    },
                    onOpenAbout = { navController.navigate("root", "about") },
                    pendingReturnHome = pendingReturnHome,
                    onReturnHomeHandled = { pendingReturnHome = false },
                )
            }
            entry("log") {
                LogScreen(
                    lines = state.selectedLogLines,
                    onOpenMenu = { navController.navigate("log", "logMenu") },
                    onBack = { navController.popBackStack("log") },
                )
            }
            entry("logMenu") {
                LogMenuScreen(
                    rawText = selectedLogText(),
                    logFileNames = state.availableLogFileNames,
                    selectedLogFileName = state.selectedLogFileName,
                    onSelectLog = { fileName ->
                        selectLog(fileName)
                        navController.popBackStack("logMenu")
                    },
                    onCopied = {
                        Toast.makeText(this@MainActivity, R.string.log_copied, Toast.LENGTH_SHORT).show()
                    },
                    onSave = { saveLogToDownloads() },
                    onExport = { shareLogText() },
                    onBack = { navController.popBackStack("logMenu") },
                )
            }
            entry("about") {
                AboutScreen(
                    onOpenUrl = { url -> openUrl(url) },
                    onShowQrCode = { url ->
                        qrUrl = url
                        navController.navigate("about", "aboutQr")
                    },
                    onShowTipCode = { navController.navigate("about", "aboutTip") },
                    onBack = { navController.popBackStack("about") },
                )
            }
            entry("aboutTip") {
                TipCodeScreen(onBack = { navController.popBackStack("aboutTip") })
            }
            entry("aboutQr") {
                val url = qrUrl
                if (url != null) {
                    QrCodeScreen(
                        url = url,
                        onBack = { navController.popBackStack("aboutQr") },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack("aboutQr") }
                }
            }
        }
        NavDisplay(
            backStack = navController.backStack,
            onBack = { navController.popBackStack(currentRoute) },
            sceneStrategies = listOf(
                rememberSwipeDismissableSceneStrategy(isUserSwipeEnabled = false),
            ),
            entryProvider = entries,
        )
    }

    private fun openUrl(url: String): Boolean {
        return try {
            startActivity(
                Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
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
        val pkg = state.suManagerPkg
        if (pkg != null) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        }
    }

    private fun startRun() {
        if (!state.runEnabled) return
        if (!RunLog.beginRun(this)) {
            Toast.makeText(this, R.string.log_prepare_failed, Toast.LENGTH_LONG).show()
            return
        }
        state.running = true
        state.failed = false
        state.rootAuthorizationPending = false
        showRunSuccessDialog = false
        pendingReturnHome = false
        state.runStep = 0
        state.logLines = listOf(LogLine(LOG_HEADER, true))
        RunLog.append(this, LOG_HEADER)
        state.selectedLogFileName = RunLog.CURRENT_FILE_NAME
        state.lastRunLines = parseRunLog(RunLog.CURRENT_FILE_NAME)
        refreshRunLogs()
        state.selectedLogLines = state.lastRunLines
        prefs().edit().putInt(PREF_LOG_BOOT_COUNT, bootCount()).apply()
        prefs().edit().putBoolean(PREF_LAST_RUN_SUCCESS, false).apply()
        showRunScreen = true
        val intent = Intent(this, JailbreakService::class.java)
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

    private fun finishRun(rc: Int) {
        state.running = false
        val rooted = rc == 0 || RootState.state() == RootState.State.ROOTED
        state.rooted = rooted
        state.rootAuthorizationPending = !rooted && RootState.hooked()
        state.hookedNoRoot = !rooted && RootState.hooked()
        state.failed = !rooted && !RootState.hooked()
        if (rooted) {
            showRunSuccessDialog = true
        }
        refreshRunLogs()
        state.lastRunLines = parseRunLog(RunLog.CURRENT_FILE_NAME)
        if (state.selectedLogFileName == RunLog.CURRENT_FILE_NAME) {
            state.selectedLogLines = state.lastRunLines
        }
    }

    private fun onReportText(msg: String) {
        msg.split("\n").forEach { line -> driveProgress(line.trim()) }
        msg.split("\n")
            .map { it.trim() }
            .filter { t ->
                when {
                    t.isEmpty() -> false
                    t.matches(Regex("\\d+\\s*([\u2026]|\\.{3})?")) -> false
                    t.contains("hook=") -> false
                    t == "ksud start: SUCCESS" -> false
                    t.contains("ERROR - ") -> false
                    else -> true
                }
            }
            .forEach { t ->
                val stripped = t.replace(Regex("\\+0x[0-9a-fA-F]+$"), "")
                appendLog(stripHeader(stripped))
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

    private fun appendLog(line: String) {
        val isHeader = isHeader(line)
        state.logLines = state.logLines + LogLine(localizeLogLine(line), isHeader)
    }

    private fun stripHeader(t: String): String {
        val m = Regex("^===\\s*(.*?)\\s*===$").find(t) ?: return t
        return m.groupValues[1].uppercase().let {
            if (it == "EXPLOIT (PATCHING FILES)") "PATCHING" else it
        }
    }

    private fun isHeader(line: String): Boolean =
        line == "SETUP" || line == "PATCHING" || line == "EXPLOIT (PATCHING FILES)" ||
            line == "INIT" || line == "CLEANUP" || line.startsWith("EXPLOIT FAILED") ||
            line == "SYSTEM"

    private fun localizeLogLine(line: String): String {
        return LocalizedLogLines.localize(this, line)
    }

    private fun bootCount(): Int =
        try {
            Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT)
        } catch (e: Exception) {
            -1
        }

    private fun restoreLastLog() {
        refreshRunLogs()
        var latestFileName = state.availableLogFileNames.firstOrNull()
        if (latestFileName == null) {
            state.lastRunLines = emptyList()
            state.logLines = emptyList()
            state.selectedLogFileName = null
            state.selectedLogLines = emptyList()
            return
        }
        val savedBoot = prefs().getInt(PREF_LOG_BOOT_COUNT, -1)
        if (savedBoot != bootCount()) {
            try {
                RunLog.append(
                    this,
                    latestFileName,
                    "=== log preserved from a previous boot (device restarted mid-run) ===",
                )
            } catch (e: Exception) {
                Log.e(TAG, "append preserved marker failed", e)
            }
            prefs().edit()
                .putInt(PREF_LOG_BOOT_COUNT, bootCount())
                .putBoolean(PREF_LAST_RUN_SUCCESS, false)
                .apply()
            refreshRunLogs()
            latestFileName = state.availableLogFileNames.firstOrNull() ?: latestFileName
        }
        try {
            val parsed = parseRunLog(latestFileName)
            state.lastRunLines = parsed
            state.logLines = parsed
            state.selectedLogFileName = latestFileName
            state.selectedLogLines = parsed
        } catch (e: Exception) {
            Log.e(TAG, "restore latest run log failed", e)
        }
    }

    private fun readRunLog(fileName: String): String {
        val raw = RunLog.read(this, fileName).trim()
        return Regex("(===\\s*exploit\\s+(?:success|failed[^=]*)\\s*===)")
            .replace(raw) { m -> m.value.lowercase() }
    }

    private fun parseRunLog(fileName: String): List<LogLine> {
        return try {
            readRunLog(fileName).split("\n").mapNotNull { line ->
                val t = line.trim()
                when {
                    t.isEmpty() || t == "LAST RUN" || t == "EXPLOIT SUCCESS" -> null
                    else -> LogLine(localizeLogLine(t), isHeader(t))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "parse run log failed: $fileName", e)
            emptyList()
        }
    }

    private fun refreshRunLogs() {
        state.availableLogFileNames = RunLog.recentFileNames(this)
        if (state.selectedLogFileName !in state.availableLogFileNames) {
            state.selectedLogFileName = state.availableLogFileNames.firstOrNull()
        }
    }

    private fun openLatestLog(openPage: () -> Unit) {
        refreshRunLogs()
        val latest = state.availableLogFileNames.firstOrNull() ?: return
        selectLog(latest)
        openPage()
    }

    private fun selectLog(fileName: String) {
        if (fileName !in state.availableLogFileNames) return
        state.selectedLogFileName = fileName
        state.selectedLogLines = parseRunLog(fileName)
    }

    private fun selectedLogText(): String =
        state.selectedLogFileName?.let { RunLog.read(this, it) }.orEmpty()

    private fun saveLogToDownloads() {
        val log = selectedLogText()
        if (log.isBlank()) return
        try {
            val values = android.content.ContentValues().apply {
                put(
                    android.provider.MediaStore.Downloads.DISPLAY_NAME,
                    state.selectedLogFileName ?: RunLog.CURRENT_FILE_NAME,
                )
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/plain")
            }
            val uri = contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: return
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(log.toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(this, R.string.log_saved, Toast.LENGTH_SHORT).show()
            startActivity(Intent(DownloadManager_ACTION_VIEW_DOWNLOADS))
        } catch (e: Exception) {
            Log.e(TAG, "save log failed", e)
        }
    }

    private fun shareLogText() {
        val log = selectedLogText()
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
        state.running = false
        persistBootSettings(autorun = state.autorun, autoSoftReboot = state.autoReboot)
        setBootReceiverEnabled(state.autorun)
        state.bootReceiverEnabled = isBootReceiverEnabled()
        restoreLastLog()
        restoreStatus()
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

    private fun isBootReceiverEnabled(): Boolean =
        packageManager.getComponentEnabledSetting(ComponentName(this, BootReceiver::class.java)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED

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
        state.bootReceiverEnabled = enabled
    }

    private fun restoreStatus() {
        state.rooted = false
        state.hookedNoRoot = false
        state.rootAuthorizationPending = false
        state.failed = false
        when (RootState.state()) {
            RootState.State.ROOTED -> {
                state.rooted = true
            }
            RootState.State.HOOKED_NO_ROOT -> {
                state.rootAuthorizationPending = true
                state.hookedNoRoot = true
            }
            RootState.State.NOT_HOOKED -> {
                if (bootAutorunSucceededThisBoot()) {
                    state.rootAuthorizationPending = true
                }
            }
        }
    }

    private fun bootAutorunSucceededThisBoot(): Boolean {
        val currentBoot = bootCount()
        if (currentBoot < 0) return false
        val bootPrefs = deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return bootPrefs.getBoolean(PREF_BOOT_AUTORUN_SUCCESS, false) &&
            bootPrefs.getInt(PREF_BOOT_AUTORUN_COUNT, -1) == currentBoot
    }

    private fun applyModuleState(on: Boolean) {
        state.modulesEnabled = on
        val e = deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (on) e.remove("disable_modules") else e.putBoolean("disable_modules", true)
        e.apply()
    }

    private fun scanSuManagers(ctx: Context): List<SuManagerEntry> {
        val pm = ctx.packageManager
        val self = ctx.packageName
        val found = mutableListOf<SuManagerEntry>()
        for (ai in pm.getInstalledApplications(0)) {
            if (ai.packageName == self) continue
            val dir = ai.nativeLibraryDir ?: continue
            if (!File(dir, "libksud.so").exists()) continue
            found.add(
                SuManagerEntry(
                    packageName = ai.packageName,
                    label = pm.getApplicationLabel(ai).toString(),
                    icon = try {
                        pm.getApplicationIcon(ai)
                    } catch (e: Exception) {
                        null
                    },
                )
            )
        }
        return found.sortedBy { it.label.lowercase() }
    }

    private fun loadSuManagers() {
        if (!state.hasPackageVisibility) {
            suManagers = emptyList()
            return
        }
        suManagers = scanSuManagers(this)
        val saved = prefs().getString(PREF_SU_MANAGER, null)
        state.suManagerPkg = null
        state.suManagerLabel = null
        state.suManagerIcon = null
        if (saved != null) {
            val match = suManagers.firstOrNull { it.packageName == saved }
            if (match != null) {
                deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(PREF_SU_MANAGER, match.packageName).apply()
                state.suManagerPkg = match.packageName
                state.suManagerLabel = match.label
                state.suManagerIcon = match.icon
            } else {
                prefs().edit().remove(PREF_SU_MANAGER).apply()
                deCtx!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().remove(PREF_SU_MANAGER).apply()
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

    private fun ensureQueryAllPackages() {
        state.hasPackageVisibility = hasPackageVisibility()
        if (!state.hasPackageVisibility) requestPackageVisibility()
    }

    private fun requestPackageVisibility() {
        val required = arrayOf(android.Manifest.permission.QUERY_ALL_PACKAGES)
        val missing = required.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
        requestPermissions(
            if (missing.isEmpty()) required else missing,
            REQUEST_PACKAGE_VISIBILITY,
        )
    }

    private fun hasPackageVisibility(): Boolean =
        try {
            checkSelfPermission(android.Manifest.permission.QUERY_ALL_PACKAGES) ==
                PackageManager.PERMISSION_GRANTED &&
                packageManager.getInstalledApplications(0).size > 1
        } catch (e: Exception) {
            false
        }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PACKAGE_VISIBILITY) {
            state.hasPackageVisibility = hasPackageVisibility()
            if (state.hasPackageVisibility) {
                loadSuManagers()
            } else {
                Toast.makeText(this, R.string.query_all_packages_denied, Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val TAG = "dfroot"
        private const val PREFS = "dfroot"
        private const val PREF_SOFT_REBOOT = "soft_reboot"
        private const val PREF_SU_MANAGER = "su_manager"
        private const val PREF_HIDE_WARNINGS = "hide_warnings"
        private const val PREF_AUTO_SOFT_REBOOT = "auto_soft_reboot"
        private const val PREF_AUTORUN = "autorun"
        private const val PREF_AUTORUN_LEGACY = "autorun_expert_hint"
        private const val PREF_LAST_RUN_SUCCESS = "last_run_success"
        private const val PREF_LOG_BOOT_COUNT = "log_boot_count"
        private const val PREF_BOOT_AUTORUN_SUCCESS = "boot_autorun_success"
        private const val PREF_BOOT_AUTORUN_COUNT = "boot_autorun_boot_count"
        private const val REQUEST_PACKAGE_VISIBILITY = 1
        private const val LOG_HEADER = "SYSTEM"
        private val DownloadManager_ACTION_VIEW_DOWNLOADS =
            "android.app.DownloadManager.ACTION_VIEW_DOWNLOADS"
    }
}
