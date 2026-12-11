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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.CustomerDto
import com.dokanerhisab.app.data.api.DuesDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.PaymentSplit
import com.dokanerhisab.app.ui.components.PaymentValue
import com.dokanerhisab.app.ui.components.SplitMode
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val DUES_KEY = "dues"

@Composable
fun DuesScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    val initial = remember { DataCache.get<DuesDto>(DUES_KEY) }
    var customers by remember { mutableStateOf(initial?.customers ?: emptyList()) }
    var total by remember { mutableStateOf(initial?.total ?: 0L) }
    var loading by remember { mutableStateOf(initial == null) }
    var error by remember { mutableStateOf<String?>(null) }

    var selected by remember { mutableStateOf<CustomerDto?>(null) }
    var amount by remember { mutableStateOf<Long?>(null) }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var busy by remember { mutableStateOf(false) }
    var modalError by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (customers.isEmpty()) loading = true
        error = null
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, DUES_KEY) {
                container.dokaner.dues()
            }) {
                is CacheIO.LoadResult.Value -> {
                    customers = r.data.customers; total = r.data.total; loading = false
                }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(refreshTick) { load() }

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("বাকি", style = MaterialTheme.typography.headlineSmall)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("মোট বাকি", modifier = Modifier.weight(1f))
                        Text(Money.format(total, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (loading) item { CircularProgressIndicator() }
            else if (error != null && customers.isEmpty()) item { ErrorState(error ?: "ব্যর্থ", onRetry = { load() }) }
            else {
                items(customers, key = { it.id }) { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                                c.phone?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                            Text(Money.format(c.due, bnDigits = bnDigits), color = MaterialTheme.colorScheme.error)
                            OutlinedButton(onClick = { selected = c; amount = c.due; payment = PaymentValue(cash = c.due) }) { Text("আদায়") }
                        }
                    }
                }
                if (customers.isEmpty()) {
                    item { Text("কেউ বাকি নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }

    val cust = selected
    if (cust != null) {
        val maxDue = cust.due
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(cust.name + " — আদায়") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("সর্বোচ্চ আদায়: " + Money.format(maxDue, bnDigits = bnDigits))
                    MoneyInput(amount, { v -> amount = v; payment = payment.copy(cash = v ?: 0) }, Modifier.fillMaxWidth(), "আদায় পরিমাণ")
                    PaymentSplit(amount ?: 0, payment, SplitMode.Plain, { payment = it }, bnDigits)
                    modalError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val amt = amount ?: 0
                    if (amt <= 0) { modalError = "পরিমাণ দিন"; return@TextButton }
                    if (amt > maxDue) { modalError = "বাকির চেয়ে বেশি আদায় যাবে না"; return@TextButton }
                    val pay = if (payment.cash == 0L && payment.digital == 0L) PaymentValue(cash = amt) else payment
                    if (pay.cash + pay.digital != amt) { modalError = "ক্যাশ+ডিজিটাল = আদায় হতে হবে"; return@TextButton }
                    busy = true; modalError = null
                    scope.launch {
                        val payload = buildJsonObject {
                            put("type", "due_collection")
                            put("entry_date", Dates.today())
                            put("customer_id", cust.id)
                            put("amount", amt)
                            put("payment", buildJsonObject {
                                put("cash", pay.cash); put("digital", pay.digital)
                                put("wallet", if (pay.digital > 0) pay.wallet else null)
                            })
                        }.toString()
                        when (val r = EntrySave.save(container.api, container.queue, payload, null, false)) {
                            is EntrySave.Result.Ok -> { busy = false; selected = null; load() }
                            is EntrySave.Result.Queued -> { busy = false; selected = null; load() }
                            is EntrySave.Result.Fail -> { busy = false; modalError = r.message }
                        }
                    }
                }) { Text(if (busy) "সংরক্ষণ…" else "আদায় সংরক্ষণ") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { selected = null }) { Text("বাতিল") } }
        )
    }
}