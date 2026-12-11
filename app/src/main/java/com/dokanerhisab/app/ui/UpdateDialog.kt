package com.dokanerhisab.app.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dokanerhisab.app.BuildConfig
import com.dokanerhisab.app.data.UpdateChecker
import com.dokanerhisab.app.data.UpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Lets any screen (e.g. Settings) hand a found update to the global install dialog. */
object UpdateController {
    private val _pending = MutableStateFlow<UpdateInfo?>(null)
    val pending: StateFlow<UpdateInfo?> = _pending.asStateFlow()

    fun show(info: UpdateInfo) { _pending.value = info }
    fun consume() { _pending.value = null }
}

/**
 * Checks GitHub for a newer APK at most once every 6 hours and shows an install dialog.
 * Drop this anywhere above the content; it renders as an overlay dialog.
 */
@Composable
fun AutoUpdateLauncher() {
    val context = LocalContext.current
    val prefs = LocalApp.current.prefs
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var show by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheck() < UPDATE_CHECK_INTERVAL_MS) return@LaunchedEffect
        prefs.setLastUpdateCheck(now)
        val u = UpdateChecker.check()
        if (u != null && u.versionCode > BuildConfig.VERSION_CODE && u.apkUrl.isNotBlank()) {
            UpdateController.show(u)
        }
    }

    val pending by UpdateController.pending.collectAsState()
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        UpdateController.consume()
        info = p
        show = true
    }

    val u = info
    if (show && u != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) show = false },
            title = { Text("নতুন সংস্করণ " + u.versionName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (u.notes.isNotBlank()) Text(u.notes)
                    if (downloading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("APK ডাউনলোড হচ্ছে…", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    }
                    errorMsg?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        downloading = true; errorMsg = null
                        scope.launch {
                            val f = UpdateChecker.downloadApk(context, u.apkUrl)
                            downloading = false
                            if (f != null) UpdateChecker.install(context, f)
                            else errorMsg = "ডাউনলোড ব্যর্থ — আবার চেষ্টা করুন"
                        }
                    },
                    enabled = !downloading
                ) { Text(if (downloading) "ডাউনলোড…" else "আপডেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { show = false }, enabled = !downloading) { Text("পরে") }
            }
        )
    }
}

private const val UPDATE_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000