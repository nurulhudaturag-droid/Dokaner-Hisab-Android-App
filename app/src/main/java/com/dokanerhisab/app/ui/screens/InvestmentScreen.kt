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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.MoneyAccount
import com.dokanerhisab.app.domain.Wallet
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.PaymentSplit
import com.dokanerhisab.app.ui.components.PaymentValue
import com.dokanerhisab.app.ui.components.SplitMode
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val investmentSources = listOf(
    "capital" to "মালিকের পকেট",
    "cash" to "ক্যাশ",
    "digital" to "ডিজিটাল",
    "bank" to "ব্যাংক",
    "home" to "বাসা/সিন্দুক"
)

@Composable
fun InvestmentScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()

    var kind by remember { mutableStateOf("investment") } // investment | equipment
    var source by remember { mutableStateOf("capital") } // capital | cash | digital | bank | home
    var sourceWallet by remember { mutableStateOf<String?>("bkash") }
    var account by remember { mutableStateOf("cash") }
    var wallet by remember { mutableStateOf<String?>("bkash") }
    var date by remember { mutableStateOf(Dates.today()) }
    var amount by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf(PaymentValue()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.INVESTMENT) {
            rootVm.pendingEdit.value = null
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e ->
                    val meta = e.meta?.let { runCatching { container.api.json.parseToJsonElement(it) as JsonObject }.getOrNull() }
                    fun metaStr(k: String): String? = (meta?.get(k) as? JsonPrimitive)?.content?.takeIf { it != "null" && it.isNotBlank() }
                    fun ledgerNet(accountKey: String): Long = e.ledger.filter { it.account == accountKey }.sumOf { -it.amount }
                    val targetKind = if (e.type == "equipment") "equipment" else "investment"
                    date = e.entry_date; title = e.title ?: ""; amount = e.total
                    kind = targetKind
                    if (targetKind == "investment") {
                        val destLine = e.ledger.firstOrNull { it.account in listOf("cash", "digital", "bank", "home") && it.amount > 0 }
                        account = metaStr("account") ?: destLine?.account ?: "cash"
                        wallet = metaStr("wallet") ?: if (account == "digital") (destLine?.wallet ?: "bkash") else "bkash"
                        val negMoney = e.ledger.firstOrNull { it.account in listOf("cash", "digital", "bank", "home") && it.amount < 0 }
                        val hasCapital = e.ledger.any { it.account == "capital" && it.amount < 0 }
                        source = metaStr("source") ?: if (!hasCapital && negMoney != null) negMoney.account else "capital"
                        sourceWallet = metaStr("source_wallet") ?: if (source == "digital") (negMoney?.wallet ?: "bkash") else "bkash"
                        payment = PaymentValue()
                    } else {
                        val p = meta?.get("payment") as? JsonObject
                        fun pay(obj: JsonObject?, k: String): Long = (obj?.get(k) as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                        payment = if (p != null) PaymentValue(
                            cash = pay(p, "cash"),
                            digital = pay(p, "digital"),
                            bank = pay(p, "bank"),
                            home = pay(p, "home"),
                            capital = pay(p, "capital"),
                            wallet = (p["wallet"] as? JsonPrimitive)?.content?.takeIf { it != "null" && it.isNotBlank() } ?: "bkash"
                        ) else {
                            val cash = ledgerNet("cash").coerceAtLeast(0)
                            val digital = ledgerNet("digital").coerceAtLeast(0)
                            val bank = ledgerNet("bank").coerceAtLeast(0)
                            val home = ledgerNet("home").coerceAtLeast(0)
                            val capital = ledgerNet("capital").coerceAtLeast(0)
                            val walletLine = e.ledger.firstOrNull { it.account == "digital" && it.amount < 0 }
                            if (cash + digital + bank + home + capital == 0L) PaymentValue(cash = e.total) else PaymentValue(
                                cash = cash, digital = digital, bank = bank, home = home, capital = capital,
                                wallet = walletLine?.wallet ?: "bkash"
                            )
                        }
                    }
                    editId = pending.second
                }
            }
        }
    }

    fun doSave(force: Boolean) {
        busy = true; error = null
        scope.launch {
            val payload = if (kind == "investment") {
                buildJsonObject {
                    put("type", "investment")
                    put("entry_date", date)
                    put("account", account)
                    if (account == "digital") put("wallet", wallet)
                    put("amount", amount ?: 0)
                    put("source", source)
                    if (source == "digital") put("source_wallet", sourceWallet)
                    if (title.isNotBlank()) put("title", title)
                    if (force) put("force", true)
                }.toString()
            } else {
                val pay = if (payment.cash == 0L && payment.digital == 0L && payment.bank == 0L && payment.home == 0L && payment.capital == 0L && (amount ?: 0) > 0) PaymentValue(cash = amount ?: 0) else payment
                buildJsonObject {
                    put("type", "equipment")
                    put("entry_date", date)
                    put("title", title.ifBlank { "সরঞ্জাম" })
                    put("amount", amount ?: 0)
                    put("payment", buildJsonObject {
                        put("cash", pay.cash); put("digital", pay.digital)
                        put("bank", pay.bank); put("home", pay.home)
                        put("capital", pay.capital)
                        put("wallet", if (pay.digital > 0) pay.wallet else null)
                    })
                    if (force) put("force", true)
                }.toString()
            }
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> { busy = false; message = "সংরক্ষিত"; if (editId != null) nav.popBackStack() else { amount = null; title = ""; payment = PaymentValue(); source = "capital"; sourceWallet = "bkash" } }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়" }
                is EntrySave.Result.Fail -> { busy = false; if (r.code == "NEGATIVE_BALANCE") showForce = true else error = r.message }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "বিনিয়োগ / সরঞ্জাম", onBack = { nav.popBackStack() })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = kind == "investment", onClick = { kind = "investment" }, label = { Text("বিনিয়োগ") })
                FilterChip(selected = kind == "equipment", onClick = { kind = "equipment" }, label = { Text("সরঞ্জাম/মেশিন/সাজসজ্জা") })
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)
            if (kind == "investment") {
                Text("টাকা কোথা থেকে (উৎস)", style = MaterialTheme.typography.labelMedium)
                investmentSources.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (key, label) ->
                            FilterChip(selected = source == key, onClick = { source = key }, label = { Text(label) })
                        }
                    }
                }
                if (source == "digital") {
                    Text("উৎস ওয়ালেট", style = MaterialTheme.typography.labelMedium)
                    Wallet.choices(sourceWallet).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { w ->
                                FilterChip(selected = sourceWallet == w.key, onClick = { sourceWallet = w.key }, label = { Text(w.labelBn) })
                            }
                        }
                    }
                }
                Text("কোথায় বিনিয়োগ (ধরন)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyAccount.entries.forEach { a ->
                        FilterChip(selected = account == a.key, onClick = { account = a.key }, label = { Text(a.labelBn) })
                    }
                }
                if (account == "digital") {
                    Text("গন্তব্য ওয়ালেট", style = MaterialTheme.typography.labelMedium)
                    Wallet.choices(wallet).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { w ->
                                FilterChip(selected = wallet == w.key, onClick = { wallet = w.key }, label = { Text(w.labelBn) })
                            }
                        }
                    }
                }
                if (source != "capital" && source == account && (source != "digital" || sourceWallet == wallet)) {
                    Text("উৎস ও গন্তব্য একই অ্যাকাউন্ট/ওয়ালেট হতে পারে না", color = MaterialTheme.colorScheme.error)
                }
            }
            MoneyInput(amount, { amount = it }, Modifier.fillMaxWidth(), "পরিমাণ", resetKey = editId)
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("বিবরণ (ঐচ্ছিক)") }, singleLine = true)
            if (kind == "equipment") PaymentSplit(amount ?: 0, payment, SplitMode.Expense, { payment = it }, bnDigits, resetKey = editId, extended = true)
            if (kind == "investment" && source != "capital" && source != account) {
                Text("উৎস ও গন্তব্য আলাদা হলে এটি শুধু অ্যাকাউন্টের মধ্যে টাকা সরানো; মোট বিনিয়োগ বাড়বে না। মেশিন/সাজসজ্জা কিনলে ধরন সরঞ্জাম বেছে নিন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = {
                if ((amount ?: 0) <= 0) { error = "পরিমাণ দিন"; return@LoadingButton }
                if (kind == "investment") {
                    if (source == "digital" && sourceWallet.isNullOrBlank()) { error = "উৎস ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                    if (account == "digital" && wallet == null) { error = "ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                    if (source != "capital" && source == account && (source != "digital" || sourceWallet == wallet)) { error = "উৎস ও গন্তব্য একই অ্যাকাউন্ট/ওয়ালেট হতে পারে না"; return@LoadingButton }
                }
                if (kind == "equipment" && amount != null) {
                    val sum = payment.cash + payment.digital + payment.bank + payment.home + payment.capital
                    if (sum != 0L && sum != amount) { error = "পেমেন্টের হিসাব মিলছে না"; return@LoadingButton }
                }
                doSave(false)
            })
            Text("মালিকের পকেট থেকে বিনিয়োগ করলে মোট বিনিয়োগ বাড়ে। ক্যাশ/ব্যাংক/ডিজিটাল থেকে মেশিন বা সাজসজ্জা কিনলে সেটা রিইনভেস্ট হিসেবে যোগ হয়; রিকভারি % সবসময় শুধু মালিকের পকেটের বিনিয়োগের ওপর হিসাব হয়।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
