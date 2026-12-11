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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.api.EntryDto
import com.dokanerhisab.app.data.api.EntryLineDto
import com.dokanerhisab.app.data.api.EntriesListDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.EntryType
import com.dokanerhisab.app.domain.LedgerAccount
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.entryNumber
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.SecretAmount
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun routeForEntryType(type: String): String = when (type) {
    "sale_product", "sale_service", "sale_recharge" -> R.SALE
    "purchase" -> R.PURCHASE
    "expense" -> R.EXPENSES
    "due_collection" -> R.DUES
    "investment", "equipment" -> R.INVESTMENT
    else -> R.ACCOUNTS
}

@Composable
fun EntriesScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()

    var q by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var from by remember { mutableStateOf<String?>(null) }
    var to by remember { mutableStateOf<String?>(null) }
    var trash by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(1) }

    var data by remember { mutableStateOf<EntriesListDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var detail by remember { mutableStateOf<EntryDto?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<EntryDto?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true; error = null
        scope.launch {
            runCatching { container.dokaner.entries(from, to, typeFilter, q.ifBlank { null }, trash, page, 20) }
                .onSuccess { data = it; loading = false }
                .onFailure { error = it.message; loading = false }
        }
    }

    LaunchedEffect(Unit) { load() }

    fun openDetail(id: Long) {
        detailLoading = true
        scope.launch {
            runCatching { container.dokaner.entryDetail(id) }
                .onSuccess { detail = it; detailLoading = false }
                .onFailure { actionError = it.message; detailLoading = false }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("সব এন্ট্রি", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = q, onValueChange = { q = it }, modifier = Modifier.fillMaxWidth(), label = { Text("খুঁজুন") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = trash, onClick = { trash = !trash; page = 1 }, label = { Text(if (trash) "ট্র্যাশ" else "সক্রিয়") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { from = null; to = null; page = 1; }) { Text("তারিখ মুছুন") }
                OutlinedTextField(value = from ?: "", onValueChange = { from = it.ifBlank { null } }, modifier = Modifier.weight(1f), label = { Text("থেকে") }, singleLine = true)
                OutlinedTextField(value = to ?: "", onValueChange = { to = it.ifBlank { null } }, modifier = Modifier.weight(1f), label = { Text("পর্যন্ত") }, singleLine = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EntryType.entries.forEach { t ->
                    FilterChip(selected = typeFilter == t.key, onClick = { typeFilter = if (typeFilter == t.key) null else t.key; page = 1 }, label = { Text(t.labelBn) })
                }
            }
            TextButton(onClick = { q = ""; typeFilter = null; from = null; to = null; trash = false; page = 1 }) { Text("ফিল্টার মুছুন") }

            if (loading) CircularProgressIndicator()
            else if (error != null) ErrorState(error ?: "ব্যর্থ", onRetry = { load() })
            else {
                val d = data
                if (d != null) {
                    d.entries.forEach { e ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val t = EntryType.fromKey(e.type)
                                    Text((t?.labelBn ?: e.type) + "  " + entryNumber(t, e.id), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        (e.customer_name ?: e.party_name ?: e.title ?: "") + " • " + Dates.formatBn(e.entry_date),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                SecretAmount(e.total, privacy, bnDigits)
                                TextButton(onClick = { openDetail(e.id) }) { Text("বিস্তারিত") }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(enabled = page > 1, onClick = { page--; load() }) { Text("আগে") }
                        Text("${page} / ${((d.total + 19) / 20).coerceAtLeast(1)}", modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        TextButton(enabled = page * 20 < d.total, onClick = { page++; load() }) { Text("পরে") }
                    }
                    Text("${d.total} টি এন্ট্রি", style = MaterialTheme.typography.bodySmall)
                }
            }
            actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }

    // detail modal
    val det = detail
    if (det != null) {
        val t = EntryType.fromKey(det.type)
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text((t?.labelBn ?: det.type) + "  " + entryNumber(t, det.id)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Dates.formatBn(det.entry_date))
                    det.customer_name?.let { Text("গ্রাহক: $it") }
                    det.party_name?.let { Text("পক্ষ: $it") }
                    det.title?.let { Text("বিবরণ: $it") }
                    det.note?.let { Text("নোট: $it") }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("মোট", modifier = Modifier.weight(1f))
                        SecretAmount(det.total, privacy, bnDigits)
                    }
                    if (det.discount > 0) Row(modifier = Modifier.fillMaxWidth()) {
                        Text("ডিসকাউন্ট", modifier = Modifier.weight(1f))
                        Text(Money.format(det.discount, bnDigits = bnDigits))
                    }
                    if (det.lines.isNotEmpty()) {
                        Text("লাইনসমূহ", style = MaterialTheme.typography.labelMedium)
                        det.lines.forEach { l ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text((l.product_name ?: l.description ?: "-") + " ×" + l.qty, modifier = Modifier.weight(1f))
                                Text(Money.format(l.unit_price.let { if (t == EntryType.Purchase) l.unit_cost else it } * l.qty, bnDigits = bnDigits))
                            }
                        }
                    }
                    val metaObj = det.meta?.let { runCatching { container.api.json.parseToJsonElement(it) as JsonObject }.getOrNull() }
                    val pay = metaObj?.get("payment") as? JsonObject
                    if (pay != null) {
                        Text("পেমেন্ট", style = MaterialTheme.typography.labelMedium)
                        listOf("cash" to "ক্যাশ", "digital" to "ডিজিটাল", "due" to "বাকি", "capital" to "মালিকের পকেট").forEach { (k, label) ->
                            (pay[k] as? JsonPrimitive)?.content?.toLongOrNull()?.let { v ->
                                if (v > 0) Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(label, modifier = Modifier.weight(1f))
                                    Text(Money.format(v, bnDigits = bnDigits))
                                }
                            }
                        }
                    }
                    var showLedger by remember { mutableStateOf(false) }
                    TextButton(onClick = { showLedger = !showLedger }) { Text(if (showLedger) "লেজার লুকান" else "লেজার দেখুন") }
                    if (showLedger) {
                        det.ledger.forEach { ll ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(LedgerAccount.fromKey(ll.account)?.labelBn ?: ll.account, modifier = Modifier.weight(1f))
                                Text(Money.format(ll.amount, bnDigits = bnDigits), color = if (ll.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    TextButton(onClick = { detail = null; nav.navigate("receipt/${det.id}") }) { Text("রিসিট দেখুন") }
                    actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Column {
                    if (det.deleted_at == null) {
                        TextButton(onClick = {
                            detail = null
                            rootVm.requestEdit(routeForEntryType(det.type), det.id)
                            nav.navigate(routeForEntryType(det.type))
                        }) { Text("এডিট") }
                        TextButton(onClick = { confirmDelete = det }) { Text("মুছুন", color = MaterialTheme.colorScheme.error) }
                    } else {
                        TextButton(onClick = {
                            scope.launch {
                                runCatching { container.dokaner.restoreEntry(det.id, false) }
                                    .onSuccess { detail = null; load() }
                                    .onFailure { e ->
                                        val code = (e as? com.dokanerhisab.app.data.api.ApiException)?.code
                                        if (code == "NEGATIVE_BALANCE") {
                                            scope.launch {
                                                runCatching { container.dokaner.restoreEntry(det.id, true) }
                                                    .onSuccess { detail = null; load() }
                                                    .onFailure { ex -> actionError = ex.message }
                                            }
                                        } else actionError = e.message
                                    }
                            }
                        }) { Text("ফিরিয়ে আনুন") }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { detail = null }) { Text("বন্ধ") } }
        )
    }

    val cd = confirmDelete
    if (cd != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("মুছে ফেলবেন?") },
            text = { Text("এই এন্ট্রি ট্র্যাশে রাখা হবে। স্টক ও হিসাব পুনরায় গণনা হবে।") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = null
                    scope.launch {
                        runCatching { container.dokaner.deleteEntry(cd.id) }
                            .onSuccess { detail = null; load() }
                            .onFailure { e -> actionError = e.message }
                    }
                }) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("বাতিল") } }
        )
    }
}