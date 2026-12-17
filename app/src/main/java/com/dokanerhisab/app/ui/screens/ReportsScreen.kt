package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.api.ExpenseReportRespDto
import com.dokanerhisab.app.data.api.PositionDto
import com.dokanerhisab.app.data.api.ProductReportRespDto
import com.dokanerhisab.app.data.api.StatementRespDto
import com.dokanerhisab.app.data.api.SummaryRespDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.LedgerAccount
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.Wallet
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.ErrorState
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()

    var tab by remember { mutableStateOf("summary") }
    var from by remember { mutableStateOf(Dates.monthStart(Dates.today())) }
    var to by remember { mutableStateOf(Dates.today()) }
    var group by remember { mutableStateOf("day") }
    var statementAccount by remember { mutableStateOf("cash") }
    var statementWallet by remember { mutableStateOf<String?>(null) }
    var cashDate by remember { mutableStateOf(Dates.today()) }

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var summary by remember { mutableStateOf<SummaryRespDto?>(null) }
    var products by remember { mutableStateOf<ProductReportRespDto?>(null) }
    var expenses by remember { mutableStateOf<ExpenseReportRespDto?>(null) }
    var statement by remember { mutableStateOf<StatementRespDto?>(null) }
    var position by remember { mutableStateOf<PositionDto?>(null) }

    fun load() {
        busy = true; error = null
        scope.launch {
            when (tab) {
                "summary" -> runCatching { container.dokaner.reportsSummary(from, to, group) }
                    .onSuccess { summary = it; products = null; expenses = null; statement = null; position = null; busy = false }
                    .onFailure { error = it.message; busy = false }
                "products" -> runCatching { container.dokaner.reportsProducts(from, to) }
                    .onSuccess { products = it; summary = null; expenses = null; statement = null; position = null; busy = false }
                    .onFailure { error = it.message; busy = false }
                "expenses" -> runCatching { container.dokaner.reportsExpenses(from, to) }
                    .onSuccess { expenses = it; summary = null; products = null; statement = null; position = null; busy = false }
                    .onFailure { error = it.message; busy = false }
                "statement" -> runCatching { container.dokaner.accountStatement(statementAccount, from, to, statementWallet) }
                    .onSuccess { statement = it; summary = null; products = null; expenses = null; position = null; busy = false }
                    .onFailure { error = it.message; busy = false }
                else -> runCatching { container.dokaner.position(cashDate) }
                    .onSuccess { position = it; summary = null; products = null; expenses = null; statement = null; busy = false }
                    .onFailure { error = it.message; busy = false }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "রিপোর্ট", onBack = { nav.popBackStack() })
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("summary" to "সারসংক্ষেপ", "products" to "পণ্য লাভ", "expenses" to "খরচ", "statement" to "বিবরণী", "cash" to "ক্যাশ").forEach { (k, l) ->
                    FilterChip(selected = tab == k, onClick = { tab = k }, label = { Text(l) })
                }
            }
            if (tab != "cash") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = from, onValueChange = { from = it }, modifier = Modifier.weight(1f), label = { Text("থেকে") }, singleLine = true)
                    OutlinedTextField(value = to, onValueChange = { to = it }, modifier = Modifier.weight(1f), label = { Text("পর্যন্ত") }, singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = false, onClick = { from = Dates.today(); to = Dates.today() }, label = { Text("আজ") })
                    FilterChip(selected = false, onClick = { from = Dates.weekStart(); to = Dates.today() }, label = { Text("সপ্তাহ") })
                    FilterChip(selected = false, onClick = { from = Dates.monthStart(Dates.today()); to = Dates.today() }, label = { Text("মাস") })
                    FilterChip(selected = false, onClick = { val r = Dates.lastMonthRange(); from = r.first; to = r.second }, label = { Text("গত মাস") })
                }
                if (tab == "summary") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("day" to "দিন", "week" to "সপ্তাহ", "month" to "মাস").forEach { (k, l) ->
                            FilterChip(selected = group == k, onClick = { group = k }, label = { Text(l) })
                        }
                    }
                }
                if (tab == "statement") {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cash", "digital", "bank", "home").forEach { k ->
                            FilterChip(
                                selected = statementAccount == k,
                                onClick = { statementAccount = k; if (k != "digital") statementWallet = null },
                                label = { Text(LedgerAccount.fromKey(k)?.labelBn ?: k) }
                            )
                        }
                    }
                    if (statementAccount == "digital") {
                        Text("ওয়ালেট", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf<Pair<String?, String>>(
                                null to "সব",
                                "telecom" to "সব টেলিকম",
                                "telecom_main" to "টেলিকম মেইন",
                                "telecom_drive" to "টেলিকম ড্রাইভ",
                                "telecom_legacy" to "টেলিকম (পুরোনো)",
                                "bkash" to "বিকাশ",
                                "teletalk" to "টেলিটক সিম",
                                "unassigned" to "আনঅ্যাসাইনড"
                            ).forEach { (k, l) ->
                                FilterChip(selected = statementWallet == k, onClick = { statementWallet = k }, label = { Text(l) })
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(value = cashDate, onValueChange = { cashDate = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)
            }
            androidx.compose.material3.Button(onClick = { load() }, modifier = Modifier.fillMaxWidth()) { Text("দেখুন") }

            if (busy) CircularProgressIndicator()
            else if (error != null) ErrorState(error ?: "ব্যর্থ", onRetry = { load() })
            else {
                when (tab) {
                    "summary" -> summary?.let { s ->
                        s.groups.forEach { g ->
                            ReportRow(g.period, g.product_sales + g.service_income + g.commission_income, g.expenses, g.net_profit, bnDigits)
                            HorizontalDivider()
                        }
                        ReportRow("মোট", s.totals.product_sales + s.totals.service_income + s.totals.commission_income, s.totals.expenses, s.totals.net_profit, bnDigits)
                    }
                    "products" -> products?.let { p ->
                        p.products.forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(r.name + (r.category?.let { " ($it)" } ?: ""), modifier = Modifier.weight(1f))
                                Text("×${r.qty}", modifier = Modifier.padding(horizontal = 6.dp))
                                Text(Money.format(r.profit, bnDigits = bnDigits), color = if (r.profit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                            HorizontalDivider()
                        }
                    }
                    "expenses" -> expenses?.let { e ->
                        e.categories.forEach { c ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(c.category, modifier = Modifier.weight(1f))
                                Text(Money.format(c.amount, bnDigits = bnDigits))
                            }
                            HorizontalDivider()
                        }
                    }
                    "statement" -> statement?.let { st ->
                        if (st.opening != 0L) Row(modifier = Modifier.fillMaxWidth()) {
                            Text("প্রারম্ভ", modifier = Modifier.weight(1f))
                            Text(Money.format(st.opening, bnDigits = bnDigits))
                        }
                        st.statement.forEach { l ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(Dates.formatShort(l.entry_date), modifier = Modifier.padding(end = 6.dp))
                                val walletLabel = if (statementAccount == "digital" && l.wallet != null) " • " + Wallet.label(l.wallet) else ""
                                Text((l.title ?: l.party_name ?: "") + (l.customer_name?.let { " • $it" } ?: "") + walletLabel, modifier = Modifier.weight(1f))
                                Text(Money.format(l.amount, bnDigits = bnDigits), color = if (l.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                            HorizontalDivider()
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("বর্তমান ব্যালেন্স", modifier = Modifier.weight(1f))
                            Text(Money.format(st.balance, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    else -> position?.let { p ->
                        Row(modifier = Modifier.fillMaxWidth()) { Text("ক্যাশ", modifier = Modifier.weight(1f)); Text(Money.format(p.cash, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("ব্যাংক", modifier = Modifier.weight(1f)); Text(Money.format(p.bank, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("বাসা/সিন্দুক", modifier = Modifier.weight(1f)); Text(Money.format(p.home, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("টেলিকম মেইন", modifier = Modifier.weight(1f)); Text(Money.format(p.telecom_main, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("টেলিকম ড্রাইভ", modifier = Modifier.weight(1f)); Text(Money.format(p.telecom_drive, bnDigits = bnDigits)) }
                        if (p.telecom_legacy != 0L) Row(modifier = Modifier.fillMaxWidth()) { Text("পুরোনো টেলিকম", modifier = Modifier.weight(1f)); Text(Money.format(p.telecom_legacy, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("বিকাশ", modifier = Modifier.weight(1f)); Text(Money.format(p.bkash, bnDigits = bnDigits)) }
                        Row(modifier = Modifier.fillMaxWidth()) { Text("টেলিটক সিম", modifier = Modifier.weight(1f)); Text(Money.format(p.teletalk, bnDigits = bnDigits)) }
                        if (p.unassigned != 0L) Row(modifier = Modifier.fillMaxWidth()) { Text("আনঅ্যাসাইনড", modifier = Modifier.weight(1f)); Text(Money.format(p.unassigned, bnDigits = bnDigits)) }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth()) { Text("মোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f)); Text(Money.format(p.total, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRow(period: String, sales: Long, expenses: Long, net: Long, bnDigits: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(period, modifier = Modifier.weight(1f))
        Text("বিক্রি " + Money.format(sales, bnDigits = bnDigits), modifier = Modifier.padding(horizontal = 4.dp))
        Text("খরচ " + Money.format(expenses, bnDigits = bnDigits), modifier = Modifier.padding(horizontal = 4.dp))
        Text(Money.format(net, bnDigits = bnDigits), color = if (net >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
    }
}