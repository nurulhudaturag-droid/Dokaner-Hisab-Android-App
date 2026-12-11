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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.InvoiceDto
import com.dokanerhisab.app.data.api.ProductDto
import com.dokanerhisab.app.data.api.SupplierDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.Operator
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private data class PurchaseLine(
    val productId: Long?,
    val isNew: Boolean,
    val name: String,
    val category: String,
    val sellPrice: Long,
    val kind: String,
    val operator: String?,
    val denomination: Long?,
    val qty: Long,
    val unitCost: Long
)

@Composable
fun PurchaseScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var tab by remember { mutableStateOf("normal") }
    var date by remember { mutableStateOf(Dates.today()) }
    var suppliers by remember {
        mutableStateOf(DataCache.get<List<SupplierDto>>("purchase:suppliers") ?: emptyList())
    }
    var products by remember {
        mutableStateOf(DataCache.get<List<ProductDto>>("purchase:products") ?: emptyList())
    }
    var invoices by remember { mutableStateOf(emptyList<InvoiceDto>()) }

    var supplierId by remember { mutableStateOf<Long?>(null) }
    var supplierName by remember { mutableStateOf("") }
    var invoiceId by remember { mutableStateOf<Long?>(null) }

    var lines by remember { mutableStateOf(listOf<PurchaseLine>()) }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var note by remember { mutableStateOf("") }

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(refreshTick) {
        launch {
            when (val r = CacheIO.load(container.cache, container.api.json, "purchase:suppliers") {
                container.dokaner.suppliers(null)
            }) {
                is CacheIO.LoadResult.Value -> suppliers = r.data
                is CacheIO.LoadResult.Error -> Unit
            }
        }
        launch {
            when (val r = CacheIO.load(container.cache, container.api.json, "purchase:products") {
                container.dokaner.products(q = null, kind = "normal")
            }) {
                is CacheIO.LoadResult.Value -> products = r.data
                is CacheIO.LoadResult.Error -> Unit
            }
        }
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.PURCHASE) {
            rootVm.pendingEdit.value = null
            editId = pending.second
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e ->
                    date = e.entry_date; note = e.note ?: ""
                    supplierId = e.supplier_id; supplierName = e.supplier_name ?: ""
                    invoiceId = e.invoice_id
                    lines = e.lines.map { l ->
                        val p = products.firstOrNull { it.id == l.product_id }
                        PurchaseLine(l.product_id, p == null, p?.name ?: (l.description ?: ""), p?.category ?: "", p?.sell_price ?: 0, p?.kind ?: "normal", p?.operator, p?.denomination, l.qty, l.unit_cost)
                    }
                }
            }
        }
    }

    LaunchedEffect(supplierId) {
        if (supplierId != null) runCatching { container.dokaner.supplierInvoices(supplierId!!) }.onSuccess { invoices = it }
        else invoices = emptyList()
    }

    val total = lines.sumOf { it.qty * it.unitCost }

    fun doSave(force: Boolean) {
        busy = true; error = null
        scope.launch {
            val pay = if (payment.cash == 0L && payment.digital == 0L && payment.capital == 0L && total > 0) PaymentValue(cash = total) else payment
            val payload = buildJsonObject {
                put("type", "purchase")
                put("entry_date", date)
                if (supplierId != null) put("supplier_id", supplierId!!)
                if (supplierId == null && supplierName.isNotBlank()) put("supplier_name", supplierName)
                if (invoiceId != null) put("invoice_id", invoiceId!!)
                put("lines", JsonArray(lines.map { l ->
                    buildJsonObject {
                        if (l.isNew) {
                            put("new_product", buildJsonObject {
                                put("name", l.name)
                                if (l.category.isNotBlank()) put("category", l.category)
                                put("sell_price", l.sellPrice)
                                put("min_stock", 0)
                                put("kind", l.kind)
                                if (l.kind == "minute_card") {
                                    l.operator?.let { put("operator", it) }
                                    l.denomination?.let { put("denomination", it) }
                                }
                            })
                        } else {
                            put("product_id", l.productId!!)
                        }
                        put("qty", l.qty)
                        put("unit_cost", l.unitCost)
                    }
                }))
                put("payment", buildJsonObject {
                    put("cash", pay.cash); put("digital", pay.digital); put("capital", pay.capital)
                    put("wallet", if (pay.digital > 0) pay.wallet else null)
                })
                if (note.isNotBlank()) put("note", note)
                if (force) put("force", true)
            }.toString()
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> { busy = false; message = "সংরক্ষিত"; if (editId != null) nav.popBackStack() else { lines = listOf(); payment = PaymentValue(); note = "" } }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়" }
                is EntrySave.Result.Fail -> { busy = false; if (r.code == "NEGATIVE_BALANCE") showForce = true else error = r.message }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "ক্রয় / স্টক", onBack = { nav.popBackStack() })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = tab == "normal", onClick = { tab = "normal" }, label = { Text("সাধারণ পণ্য") })
                FilterChip(selected = tab == "card", onClick = { tab = "card" }, label = { Text("মিনিট কার্ড") })
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)
            Combobox(
                items = suppliers.map { ComboItem(it.name, it.phone, it.id) },
                onPick = { supplierId = it.payload as? Long; supplierName = it.label },
                allowNew = true,
                onNew = { supplierId = null; supplierName = it },
                label = "সরবরাহকারী (ঐচ্ছিক)",
                placeholder = "নাম খুঁজুন বা লিখুন"
            )
            if (invoices.isNotEmpty()) {
                Combobox(
                    items = invoices.map { ComboItem(it.invoice_no ?: "ইনভয়েস #${it.id}", it.invoice_date, it.id) },
                    onPick = { invoiceId = it.payload as? Long },
                    label = "ইনভয়েস (ঐচ্ছিক)"
                )
            }

            if (tab == "normal") {
                Combobox(
                    items = products.filter { it.active == 1 }.map { ComboItem(it.name, "স্টক: ${it.stock_qty}", it.id) },
                    onPick = { item ->
                        val p = products.firstOrNull { it.id == (item.payload as? Long) }
                        if (p != null && lines.none { it.productId == p.id }) {
                            lines = lines + PurchaseLine(p.id, false, p.name, p.category ?: "", p.sell_price, "normal", null, null, 1, 0)
                        }
                    },
                    label = "পণ্য খুঁজে যোগ করুন"
                )
                TextButton(onClick = { lines = lines + PurchaseLine(null, true, "", "", 0, "normal", null, null, 1, 0) }) { Text("+ নতুন পণ্য লাইন") }
            } else {
                TextButton(onClick = { lines = lines + PurchaseLine(null, true, "", "মিনিট কার্ড", 0, "minute_card", "grameenphone", 5000, 1, 0) }) { Text("+ নতুন কার্ড লাইন") }
            }

            lines.forEachIndexed { idx, l ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (l.isNew) {
                            if (tab == "card") {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Operator.entries.forEach { op ->
                                        FilterChip(selected = l.operator == op.key, onClick = { lines = lines.toMutableList().also { it[idx] = l.copy(operator = op.key) } }, label = { Text(op.labelBn) })
                                    }
                                }
                                MoneyInput(l.denomination, { v -> lines = lines.toMutableList().also { it[idx] = l.copy(denomination = v) } }, Modifier.fillMaxWidth(), "কার্ড মূল্য (৳)")
                                OutlinedTextField(
                                    value = l.name, onValueChange = { v -> lines = lines.toMutableList().also { it[idx] = l.copy(name = v) } },
                                    modifier = Modifier.fillMaxWidth(), label = { Text("কার্ডের নাম") }, singleLine = true
                                )
                            } else {
                                OutlinedTextField(value = l.name, onValueChange = { v -> lines = lines.toMutableList().also { it[idx] = l.copy(name = v) } }, modifier = Modifier.fillMaxWidth(), label = { Text("পণ্যের নাম") }, singleLine = true)
                                OutlinedTextField(value = l.category, onValueChange = { v -> lines = lines.toMutableList().also { it[idx] = l.copy(category = v) } }, modifier = Modifier.fillMaxWidth(), label = { Text("ক্যাটাগরি") }, singleLine = true)
                                MoneyInput(l.sellPrice, { v -> lines = lines.toMutableList().also { it[idx] = l.copy(sellPrice = v ?: 0) } }, Modifier.fillMaxWidth(), "বিক্রয় দাম")
                            }
                        } else {
                            Text(l.name, style = MaterialTheme.typography.labelLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = l.qty.toString(),
                                onValueChange = { v -> val q = v.toLongOrNull() ?: 1; lines = lines.toMutableList().also { it[idx] = l.copy(qty = q.coerceIn(1, 100000)) } },
                                modifier = Modifier.weight(1f), label = { Text("পরিমাণ") }, singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            MoneyInput(l.unitCost, { v -> lines = lines.toMutableList().also { it[idx] = l.copy(unitCost = v ?: 0) } }, Modifier.weight(1f), "ক্রয় দর (একক)")
                        }
                        Text("মোট: " + Money.format(l.qty * l.unitCost, bnDigits = bnDigits))
                        if (lines.size > 1) TextButton(onClick = { lines = lines.toMutableList().also { it.removeAt(idx) } }) { Text("সরান") }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("মোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(Money.format(total, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium)
            }
            PaymentSplit(total, payment, SplitMode.Expense, { payment = it }, bnDigits)
            OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                if (lines.isEmpty() || total <= 0) { error = "অন্তত একটি লাইন ও পরিমাণ দিন"; return@LoadingButton }
                if (lines.any { it.isNew && it.name.isBlank() }) { error = "নতুন পণ্যের নাম দিন"; return@LoadingButton }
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