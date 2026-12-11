package com.dokanerhisab.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.api.CustomerLedgerDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.ErrorState
import kotlinx.coroutines.launch

@Composable
fun CustomerStatementScreen(nav: NavHostController) {
    val container = LocalApp.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val customerId = nav.currentBackStackEntry?.arguments?.getString("customerId")?.toLongOrNull()

    var data by remember { mutableStateOf<CustomerLedgerDto?>(null) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (customerId == null) return
        busy = true; error = null
        scope.launch {
            runCatching { container.dokaner.customerLedger(customerId) }
                .onSuccess { data = it; busy = false }
                .onFailure { error = it.message; busy = false }
        }
    }
    androidx.compose.runtime.LaunchedEffect(customerId) { load() }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTopBar(title = "গ্রাহক স্টেটমেন্ট", onBack = { nav.popBackStack() })
            if (busy) CircularProgressIndicator()
            else if (error != null) ErrorState(error ?: "ব্যর্থ", onRetry = { load() })
            else {
                val d = data ?: return@Column
                Text(d.customer.name, style = MaterialTheme.typography.titleLarge)
                d.customer.phone?.let { Text(it) }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("মোট বাকি", modifier = Modifier.weight(1f))
                    Text(Money.format(d.due, bnDigits = bnDigits), color = MaterialTheme.colorScheme.error)
                }
                HorizontalDivider()
                d.ledger.forEach { l ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(Dates.formatShort(l.entry_date), modifier = Modifier.padding(end = 6.dp))
                        Text((l.title ?: l.party_name ?: l.type ?: "-"), modifier = Modifier.weight(1f))
                        Text(Money.format(l.amount, bnDigits = bnDigits), color = if (l.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                    HorizontalDivider()
                }
                Button(onClick = {
                    val sb = StringBuilder()
                    sb.append("গ্রাহক স্টেটমেন্ট: ").append(d.customer.name).append('\n')
                    d.customer.phone?.let { sb.append(it).append('\n') }
                    sb.append("মোট বাকি: ").append(Money.formatPlain(d.due)).append('\n')
                    sb.append("---\n")
                    d.ledger.forEach { l ->
                        sb.append(l.entry_date).append("  ").append(l.title ?: l.party_name ?: l.type ?: "-").append("  ")
                        sb.append(Money.formatPlain(l.amount)).append('\n')
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                        putExtra(Intent.EXTRA_SUBJECT, d.customer.name + " স্টেটমেন্ট")
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "স্টেটমেন্ট শেয়ার")) }
                }, modifier = Modifier.fillMaxWidth()) { Text("শেয়ার করুন") }
                Button(onClick = { load() }, modifier = Modifier.fillMaxWidth()) { Text("রিফ্রেশ") }
            }
        }
    }
}