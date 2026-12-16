package cc.star0.wear.dirtyfrag

import android.content.Context
import android.system.Os
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource

class UiState {
    var autorun by mutableStateOf(false)
    var autoReboot by mutableStateOf(false)
    var modulesEnabled by mutableStateOf(true)
    var expertMode by mutableStateOf(false)
    var hideWarnings by mutableStateOf(false)
    var bootReceiverEnabled by mutableStateOf(false)
    var hasPackageVisibility by mutableStateOf(false)

    var suManagerPkg by mutableStateOf<String?>(null)
    var suManagerLabel by mutableStateOf<String?>(null)
    var suManagerIcon by mutableStateOf<android.graphics.drawable.Drawable?>(null)

    var running by mutableStateOf(false)
    var rooted by mutableStateOf(false)
    var hookedNoRoot by mutableStateOf(false)
    var rootAuthorizationPending by mutableStateOf(false)
    var failed by mutableStateOf(false)

    var runStep by mutableStateOf(0)

    var kernelSupport by mutableStateOf(KernelSupport.UNSUPPORTED_KMI)
    val kernelSupported: Boolean
        get() = kernelSupport == KernelSupport.SUPPORTED
    val kernelKmiSupported: Boolean
        get() = kernelSupport != KernelSupport.UNSUPPORTED_KMI

    companion object {
        const val RUN_STEPS = 20
    }

    val runEnabled: Boolean
        get() = kernelKmiSupported && hasPackageVisibility && suManagerPkg != null &&
            !failed && !hookedNoRoot && !rootAuthorizationPending && !rooted && !running

    var exploitPhase by mutableStateOf("")

    var logLines by mutableStateOf(listOf<LogLine>())
    var lastRunLines by mutableStateOf(listOf<LogLine>())
    var availableLogFileNames by mutableStateOf(listOf<String>())
    var selectedLogFileName by mutableStateOf<String?>(null)
    var selectedLogLines by mutableStateOf(listOf<LogLine>())
}

internal val RunSuccessGreen = Color(0xFF81C995)
internal val RunFailedRed = Color(0xFFFF8A80)

internal fun kernelSupportNow(context: Context): KernelSupport {
    val uname = try {
        Os.uname()
    } catch (e: android.system.ErrnoException) {
        Log.w("KernelSupport", "Unable to read kernel identity", e)
        return KernelSupport.UNSUPPORTED_KMI
    }
    val supportedUnameLines = context.resources.getStringArray(R.array.supported_kernels).asList()
    return KernelSupport.detect(uname.release, uname.version, supportedUnameLines)
}

data class SuManagerEntry(
    val packageName: String,
    val label: String,
    val icon: android.graphics.drawable.Drawable? = null,
)
