package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.api.DashboardDto
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.SecretAmount
import com.dokanerhisab.app.ui.components.SectionCard
import com.dokanerhisab.app.ui.RootViewModel
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    var data by remember { mutableStateOf<DashboardDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true
        error = null
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, "dashboard") {
                container.dokaner.dashboard()
            }) {
                is CacheIO.LoadResult.Value -> { data = r.data; loading = false }
                is CacheIO.LoadResult.FromCache -> { data = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("ড্যাশবোর্ড", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = { load() }) { Icon(Icons.Default.Refresh, contentDescription = "রিফ্রেশ") }
            }

            val d = data
            if (loading && d == null) {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            } else if (error != null && d == null) {
                ErrorState(error ?: "লোড ব্যর্থ", onRetry = { load() })
            } else if (d != null) {
                BalanceCard(d, privacy, bnDigits)
                PeriodRow("আজ", d.periods.today, privacy, bnDigits)
                PeriodRow("এই সপ্তাহ", d.periods.week, privacy, bnDigits)
                PeriodRow("এই মাস", d.periods.month, privacy, bnDigits)

                SectionCard("বাকি (পাওনা)") {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("মোট বাকি:", modifier = Modifier.weight(1f))
                        SecretAmount(d.dues.total, privacy, bnDigits)
                    }
                    d.dues.top.forEach { t ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(t.name, modifier = Modifier.weight(1f))
                            SecretAmount(t.due, privacy, bnDigits)
                        }
                    }
                    TextButton(onClick = { nav.navigate(R.DUES) }) { Text("সব বাকি দেখুন") }
                }

                SectionCard("স্টক") {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("স্টক মূল্য:", modifier = Modifier.weight(1f))
                        SecretAmount(d.stock.value, privacy, bnDigits)
                    }
                    d.stock.low.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(p.name, modifier = Modifier.weight(1f))
                            Text(
                                "স্টক: " + p.stock_qty.toString(),
                                color = if (p.stock_qty <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (d.charts.daily.isNotEmpty()) {
                    SectionCard("গত কয়েকদিন") {
                        d.charts.daily.takeLast(7).forEach { day ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(com.dokanerhisab.app.domain.Dates.formatShort(day.date), modifier = Modifier.weight(1f))
                                Text("বিক্রি " + Money.format(day.income, bnDigits = bnDigits), modifier = Modifier.weight(1f))
                                Text("খরচ " + Money.format(day.expense, bnDigits = bnDigits), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                OutlinedButton(onClick = { nav.navigate(R.ENTRIES) }, modifier = Modifier.fillMaxWidth()) {
                    Text("সব এন্ট্রি দেখুন")
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(d: DashboardDto, privacy: Boolean, bnDigits: Boolean) {
    SectionCard("ব্যালেন্স") {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("ক্যাশ", modifier = Modifier.weight(1f)); SecretAmount(d.balances.cash, privacy, bnDigits)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("ডিজিটাল", modifier = Modifier.weight(1f)); SecretAmount(d.balances.digital, privacy, bnDigits)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("ব্যাংক", modifier = Modifier.weight(1f)); SecretAmount(d.balances.bank, privacy, bnDigits)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("বাসা/সিন্দুক", modifier = Modifier.weight(1f)); SecretAmount(d.balances.home, privacy, bnDigits)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("মোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            SecretAmount(d.balances.total, privacy, bnDigits)
        }
    }
}

@Composable
private fun PeriodRow(label: String, p: com.dokanerhisab.app.data.api.PeriodDto, privacy: Boolean, bnDigits: Boolean) {
    SectionCard(label) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("নেট লাভ", modifier = Modifier.weight(1f))
            Text(
                Money.format(p.net_profit, bnDigits = bnDigits),
                color = if (p.net_profit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("বিক্রি", modifier = Modifier.weight(1f))
            SecretAmount(p.product_sales + p.service_income + p.recharge_sales, privacy, bnDigits)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("খরচ", modifier = Modifier.weight(1f))
            SecretAmount(p.expenses, privacy, bnDigits)
        }
    }
}

