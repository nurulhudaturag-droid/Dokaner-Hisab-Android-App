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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.api.EntryDto
import com.dokanerhisab.app.data.api.SettingsDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.EntryType
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.SecretAmount
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun ReceiptScreen(nav: NavHostController) {
    val container = LocalApp.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val id = nav.currentBackStackEntry?.arguments?.getString("id")?.toLongOrNull()

    var entry by remember { mutableStateOf<EntryDto?>(null) }
    var settings by remember { mutableStateOf<SettingsDto?>(null) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (id == null) return
        busy = true; error = null
        scope.launch {
            runCatching {
                val e = container.dokaner.entryDetail(id)
                val s = runCatching { container.dokaner.settings() }.getOrNull()
                Pair(e, s)
            }
                .onSuccess { entry = it.first; settings = it.second; busy = false }
                .onFailure { error = it.message; busy = false }
        }
    }
    androidx.compose.runtime.LaunchedEffect(id) { load() }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTopBar(title = "রিসিট", onBack = { nav.popBackStack() })
            if (busy) CircularProgressIndicator()
            else if (error != null) ErrorState(error ?: "ব্যর্থ", onRetry = { load() })
            else {
                val e = entry ?: return@Column
                val s = settings
                val symbol = s?.currency_symbol ?: "৳"
                val t = EntryType.fromKey(e.type)
                val metaObj = e.meta?.let { runCatching { container.api.json.parseToJsonElement(it) as JsonObject }.getOrNull() }
                fun metaNum(k: String): Long = (metaObj?.get(k) as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                val isTelecomLoad = e.type == "telecom_load"
                val loadPaid = if (isTelecomLoad) {
                    val fromMeta = metaNum("paid")
                    if (fromMeta > 0) fromMeta else e.ledger.filter { it.account in listOf("cash", "digital", "bank", "home") && it.amount < 0 }.sumOf { -it.amount }
                } else 0L
                val loadCharge = if (isTelecomLoad) {
                    val fromMeta = metaNum("charge")
                    if (fromMeta > 0) fromMeta else e.ledger.filter { it.account == "expense" && it.category == "টেলিকম লোড চার্জ" }.sumOf { it.amount }
                } else 0L
                val loadCommission = if (isTelecomLoad) {
                    val fromMeta = metaNum("commission")
                    if (fromMeta > 0) fromMeta else -e.ledger.filter { it.account == "income_commission" }.sumOf { it.amount }
                } else 0L
                val loadCredited = if (isTelecomLoad) {
                    val fromMeta = metaNum("credited")
                    if (fromMeta > 0) fromMeta else e.ledger.filter { it.account == "digital" && it.amount > 0 }.sumOf { it.amount }
                } else 0L

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(s?.shop_name ?: "দোকানের হিসাব", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    s?.shop_address?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    s?.shop_phone?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text((t?.labelBn ?: e.type) + " রিসিট", style = MaterialTheme.typography.titleMedium)
                    Text("তারিখ: " + Dates.formatBn(e.entry_date))
                    e.customer_name?.let { Text("গ্রাহক: $it") }
                    e.party_name?.let { Text("পক্ষ: $it") }
                    e.title?.let { Text("বিবরণ: $it") }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    e.lines.forEach { l ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text((l.product_name ?: l.description ?: "-") + " ×" + l.qty, modifier = Modifier.weight(1f))
                            Text(Money.format(l.unit_price * l.qty, symbol = symbol, bnDigits = bnDigits))
                        }
                    }
                    if (e.lines.isEmpty() && e.total > 0 && !isTelecomLoad) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(e.title ?: (t?.labelBn ?: e.type), modifier = Modifier.weight(1f))
                            Text(Money.format(e.total, symbol = symbol, bnDigits = bnDigits))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    if (isTelecomLoad) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("লোড", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(Money.format(e.total, symbol = symbol, bnDigits = bnDigits), style = MaterialTheme.typography.titleMedium)
                        }
                        if (loadPaid != e.total) Row(modifier = Modifier.fillMaxWidth()) {
                            Text("পরিশোধ", modifier = Modifier.weight(1f))
                            Text(Money.format(loadPaid, symbol = symbol, bnDigits = bnDigits))
                        }
                        if (loadCharge > 0) Row(modifier = Modifier.fillMaxWidth()) {
                            Text("চার্জ", modifier = Modifier.weight(1f))
                            Text(Money.format(loadCharge, symbol = symbol, bnDigits = bnDigits))
                        }
                        if (loadCommission > 0) Row(modifier = Modifier.fillMaxWidth()) {
                            Text("কমিশন", modifier = Modifier.weight(1f))
                            Text(Money.format(loadCommission, symbol = symbol, bnDigits = bnDigits))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("ওয়ালেটে জমা", modifier = Modifier.weight(1f))
                            Text(Money.format(loadCredited, symbol = symbol, bnDigits = bnDigits))
                        }
                    } else {
                        if (e.discount > 0) Row(modifier = Modifier.fillMaxWidth()) {
                            Text("ডিসকাউন্ট", modifier = Modifier.weight(1f))
                            Text("-" + Money.format(e.discount, symbol = symbol, bnDigits = bnDigits))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("সর্বমোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            SecretAmount(e.total, privacy, bnDigits)
                        }
                        val pay = metaObj?.get("payment") as? JsonObject
                        pay?.let { p ->
                            listOf("cash" to "ক্যাশ", "digital" to "ডিজিটাল", "due" to "বাকি", "capital" to "মালিকের পকেট").forEach { (k, label) ->
                                (p[k] as? JsonPrimitive)?.content?.toLongOrNull()?.let { v ->
                                    if (v > 0) Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(label, modifier = Modifier.weight(1f))
                                        Text(Money.format(v, symbol = symbol, bnDigits = bnDigits))
                                    }
                                }
                            }
                        }
                    }
                    e.note?.let { Text("নোট: $it") }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(s?.receipt_footer ?: "ধন্যবাদ, আবার আসবেন", style = MaterialTheme.typography.bodySmall)
                }

                Button(onClick = {
                    val sb = StringBuilder()
                    sb.append(settings?.shop_name ?: "দোকানের হিসাব").append('\n')
                    settings?.shop_phone?.takeIf { it.isNotBlank() }?.let { sb.append(it).append('\n') }
                    sb.append("তারিখ: ").append(e.entry_date).append('\n')
                    e.customer_name?.let { sb.append("গ্রাহক: ").append(it).append('\n') }
                    sb.append("---\n")
                    e.lines.forEach { l ->
                        sb.append((l.product_name ?: l.description ?: "-")).append(" ×").append(l.qty).append(" = ")
                        sb.append(Money.formatPlain(l.unit_price * l.qty)).append('\n')
                    }
                    if (isTelecomLoad) {
                        sb.append("লোড = ").append(Money.formatPlain(e.total)).append('\n')
                        if (loadPaid != e.total) sb.append("পরিশোধ = ").append(Money.formatPlain(loadPaid)).append('\n')
                        if (loadCharge > 0) sb.append("চার্জ = ").append(Money.formatPlain(loadCharge)).append('\n')
                        if (loadCommission > 0) sb.append("কমিশন = ").append(Money.formatPlain(loadCommission)).append('\n')
                        sb.append("ওয়ালেটে জমা = ").append(Money.formatPlain(loadCredited)).append('\n')
                    } else {
                        if (e.lines.isEmpty() && e.total > 0) sb.append(e.title ?: e.type).append(" = ").append(Money.formatPlain(e.total)).append('\n')
                        if (e.discount > 0) sb.append("ডিসকাউন্ট = ").append(Money.formatPlain(e.discount)).append('\n')
                        sb.append("সর্বমোট = ").append(Money.formatPlain(e.total)).append('\n')
                    }
                    sb.append(settings?.receipt_footer ?: "ধন্যবাদ")
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                        putExtra(Intent.EXTRA_SUBJECT, "রিসিট #" + e.id)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "রিসিট শেয়ার")) }
                }, modifier = Modifier.fillMaxWidth()) { Text("শেয়ার করুন") }

                OutlinedButton(onClick = { load() }, modifier = Modifier.fillMaxWidth()) { Text("রিফ্রেশ") }
            }
        }
    }
}