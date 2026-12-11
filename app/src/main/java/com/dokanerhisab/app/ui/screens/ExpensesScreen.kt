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
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.Combobox
import com.dokanerhisab.app.ui.components.ComboItem
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.PaymentSplit
import com.dokanerhisab.app.ui.components.PaymentValue
import com.dokanerhisab.app.ui.components.SplitMode
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun ExpensesScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()

    var categories by remember { mutableStateOf(emptyList<com.dokanerhisab.app.data.api.ExpenseCategoryDto>()) }
    var date by remember { mutableStateOf(Dates.today()) }
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf<Long?>(null) }
    var party by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.dokaner.expenseCategories() }.onSuccess { categories = it.filter { c -> c.active == 1 || c.is_system == 1 } }
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.EXPENSES) {
            rootVm.pendingEdit.value = null
            editId = pending.second
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e ->
                    date = e.entry_date; note = e.note ?: ""; party = e.party_name ?: ""
                    category = e.meta?.let { m -> runCatching { container.api.json.parseToJsonElement(m) }.getOrNull()?.let { (it as? kotlinx.serialization.json.JsonObject)?.get("category")?.let { c -> (c as? kotlinx.serialization.json.JsonPrimitive)?.content } } } ?: ""
                    amount = e.total
                }
            }
        }
    }

    fun doSave(force: Boolean) {
        busy = true; error = null
        scope.launch {
            val pay = if (payment.cash == 0L && payment.digital == 0L && payment.capital == 0L && (amount ?: 0) > 0) PaymentValue(cash = amount ?: 0) else payment
            val payload = buildJsonObject {
                put("type", "expense")
                put("entry_date", date)
                put("category", category)
                put("amount", amount ?: 0)
                put("title", category)
                if (party.isNotBlank()) put("party_name", party)
                if (note.isNotBlank()) put("note", note)
                put("payment", buildJsonObject {
                    put("cash", pay.cash); put("digital", pay.digital); put("capital", pay.capital)
                    put("wallet", if (pay.digital > 0) pay.wallet else null)
                })
                if (force) put("force", true)
            }.toString()
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> { busy = false; message = "সংরক্ষিত"; if (editId != null) nav.popBackStack() else { amount = null; note = ""; party = ""; payment = PaymentValue() } }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়" }
                is EntrySave.Result.Fail -> { busy = false; if (r.code == "NEGATIVE_BALANCE") showForce = true else error = r.message }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "খরচ", onBack = { nav.popBackStack() })
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)
            Combobox(
                items = categories.map { ComboItem(it.name, null, it.name) },
                onPick = { category = it.label },
                label = "খরচের ধরন",
                placeholder = "নির্বাচন করুন",
                initialText = category
            )
            MoneyInput(amount, { amount = it }, Modifier.fillMaxWidth(), "পরিমাণ")
            OutlinedTextField(value = party, onValueChange = { party = it }, modifier = Modifier.fillMaxWidth(), label = { Text("প্রাপক (ঐচ্ছিক)") }, singleLine = true)
            OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)
            PaymentSplit(amount ?: 0, payment, SplitMode.Expense, { payment = it }, bnDigits)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                if (category.isBlank() || (amount ?: 0) <= 0) { error = "ধরন ও পরিমাণ দিন"; return@LoadingButton }
                doSave(false)
            })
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