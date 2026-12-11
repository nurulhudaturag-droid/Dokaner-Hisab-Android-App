package com.dokanerhisab.app.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.BuildConfig
import com.dokanerhisab.app.data.UpdateChecker
import com.dokanerhisab.app.data.api.SettingsDto
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.UpdateController
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.theme.Palettes
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

private val RESTORE_TABLE_ORDER = listOf(
    "users", "settings", "expense_categories", "customers", "suppliers",
    "supplier_invoices", "products", "entries", "entry_lines", "ledger_lines", "balance_snapshots"
)

@Composable
fun SettingsScreen(nav: NavHostController, rootVm: RootViewModel, onChangeServer: () -> Unit) {
    val container = LocalApp.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme by container.prefs.theme.collectAsState()
    val themeColor by container.prefs.themeColor.collectAsState()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val pendingCount by container.queue.observeCount().collectAsState(initial = 0)

    var settings by remember { mutableStateOf<SettingsDto?>(null) }
    var shopName by remember { mutableStateOf("") }
    var shopPhone by remember { mutableStateOf("") }
    var shopAddress by remember { mutableStateOf("") }
    var currencySymbol by remember { mutableStateOf("৳") }
    var receiptFooter by remember { mutableStateOf("") }
    var receiptSize by remember { mutableStateOf("80mm") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    var curPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var passMsg by remember { mutableStateOf<String?>(null) }

    var curPassUser by remember { mutableStateOf("") }
    var newUsername by remember { mutableStateOf("") }
    var userMsg by remember { mutableStateOf<String?>(null) }

    var syncMsg by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateMsg by remember { mutableStateOf<String?>(null) }

    // backup / restore state
    var backupMsg by remember { mutableStateOf<String?>(null) }
    var restoreShowDialog by remember { mutableStateOf(false) }
    var restorePass by remember { mutableStateOf("") }
    var restoreBusy by remember { mutableStateOf(false) }
    var restoreProgress by remember { mutableStateOf<String?>(null) }
    var restoreMsg by remember { mutableStateOf<String?>(null) }
    var pendingRestoreText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.dokaner.settings() }.onSuccess {
            settings = it; shopName = it.shop_name; shopPhone = it.shop_phone; shopAddress = it.shop_address
            currencySymbol = it.currency_symbol; receiptFooter = it.receipt_footer; receiptSize = it.receipt_size
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupMsg = null
            runCatching { container.dokaner.backup() }
                .onSuccess { (bytes, _) ->
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                        .onSuccess { backupMsg = "ব্যাকআপ সংরক্ষিত" }
                        .onFailure { backupMsg = "লিখতে ব্যর্থ: ${it.message}" }
                }
                .onFailure { backupMsg = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            restoreMsg = null
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }
                .onFailure { restoreMsg = "ফাইল পড়তে ব্যর্থ: ${it.message}" }
                .getOrNull()
            if (text != null) { pendingRestoreText = text; restoreShowDialog = true }
        }
    }

    fun startRestore(password: String) {
        val text = pendingRestoreText ?: return
        restoreBusy = true; restoreProgress = null; restoreMsg = null
        scope.launch {
            runCatching {
                val root = container.api.json.parseToJsonElement(text) as JsonObject
                val tables = root["tables"] as? JsonObject ?: error("ব্যাকআপে tables নেই")
                val format = (root["format"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: ""
                val version = ((root["version"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()) ?: 0
                val exportedAt = (root["exported_at"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: ""
                val token = container.dokaner.restoreBegin(password, format, version, exportedAt)
                for (table in RESTORE_TABLE_ORDER) {
                    val rows = tables[table] as? JsonArray ?: JsonArray(emptyList())
                    if (rows.isEmpty()) {
                        container.dokaner.restoreChunk(token, table, "[]", true)
                        continue
                    }
                    val chunkSize = 200
                    var i = 0
                    while (i < rows.size) {
                        val end = minOf(i + chunkSize, rows.size)
                        val slice = rows.slice(i until end)
                        val isLast = end >= rows.size
                        container.dokaner.restoreChunk(token, table, JsonArray(slice).toString(), isLast)
                        restoreProgress = "$table: $end/${rows.size}"
                        i = end
                    }
                }
                container.dokaner.restoreFinish(token, password)
            }
                .onSuccess {
                    restoreBusy = false; restoreShowDialog = false; pendingRestoreText = null
                    restoreMsg = "রিস্টোর সম্পন্ন — আবার লগইন করুন"
                    rootVm.forceLogout()
                }
                .onFailure {
                    restoreBusy = false; restoreShowDialog = false; pendingRestoreText = null
                    restoreMsg = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message
                }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTopBar(title = "সেটিংস", onBack = { nav.popBackStack() })

            SectionTitle("অ্যাপ্লিকেন্স")
            Text(
                "থিম মোড",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("system" to "সিস্টেম", "light" to "লাইট", "dark" to "ডার্ক").forEach { (k, l) ->
                    FilterChip(selected = theme == k, onClick = { container.prefs.setTheme(k) }, label = { Text(l) })
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "থিমের রঙ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Palettes.all.forEach { p ->
                    val selected = themeColor == p.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { container.prefs.setThemeColor(p.id) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(p.gradient))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            p.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("বাংলা সংখ্যা দেখান", modifier = Modifier.weight(1f))
                Switch(checked = bnDigits, onCheckedChange = { container.prefs.setBnDigits(it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("টাকা লুকান (প্রাইভেসি)", modifier = Modifier.weight(1f))
                Switch(checked = privacy, onCheckedChange = { container.prefs.setPrivacy(it) })
            }

            SectionTitle("দোকানের তথ্য")
            OutlinedTextField(value = shopName, onValueChange = { shopName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("দোকানের নাম") }, singleLine = true)
            OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ফোন") }, singleLine = true)
            OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ঠিকানা") }, singleLine = true)
            OutlinedTextField(value = currencySymbol, onValueChange = { currencySymbol = it }, modifier = Modifier.fillMaxWidth(), label = { Text("মুদ্রা প্রতীক") }, singleLine = true)
            OutlinedTextField(value = receiptFooter, onValueChange = { receiptFooter = it }, modifier = Modifier.fillMaxWidth(), label = { Text("রিসিট ফুটার") }, singleLine = true)
            OutlinedTextField(value = receiptSize, onValueChange = { receiptSize = it }, modifier = Modifier.fillMaxWidth(), label = { Text("রিসিট সাইজ (যেমন 80mm)") }, singleLine = true)
            LoadingButton(text = "সেভ করুন", loading = busy, onClick = {
                val base = settings ?: SettingsDto()
                busy = true; msg = null
                scope.launch {
                    runCatching { container.dokaner.putSettings(base.copy(shop_name = shopName, shop_phone = shopPhone, shop_address = shopAddress, currency_symbol = currencySymbol, receipt_footer = receiptFooter, receipt_size = receiptSize)) }
                        .onSuccess { busy = false; msg = "সংরক্ষিত" }
                        .onFailure { busy = false; msg = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                }
            })
            msg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            SectionTitle("ইউজারনেম পরিবর্তন")
            OutlinedTextField(value = curPassUser, onValueChange = { curPassUser = it }, modifier = Modifier.fillMaxWidth(), label = { Text("বর্তমান পাসওয়ার্ড") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(value = newUsername, onValueChange = { newUsername = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নতুন ইউজারনেম") }, singleLine = true)
            LoadingButton(text = "ইউজারনেম পরিবর্তন", loading = false, onClick = {
                if (newUsername.length < 3) { userMsg = "ইউজারনেম কমপক্ষে ৩ অক্ষর"; return@LoadingButton }
                scope.launch {
                    runCatching { container.dokaner.changeUsername(curPassUser, newUsername) }
                        .onSuccess { userMsg = "ইউজারনেম পরিবর্তিত"; curPassUser = ""; newUsername = "" }
                        .onFailure { userMsg = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                }
            })
            userMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            SectionTitle("পাসওয়ার্ড পরিবর্তন")
            OutlinedTextField(value = curPass, onValueChange = { curPass = it }, modifier = Modifier.fillMaxWidth(), label = { Text("বর্তমান পাসওয়ার্ড") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(value = newPass, onValueChange = { newPass = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নতুন পাসওয়ার্ড") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            LoadingButton(text = "পাসওয়ার্ড পরিবর্তন", loading = false, onClick = {
                if (newPass.length < 8) { passMsg = "নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষর"; return@LoadingButton }
                scope.launch {
                    runCatching { container.dokaner.changePassword(curPass, newPass) }
                        .onSuccess { passMsg = "পাসওয়ার্ড পরিবর্তিত"; curPass = ""; newPass = "" }
                        .onFailure { passMsg = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                }
            })
            passMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            SectionTitle("ব্যাকআপ ও রিস্টোর")
            Button(onClick = { backupLauncher.launch("dokaner-hisab-backup.json") }, modifier = Modifier.fillMaxWidth()) { Text("ব্যাকআপ ডাউনলোড") }
            OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.fillMaxWidth()) { Text("রিস্টোর (ফাইল নির্বাচন)") }
            backupMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            restoreMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            SectionTitle("অফলাইন সিঙ্ক")
            Text("$pendingCount টি এন্ট্রি সিঙ্কের অপেক্ষায়", style = MaterialTheme.typography.bodyMedium)
            LoadingButton(text = "সিঙ্ক করুন", loading = false, enabled = pendingCount > 0, onClick = {
                syncMsg = null
                scope.launch {
                    val out = container.sync.syncAll()
                    syncMsg = "সিঙ্ক: ${out.synced} সফল, ${out.failed} ব্যর্থ" + (out.stoppedReason?.let { " — $it" } ?: "")
                }
            })
            syncMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            SectionTitle("আপডেট")
            OutlinedButton(
                onClick = {
                    if (checkingUpdate) return@OutlinedButton
                    checkingUpdate = true; updateMsg = null
                    scope.launch {
                        val u = UpdateChecker.check()
                        checkingUpdate = false
                        when {
                            u == null -> updateMsg = "চেক করা যায়নি — ইন্টারনেট সংযোগ দেখুন"
                            u.versionCode > BuildConfig.VERSION_CODE && u.apkUrl.isNotBlank() -> {
                                updateMsg = "নতুন সংস্করণ ${u.versionName} পাওয়া গেছে"
                                UpdateController.show(u)
                            }
                            else -> updateMsg = "আপনি সর্বশেষ সংস্করণ (v${u.versionName}) ব্যবহার করছেন"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !checkingUpdate
            ) { Text(if (checkingUpdate) "চেক হচ্ছে…" else "আপডেট চেক করুন") }
            updateMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            SectionTitle("সার্ভার")
            TextButton(onClick = onChangeServer, modifier = Modifier.fillMaxWidth()) { Text("সার্ভার বদলান") }
            TextButton(onClick = { rootVm.forceLogout() }, modifier = Modifier.fillMaxWidth()) { Text("লগআউট", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (restoreShowDialog) {
        AlertDialog(
            onDismissRequest = { if (!restoreBusy) { restoreShowDialog = false; pendingRestoreText = null } },
            title = { Text("রিস্টোর নিশ্চিত করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("সব ডেটা ব্যাকআপ দিয়ে প্রতিস্থাপিত হবে। চালিয়ে যেতে বর্তমান পাসওয়ার্ড দিন।")
                    OutlinedTextField(value = restorePass, onValueChange = { restorePass = it }, modifier = Modifier.fillMaxWidth(), label = { Text("বর্তমান পাসওয়ার্ড") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    if (restoreBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        restoreProgress?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { startRestore(restorePass) }, enabled = !restoreBusy && restorePass.isNotBlank()) { Text("রিস্টোর") }
            },
            dismissButton = { TextButton(onClick = { restoreShowDialog = false; pendingRestoreText = null }, enabled = !restoreBusy) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium)
}