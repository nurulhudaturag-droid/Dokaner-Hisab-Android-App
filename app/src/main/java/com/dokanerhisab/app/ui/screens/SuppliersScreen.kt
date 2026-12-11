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
import com.dokanerhisab.app.data.api.InvoiceDto
import com.dokanerhisab.app.data.api.SupplierDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.ProductImageField
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SuppliersScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var q by rememberSaveable { mutableStateOf("") }
    var items by remember { mutableStateOf(DataCache.get<List<SupplierDto>>("suppliers:") ?: emptyList()) }
    var loading by remember { mutableStateOf(items.isEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SupplierDto?>(null) }
    var fName by remember { mutableStateOf("") }
    var fPhone by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    var invoicesFor by remember { mutableStateOf<SupplierDto?>(null) }
    var invoices by remember { mutableStateOf(emptyList<InvoiceDto>()) }
    var showInvForm by remember { mutableStateOf(false) }
    var invEditing by remember { mutableStateOf<InvoiceDto?>(null) }
    var invNo by remember { mutableStateOf("") }
    var invDate by remember { mutableStateOf(Dates.today()) }
    var invImage by remember { mutableStateOf<String?>(null) }
    var invError by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (items.isEmpty()) loading = true
        error = null
        val key = "suppliers:" + q.trim()
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, key) {
                container.dokaner.suppliers(q.ifBlank { null })
            }) {
                is CacheIO.LoadResult.Value -> { items = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    fun loadInvoices(s: SupplierDto) {
        invoicesFor = s
        scope.launch { runCatching { container.dokaner.supplierInvoices(s.id) }.onSuccess { invoices = it } }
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
                    Text("সরবরাহকারী", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { editing = null; fName = ""; fPhone = ""; formError = null; showForm = true }) { Text("+ নতুন") }
                }
            }
            item {
                OutlinedTextField(value = q, onValueChange = { q = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নাম বা মোবাইল") }, singleLine = true)
            }
            if (loading) item { CircularProgressIndicator() }
            else if (error != null && items.isEmpty()) item { ErrorState(error ?: "ব্যর্থ", onRetry = { load() }) }
            else {
                items(items, key = { it.id }) { s ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.name, style = MaterialTheme.typography.bodyLarge)
                                Text("${s.purchase_count} ক্রয় • ${s.invoice_count} ইনভয়েস", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { loadInvoices(s) }) { Text("ইনভয়েস") }
                            TextButton(onClick = { editing = s; fName = s.name; fPhone = s.phone ?: ""; formError = null; showForm = true }) { Text("এডিট") }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "নতুন সরবরাহকারী" else "সরবরাহকারী এডিট") },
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
                            if (editing == null) container.dokaner.createSupplier(fName, fPhone.ifBlank { null })
                            else container.dokaner.updateSupplier(editing!!.id, fName, fPhone.ifBlank { null })
                        }.onSuccess {
                            busy = false; showForm = false
                            DataCache.invalidate("suppliers")
                            load()
                        }
                            .onFailure { busy = false; formError = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("বাতিল") } }
        )
    }

    val inf = invoicesFor
    if (inf != null) {
        AlertDialog(
            onDismissRequest = { invoicesFor = null },
            title = { Text(inf.name + " — ইনভয়েস") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { invEditing = null; invNo = ""; invDate = Dates.today(); invImage = null; invError = null; showInvForm = true }) { Text("+ ইনভয়েস যোগ") }
                    invoices.forEach { iv ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(iv.invoice_no ?: "ইনভয়েস #${iv.id}", style = MaterialTheme.typography.bodyLarge)
                                    Text(Dates.formatBn(iv.invoice_date) + " • ${iv.entry_count} ক্রয়", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { invEditing = iv; invNo = iv.invoice_no ?: ""; invDate = iv.invoice_date; invImage = iv.image_data_url; invError = null; showInvForm = true }) { Text("এডিট") }
                                TextButton(onClick = {
                                    scope.launch {
                                        runCatching { container.dokaner.deleteInvoice(iv.id) }
                                            .onSuccess { invoices = invoices.filter { it.id != iv.id } }
                                            .onFailure { invError = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                                    }
                                }) { Text("মুছুন", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    invError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = { invoicesFor = null }) { Text("বন্ধ") } }
        )
    }

    if (showInvForm) {
        AlertDialog(
            onDismissRequest = { showInvForm = false },
            title = { Text(if (invEditing == null) "ইনভয়েস যোগ" else "ইনভয়েস এডিট") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = invNo, onValueChange = { invNo = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ইনভয়েস নম্বর (ঐচ্ছিক)") }, singleLine = true)
                    OutlinedTextField(value = invDate, onValueChange = { invDate = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ইনভয়েসের তারিখ") }, singleLine = true)
                    ProductImageField(invImage, { invImage = it }, label = "ইনভয়েসের ছবি (ঐচ্ছিক)")
                    invError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                    val sup = invoicesFor ?: return@LoadingButton
                    busy = true; invError = null
                    scope.launch {
                        runCatching {
                            if (invEditing == null) container.dokaner.createInvoice(sup.id, invNo.ifBlank { null }, invDate, invImage)
                            else container.dokaner.updateInvoice(invEditing!!.id, invNo.ifBlank { null }, invDate, invImage)
                        }.onSuccess {
                            busy = false; showInvForm = false
                            invoices = container.dokaner.supplierInvoices(sup.id)
                        }.onFailure { busy = false; invError = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showInvForm = false }) { Text("বাতিল") } }
        )
    }
}