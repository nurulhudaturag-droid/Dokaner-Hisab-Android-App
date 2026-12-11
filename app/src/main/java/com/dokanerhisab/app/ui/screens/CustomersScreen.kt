package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.CustomerDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.LoadingButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CustomersScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var q by rememberSaveable { mutableStateOf("") }
    var items by remember { mutableStateOf(DataCache.get<List<CustomerDto>>("customers:") ?: emptyList()) }
    var loading by remember { mutableStateOf(items.isEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomerDto?>(null) }
    var fName by remember { mutableStateOf("") }
    var fPhone by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    var ledgerFor by remember { mutableStateOf<CustomerDto?>(null) }
    var ledgerRows by remember { mutableStateOf(emptyList<com.dokanerhisab.app.data.api.LedgerLineDto>()) }
    var ledgerDue by remember { mutableStateOf(0L) }

    fun load() {
        if (items.isEmpty()) loading = true
        error = null
        val key = "customers:" + q.trim()
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, key) {
                container.dokaner.customers(q.ifBlank { null })
            }) {
                is CacheIO.LoadResult.Value -> { items = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(q, refreshTick) {
        delay(250)
        load()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("গ্রাহক", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { editing = null; fName = ""; fPhone = ""; formError = null; showForm = true }) { Text("+ নতুন") }
                }
            }
            item {
                OutlinedTextField(value = q, onValueChange = { q = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নাম বা মোবাইল") }, singleLine = true)
            }
            if (loading) item { CircularProgressIndicator() }
            else if (error != null && items.isEmpty()) item { ErrorState(error ?: "ব্যর্থ", onRetry = { load() }) }
            else {
                items(items, key = { it.id }) { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                                Text(c.phone ?: "মোবাইল নেই", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(Money.format(c.due, bnDigits = bnDigits), color = if (c.due > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = {
                                ledgerFor = c
                                scope.launch {
                                    runCatching { container.dokaner.customerLedger(c.id) }
                                        .onSuccess { ledgerRows = it.ledger; ledgerDue = it.due }
                                }
                            }) { Text("লেজার") }
                            TextButton(onClick = { editing = c; fName = c.name; fPhone = c.phone ?: ""; formError = null; showForm = true }) { Text("এডিট") }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "নতুন গ্রাহক" else "গ্রাহক এডিট") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fName, onValueChange = { fName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নাম") }, singleLine = true)
                    OutlinedTextField(value = fPhone, onValueChange = { fPhone = it }, modifier = Modifier.fillMaxWidth(), label = { Text("মোবাইল") }, singleLine = true)
                    formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                    if (fName.isBlank()) { formError = "নাম দিন"; return@LoadingButton }
                    busy = true; formError = null
                    scope.launch {
                        runCatching {
                            if (editing == null) container.dokaner.createCustomer(fName, fPhone.ifBlank { null })
                            else container.dokaner.updateCustomer(editing!!.id, fName, fPhone.ifBlank { null })
                        }.onSuccess {
                            busy = false; showForm = false
                            DataCache.invalidate("customers")
                            load()
                        }
                            .onFailure { busy = false; formError = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("বাতিল") } }
        )
    }

    val lf = ledgerFor
    if (lf != null) {
        AlertDialog(
            onDismissRequest = { ledgerFor = null },
            title = { Text(lf.name + " — লেজার") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("মোট বাকি", modifier = Modifier.weight(1f))
                        Text(Money.format(ledgerDue, bnDigits = bnDigits), color = MaterialTheme.colorScheme.error)
                    }
                    ledgerRows.forEach { l ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(Dates.formatBn(l.entry_date), style = MaterialTheme.typography.bodySmall)
                                Text(l.title ?: l.type ?: "", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                Money.format(l.amount, bnDigits = bnDigits),
                                color = if (l.amount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text("  বর্তমান: " + Money.format(l.running ?: 0, bnDigits = bnDigits), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ledgerFor = null; nav.navigate("statement/${lf.id}") }) { Text("স্টেটমেন্ট") }
                TextButton(onClick = { ledgerFor = null }) { Text("বন্ধ") }
            }
        )
    }
}