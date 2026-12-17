package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.MoneyAccount
import com.dokanerhisab.app.domain.Wallet
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.PaymentSplit
import com.dokanerhisab.app.ui.components.PaymentValue
import com.dokanerhisab.app.ui.components.SplitMode
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun InvestmentScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()

    var kind by remember { mutableStateOf("investment") } // investment | equipment
    var account by remember { mutableStateOf("cash") }
    var wallet by remember { mutableStateOf<String?>("bkash") }
    var date by remember { mutableStateOf(Dates.today()) }
    var amount by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.INVESTMENT) {
            rootVm.pendingEdit.value = null
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e ->
                    val meta = e.meta?.let { runCatching { container.api.json.parseToJsonElement(it) as JsonObject }.getOrNull() }
                    fun metaStr(k: String): String? = (meta?.get(k) as? JsonPrimitive)?.content?.takeIf { it != "null" && it.isNotBlank() }
                    val targetKind = if (e.type == "equipment") "equipment" else "investment"
                    date = e.entry_date; title = e.title ?: ""; amount = e.total
                    kind = targetKind
                    if (targetKind == "investment") {
                        account = metaStr("account") ?: "cash"
                        wallet = metaStr("wallet") ?: "bkash"
                    } else {
                        val p = meta?.get("payment") as? JsonObject
                        fun pay(k: String): Long = (p?.get(k) as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                        payment = if (p == null) PaymentValue(cash = e.total) else PaymentValue(
                            cash = pay("cash"),
                            digital = pay("digital"),
                            capital = pay("capital"),
                            wallet = (p["wallet"] as? JsonPrimitive)?.content?.takeIf { it != "null" && it.isNotBlank() } ?: "bkash"
                        )
                    }
                    editId = pending.second
                }
            }
        }
    }

    fun doSave(force: Boolean) {
        busy = true; error = null
        scope.launch {
            val payload = if (kind == "investment") {
                buildJsonObject {
                    put("type", "investment")
                    put("entry_date", date)
                    put("account", account)
                    if (account == "digital") put("wallet", wallet)
                    put("amount", amount ?: 0)
                    if (title.isNotBlank()) put("title", title)
                    if (force) put("force", true)
                }.toString()
            } else {
                val pay = if (payment.cash == 0L && payment.digital == 0L && payment.capital == 0L && (amount ?: 0) > 0) PaymentValue(cash = amount ?: 0) else payment
                buildJsonObject {
                    put("type", "equipment")
                    put("entry_date", date)
                    put("title", title.ifBlank { "সরঞ্জাম" })
                    put("amount", amount ?: 0)
                    put("payment", buildJsonObject {
                        put("cash", pay.cash); put("digital", pay.digital); put("capital", pay.capital)
                        put("wallet", if (pay.digital > 0) pay.wallet else null)
                    })
                    if (force) put("force", true)
                }.toString()
            }
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> { busy = false; message = "সংরক্ষিত"; if (editId != null) nav.popBackStack() else { amount = null; title = ""; payment = PaymentValue() } }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়" }
                is EntrySave.Result.Fail -> { busy = false; if (r.code == "NEGATIVE_BALANCE") showForce = true else error = r.message }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "বিনিয়োগ / সরঞ্জাম", onBack = { nav.popBackStack() })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = kind == "investment", onClick = { kind = "investment" }, label = { Text("বিনিয়োগ") })
                FilterChip(selected = kind == "equipment", onClick = { kind = "equipment" }, label = { Text("সরঞ্জাম/আসবাব") })
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)
            if (kind == "investment") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyAccount.entries.forEach { a ->
                        FilterChip(selected = account == a.key, onClick = { account = a.key }, label = { Text(a.labelBn) })
                    }
                }
                if (account == "digital") {
                    Wallet.choices(wallet).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { w ->
                                FilterChip(selected = wallet == w.key, onClick = { wallet = w.key }, label = { Text(w.labelBn) })
                            }
                        }
                    }
                }
            }
            MoneyInput(amount, { amount = it }, Modifier.fillMaxWidth(), "পরিমাণ", resetKey = editId)
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("বিবরণ (ঐচ্ছিক)") }, singleLine = true)
            if (kind == "equipment") PaymentSplit(amount ?: 0, payment, SplitMode.Expense, { payment = it }, bnDigits, resetKey = editId)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                if ((amount ?: 0) <= 0) { error = "পরিমাণ দিন"; return@LoadingButton }
                if (kind == "investment" && account == "digital" && wallet == null) { error = "ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                doSave(false)
            })
            Text("শুরুর ব্যালেন্স বিনিয়োগ হিসেবে দিন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showForce) {
        AlertDialog(
            onDismissRequest = { showForce = false },
            title = { Text("ব্যালেন্স মাইনাস হবে") },
            text = { Text("তবুও সংরক্ষণ করবেন?") },
            confirmButton = { TextButton(onClick = { showForce = false; doSave(true) }) { Text("হ্যাঁ") } },
            dismissButton = { TextButton(onClick = { showForce = false }) { Text("বাতিল") } }
        )
    }
}