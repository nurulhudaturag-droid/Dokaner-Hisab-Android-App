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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.Combobox
import com.dokanerhisab.app.ui.components.ComboItem
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.PaymentSplit
import com.dokanerhisab.app.ui.components.PaymentValue
import com.dokanerhisab.app.ui.components.SplitMode
import com.dokanerhisab.app.ui.components.AppTopBar
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private data class SaleLine(val productId: Long, val name: String, val qty: Long, val unitPrice: Long, val stock: Long)

@Composable
fun SaleScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var mode by remember { mutableStateOf("product") }
    var date by remember { mutableStateOf(Dates.today()) }

    var customers by remember {
        mutableStateOf(DataCache.get<List<com.dokanerhisab.app.data.api.CustomerDto>>("sale:customers") ?: emptyList())
    }
    var products by remember {
        mutableStateOf(DataCache.get<List<com.dokanerhisab.app.data.api.ProductDto>>("sale:products") ?: emptyList())
    }
    var frequent by remember {
        mutableStateOf(DataCache.get<List<com.dokanerhisab.app.data.api.TopItemDto>>("sale:top") ?: emptyList())
    }

    var customerId by remember { mutableStateOf<Long?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }

    var lines by remember { mutableStateOf(listOf<SaleLine>()) }
    var serviceTitle by remember { mutableStateOf("") }
    var serviceAmount by remember { mutableStateOf<Long?>(null) }
    var rechargeWallet by remember { mutableStateOf("telecom") }
    var rechargeTitle by remember { mutableStateOf("মোবাইল রিচার্জ") }
    var rechargeAmount by remember { mutableStateOf<Long?>(null) }
    var rechargeCost by remember { mutableStateOf<Long?>(0) }
    var commissionPct by remember { mutableStateOf("") }

    var discount by remember { mutableStateOf<Long?>(null) }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var note by remember { mutableStateOf("") }

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(refreshTick) {
        fun cache() = container.cache
        launch {
            when (val r = CacheIO.load(cache(), container.api.json, "sale:customers") {
                container.dokaner.customers(null)
            }) {
                is CacheIO.LoadResult.Value -> customers = r.data
                is CacheIO.LoadResult.Error -> Unit
            }
        }
        launch {
            when (val r = CacheIO.load(cache(), container.api.json, "sale:products") {
                container.dokaner.products(q = null, kind = "normal")
            }) {
                is CacheIO.LoadResult.Value -> products = r.data
                is CacheIO.LoadResult.Error -> Unit
            }
        }
        launch {
            when (val r = CacheIO.load(cache(), container.api.json, "sale:top") {
                container.dokaner.topSales("sale_product", 8)
            }) {
                is CacheIO.LoadResult.Value -> frequent = r.data
                is CacheIO.LoadResult.Error -> Unit
            }
        }
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.SALE) {
            rootVm.pendingEdit.value = null
            editId = pending.second
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e ->
                    date = e.entry_date
                    discount = e.discount
                    note = e.note ?: ""
                    customerId = e.customer_id
                    customerName = e.customer_name ?: ""
                    mode = when (e.type) {
                        "sale_service" -> "service"
                        "sale_recharge" -> "recharge"
                        else -> "product"
                    }
                    if (mode == "product") {
                        lines = e.lines.map { SaleLine(it.product_id ?: 0, it.product_name ?: "", it.qty, it.unit_price, 0) }
                    } else if (mode == "service") {
                        serviceTitle = e.title ?: ""
                        serviceAmount = e.lines.firstOrNull()?.unit_price
                    }
                }
            }
        }
    }

    val gross = when (mode) {
        "product" -> lines.sumOf { it.qty * it.unitPrice }
        "service" -> serviceAmount ?: 0
        else -> rechargeAmount ?: 0
    }
    val total = (gross - (discount ?: 0)).coerceAtLeast(0)

    fun buildPayload(force: Boolean): String {
        val pay = if (payment.cash == 0L && payment.digital == 0L && payment.due == 0L && total > 0)
            PaymentValue(cash = total) else payment
        val payJson = buildJsonObject {
            put("cash", pay.cash); put("digital", pay.digital); put("due", pay.due)
            put("wallet", if (pay.digital > 0) pay.wallet else null)
        }
        fun kotlinx.serialization.json.JsonObjectBuilder.customerFields() {
            if (customerId != null) put("customer_id", customerId!!)
            if (customerId == null && customerName.isNotBlank()) {
                put("customer_name", customerName)
                if (customerPhone.isNotBlank()) put("customer_phone", customerPhone)
            }
        }
        return when (mode) {
            "product" -> buildJsonObject {
                put("type", "sale_product")
                put("entry_date", date)
                customerFields()
                put("lines", kotlinx.serialization.json.JsonArray(lines.map { l ->
                    buildJsonObject { put("product_id", l.productId); put("qty", l.qty); put("unit_price", l.unitPrice) }
                }))
                put("discount", discount ?: 0)
                put("payment", payJson)
                if (note.isNotBlank()) put("note", note)
                if (force) put("force", true)
            }.toString()
            "service" -> buildJsonObject {
                put("type", "sale_service")
                put("entry_date", date)
                customerFields()
                put("title", serviceTitle)
                put("amount", serviceAmount ?: 0)
                put("discount", discount ?: 0)
                put("payment", payJson)
                if (note.isNotBlank()) put("note", note)
                if (force) put("force", true)
            }.toString()
            else -> buildJsonObject {
                put("type", "sale_recharge")
                put("entry_date", date)
                customerFields()
                put("title", rechargeTitle)
                put("amount", rechargeAmount ?: 0)
                put("cost", rechargeCost ?: 0)
                commissionPct.toDoubleOrNull()?.let { put("commission_pct", it) }
                put("wallet", rechargeWallet)
                put("payment", payJson)
                if (note.isNotBlank()) put("note", note)
                if (force) put("force", true)
            }.toString()
        }
    }

    fun resetForm() {
        lines = listOf(); serviceTitle = ""; serviceAmount = null
        rechargeAmount = null; rechargeCost = 0; commissionPct = ""
        discount = null; payment = PaymentValue(); note = ""
        customerId = null; customerName = ""; customerPhone = ""
        editId = null
    }

    fun doSave(force: Boolean) {
        busy = true; error = null
        scope.launch {
            val payload = buildPayload(force)
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> {
                    busy = false
                    message = "সংরক্ষিত হয়েছে"
                    if (editId != null) nav.popBackStack() else resetForm()
                }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়" }
                is EntrySave.Result.Fail -> {
                    busy = false
                    if (r.code == "NEGATIVE_BALANCE") showForce = true else error = r.message
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "বিক্রি / সার্ভিস", onBack = { if (nav.previousBackStackEntry != null) nav.popBackStack() })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("product" to "পণ্য", "service" to "সার্ভিস", "recharge" to "রিচার্জ").forEach { (k, label) ->
                    FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(label) })
                }
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)

            // customer
            val custItems = customers.map { c ->
                ComboItem(label = c.name, meta = (c.phone ?: "") + if (c.due > 0) " • বাকি " + Money.format(c.due, bnDigits = bnDigits) else "", payload = c.id)
            }
            Combobox(
                items = custItems,
                onPick = { item -> customerId = item.payload as? Long; customerName = item.label; customerPhone = customers.firstOrNull { it.id == customerId }?.phone ?: "" },
                allowNew = true,
                onNew = { text -> customerId = null; customerName = text; customerPhone = "" },
                label = "গ্রাহক (ঐচ্ছিক)",
                placeholder = "নাম খুঁজুন বা লিখুন",
                initialText = if (customerId != null) customerName else customerName
            )
            if (customerId == null && customerName.isNotBlank()) {
                OutlinedTextField(value = customerPhone, onValueChange = { customerPhone = it }, modifier = Modifier.fillMaxWidth(), label = { Text("মোবাইল (ঐচ্ছিক)") }, singleLine = true)
            }

            when (mode) {
                "product" -> {
                    val prodItems = products.filter { it.active == 1 }.map { p ->
                        ComboItem(label = p.name, meta = "স্টক: ${p.stock_qty} | দাম: " + Money.format(p.sell_price, bnDigits = bnDigits), payload = p.id)
                    }
                    Combobox(
                        items = prodItems,
                        onPick = { item ->
                            val p = products.firstOrNull { it.id == (item.payload as? Long) }
                            if (p != null && lines.none { it.productId == p.id }) {
                                lines = lines + SaleLine(p.id, p.name, 1, p.sell_price, p.stock_qty)
                            }
                        },
                        label = "পণ্য যোগ করুন",
                        placeholder = "পণ্যের নাম"
                    )
                    if (frequent.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            frequent.forEach { f ->
                                val p = products.firstOrNull { it.id == f.product_id }
                                if (p != null) {
                                    FilterChip(selected = false, onClick = { if (lines.none { it.productId == p.id }) lines = lines + SaleLine(p.id, p.name, 1, p.sell_price, p.stock_qty) }, label = { Text(f.label) })
                                }
                            }
                        }
                    }
                    lines.forEachIndexed { idx, l ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(l.name + "  (স্টক: ${l.stock})", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = l.qty.toString(),
                                        onValueChange = { v ->
                                            val q = v.toLongOrNull() ?: 1
                                            lines = lines.toMutableList().also { it[idx] = l.copy(qty = q.coerceIn(1, 100000)) }
                                        },
                                        modifier = Modifier.weight(1f), label = { Text("পরিমাণ") }, singleLine = true,
                                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                    MoneyInput(l.unitPrice, { v -> lines = lines.toMutableList().also { it[idx] = l.copy(unitPrice = v ?: 0) } }, Modifier.weight(1f), "দর")
                                }
                                Text("মোট: " + Money.format(l.qty * l.unitPrice, bnDigits = bnDigits))
                                TextButton(onClick = { lines = lines.toMutableList().also { it.removeAt(idx) } }) { Text("সরান") }
                            }
                        }
                    }
                }
                "service" -> {
                    OutlinedTextField(value = serviceTitle, onValueChange = { serviceTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("সার্ভিসের নাম") }, singleLine = true)
                    MoneyInput(serviceAmount, { serviceAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ (টাকা)")
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.dokanerhisab.app.domain.Wallet.selectable.forEach { w ->
                            FilterChip(selected = rechargeWallet == w.key, onClick = { rechargeWallet = w.key }, label = { Text(w.labelBn) })
                        }
                    }
                    OutlinedTextField(value = rechargeTitle, onValueChange = { rechargeTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("সার্ভিসের নাম") }, singleLine = true)
                    MoneyInput(rechargeAmount, { rechargeAmount = it }, Modifier.fillMaxWidth(), "গ্রাহক থেকে নিলাম")
                    MoneyInput(rechargeCost, { rechargeCost = it }, Modifier.fillMaxWidth(), "ওয়ালেট থেকে কাটা (খরচ)")
                    OutlinedTextField(value = commissionPct, onValueChange = { commissionPct = it }, modifier = Modifier.fillMaxWidth(), label = { Text("কমিশন % (ঐচ্ছিক)") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            }

            MoneyInput(discount, { discount = it }, Modifier.fillMaxWidth(), "ডিসকাউন্ট")
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("মোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(Money.format(total, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium)
            }
            PaymentSplit(total, payment, SplitMode.Sale, { payment = it }, bnDigits)
            OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                val valid = when (mode) {
                    "product" -> lines.isNotEmpty() && total > 0
                    "service" -> serviceTitle.isNotBlank() && (serviceAmount ?: 0) > 0
                    else -> (rechargeAmount ?: 0) > 0 && (rechargeCost ?: 0) <= (rechargeAmount ?: 0)
                }
                if (!valid) { error = "তথ্য সম্পূর্ণ করুন"; return@LoadingButton }
                if (payment.due > 0 && customerId == null && customerName.isBlank()) { error = "বাকি রাখলে গ্রাহক নির্বাচন করুন"; return@LoadingButton }
                doSave(false)
            })
        }
    }

    if (showForce) {
        AlertDialog(
            onDismissRequest = { showForce = false },
            title = { Text("ব্যালেন্স মাইনাস হবে") },
            text = { Text("এই এন্ট্রিতে ব্যালেন্স ঋণাত্মক হয়ে যাবে। তবুও সংরক্ষণ করবেন?") },
            confirmButton = { TextButton(onClick = { showForce = false; doSave(true) }) { Text("হ্যাঁ, সংরক্ষণ") } },
            dismissButton = { TextButton(onClick = { showForce = false }) { Text("বাতিল") } }
        )
    }
}