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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.AccountsDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.MoneyAccount
import com.dokanerhisab.app.domain.Wallet
import com.dokanerhisab.app.ui.EntrySave
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.SecretAmount
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun AccountsScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var accounts by remember { mutableStateOf(DataCache.get<AccountsDto>("accounts")) }
    var loading by remember { mutableStateOf(accounts == null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("balance") }

    var date by remember { mutableStateOf(Dates.today()) }
    // transfer
    var fromAccount by remember { mutableStateOf("cash") }
    var fromWallet by remember { mutableStateOf<String?>(null) }
    var toAccount by remember { mutableStateOf("digital") }
    var toWallet by remember { mutableStateOf<String?>(null) }
    var trAmount by remember { mutableStateOf<Long?>(null) }
    var trFee by remember { mutableStateOf<Long?>(0) }
    var trCommission by remember { mutableStateOf<Long?>(0) }
    // loan
    var loanDir by remember { mutableStateOf("loan_taken") }
    var loanAccount by remember { mutableStateOf("cash") }
    var loanWallet by remember { mutableStateOf<String?>(null) }
    var loanAmount by remember { mutableStateOf<Long?>(null) }
    var loanParty by remember { mutableStateOf("") }
    var loanNote by remember { mutableStateOf("") }
    // withdrawal
    var wdAccount by remember { mutableStateOf("cash") }
    var wdWallet by remember { mutableStateOf<String?>(null) }
    var wdAmount by remember { mutableStateOf<Long?>(null) }
    var wdNote by remember { mutableStateOf("") }
    // adjust
    var adjAccount by remember { mutableStateOf("cash") }
    var adjCounted by remember { mutableStateOf<Long?>(null) }

    var busy by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var showForce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingPayload by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (accounts == null) loading = true
        error = null
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, "accounts") {
                container.dokaner.accounts()
            }) {
                is CacheIO.LoadResult.Value -> { accounts = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(refreshTick) { load() }

    fun submit(payload: String, force: Boolean = false) {
        busy = true; formError = null
        scope.launch {
            val body = if (force) EntrySave.withForce(container.api, payload) else payload
            when (val r = EntrySave.save(container.api, container.queue, body, null, force)) {
                is EntrySave.Result.Ok -> { busy = false; message = "সংরক্ষিত"; load() }
                is EntrySave.Result.Queued -> { busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়"; load() }
                is EntrySave.Result.Fail -> {
                    busy = false
                    if (r.code == "NEGATIVE_BALANCE") { pendingPayload = payload; showForce = true } else formError = r.message
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTopBar(title = "ক্যাশ ও ব্যালেন্স", onBack = { nav.popBackStack() })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("balance" to "ব্যালেন্স", "transfer" to "ট্রান্সফার", "loan" to "ধার", "withdraw" to "উত্তোলন", "adjust" to "ক্যাশ মিলান").forEach { (k, l) ->
                    FilterChip(selected = tab == k, onClick = { tab = k }, label = { Text(l) })
                }
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("তারিখ") }, singleLine = true)

            if (loading) {
                ErrorState("লোড হচ্ছে…", onRetry = { load() })
            } else if (error != null && accounts == null) {
                ErrorState(error ?: "ব্যর্থ", onRetry = { load() })
            } else {
                val a = accounts
                when (tab) {
                    "balance" -> {
                        if (a != null) {
                            BalanceRow("ক্যাশ", a.balances["cash"] ?: 0, privacy, bnDigits)
                            BalanceRow("ডিজিটাল (মোট)", a.balances["digital"] ?: 0, privacy, bnDigits)
                            Wallet.selectable.forEach { w ->
                                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp)) {
                                    Text(w.labelBn, modifier = Modifier.weight(1f))
                                    Text(Money.format(a.digital_wallets[w.key] ?: 0, bnDigits = bnDigits))
                                }
                            }
                            BalanceRow("ব্যাংক", a.balances["bank"] ?: 0, privacy, bnDigits)
                            BalanceRow("বাসা/সিন্দুক", a.balances["home"] ?: 0, privacy, bnDigits)
                            (a.balances["payable"] ?: 0).takeIf { it != 0L }?.let { BalanceRow("দেনা (ধার)", -it, privacy, bnDigits) }
                            (a.balances["loan_receivable"] ?: 0).takeIf { it != 0L }?.let { BalanceRow("ধার পাওনা", it, privacy, bnDigits) }
                        }
                    }
                    "transfer" -> {
                        Text("যেকোনো অ্যাকাউন্ট/ওয়ালেটে টাকা সরান।", style = MaterialTheme.typography.bodySmall)
                        Text("থেকে", style = MaterialTheme.typography.labelMedium)
                        AccountChips(fromAccount) { fromAccount = it }
                        if (fromAccount == "digital") WalletChips(fromWallet) { fromWallet = it }
                        Text("যেখানে", style = MaterialTheme.typography.labelMedium)
                        AccountChips(toAccount) { toAccount = it }
                        if (toAccount == "digital") WalletChips(toWallet) { toWallet = it }
                        MoneyInput(trAmount, { trAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ")
                        MoneyInput(trFee, { trFee = it }, Modifier.fillMaxWidth(), "ফি (ঐচ্ছিক)")
                        if (toAccount == "digital" && toWallet == "telecom") {
                            MoneyInput(trCommission, { trCommission = it }, Modifier.fillMaxWidth(), "টেলিকম কমিশন")
                        }
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "ট্রান্সফার", loading = busy, onClick = {
                            val amt = trAmount ?: 0
                            if (amt <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            if (fromAccount == toAccount && fromWallet == toWallet) { formError = "একই অ্যাকাউন্ট/ওয়ালেট"; return@LoadingButton }
                            val commission = trCommission ?: 0
                            if (commission > 0 && !(toAccount == "digital" && toWallet == "telecom")) { formError = "কমিশন শুধু টেলিকম ওয়ালেটে"; return@LoadingButton }
                            submit(buildJsonObject {
                                put("type", "transfer")
                                put("entry_date", date)
                                put("from_account", fromAccount)
                                put("to_account", toAccount)
                                put("amount", amt)
                                put("fee", trFee ?: 0)
                                put("commission", commission)
                                if (fromAccount == "digital") put("from_wallet", fromWallet)
                                if (toAccount == "digital") put("to_wallet", toWallet)
                            }.toString())
                        })
                    }
                    "loan" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("loan_taken" to "ধার নিলাম", "loan_repayment" to "ধার পরিশোধ", "loan_given" to "ধার দিলাম", "loan_recovery" to "ধার ফেরত").forEach { (k, l) ->
                                FilterChip(selected = loanDir == k, onClick = { loanDir = k }, label = { Text(l) })
                            }
                        }
                        Text("অ্যাকাউন্ট", style = MaterialTheme.typography.labelMedium)
                        AccountChips(loanAccount) { loanAccount = it }
                        if (loanAccount == "digital") WalletChips(loanWallet) { loanWallet = it }
                        MoneyInput(loanAmount, { loanAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ")
                        OutlinedTextField(value = loanParty, onValueChange = { loanParty = it }, modifier = Modifier.fillMaxWidth(), label = { Text("কার থেকে/কার কাছে (ঐচ্ছিক)") }, singleLine = true)
                        OutlinedTextField(value = loanNote, onValueChange = { loanNote = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "ধার সংরক্ষণ", loading = busy, onClick = {
                            if ((loanAmount ?: 0) <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            submit(buildJsonObject {
                                put("type", loanDir)
                                put("entry_date", date)
                                put("account", loanAccount)
                                if (loanAccount == "digital") put("wallet", loanWallet)
                                put("amount", loanAmount ?: 0)
                                if (loanParty.isNotBlank()) put("party_name", loanParty)
                                if (loanNote.isNotBlank()) put("note", loanNote)
                            }.toString())
                        })
                    }
                    "withdraw" -> {
                        Text("অ্যাকাউন্ট", style = MaterialTheme.typography.labelMedium)
                        AccountChips(wdAccount) { wdAccount = it }
                        if (wdAccount == "digital") WalletChips(wdWallet) { wdWallet = it }
                        MoneyInput(wdAmount, { wdAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ")
                        OutlinedTextField(value = wdNote, onValueChange = { wdNote = it }, modifier = Modifier.fillMaxWidth(), label = { Text("কারণ/নোট") }, singleLine = true)
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "উত্তোলন সংরক্ষণ", loading = busy, onClick = {
                            if ((wdAmount ?: 0) <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            submit(buildJsonObject {
                                put("type", "withdrawal")
                                put("entry_date", date)
                                put("account", wdAccount)
                                if (wdAccount == "digital") put("wallet", wdWallet)
                                put("amount", wdAmount ?: 0)
                                if (wdNote.isNotBlank()) put("note", wdNote)
                            }.toString())
                        })
                    }
                    "adjust" -> {
                        Text("দিন শেষে হাতে থাকা টাকা গণনা করে লিখুন।", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("cash", "bank", "home").forEach { k ->
                                FilterChip(selected = adjAccount == k, onClick = { adjAccount = k }, label = { Text(MoneyAccount.fromKey(k)?.labelBn ?: k) })
                            }
                        }
                        val expected = a?.balances?.get(adjAccount) ?: 0
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("বই অনুযায়ী", modifier = Modifier.weight(1f))
                            Text(Money.format(expected, bnDigits = bnDigits))
                        }
                        MoneyInput(adjCounted, { adjCounted = it }, Modifier.fillMaxWidth(), "গণনা করা")
                        val diff = (adjCounted ?: expected) - expected
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("পার্থক্য", modifier = Modifier.weight(1f))
                            Text(Money.format(diff, bnDigits = bnDigits), color = if (diff == 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        }
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "সমন্বয় সংরক্ষণ", loading = busy, enabled = diff != 0L, onClick = {
                            submit(buildJsonObject {
                                put("type", "cash_adjustment")
                                put("entry_date", date)
                                put("account", adjAccount)
                                put("expected", expected)
                                put("counted", adjCounted ?: 0)
                            }.toString())
                        })
                    }
                }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        }
    }

    if (showForce) {
        AlertDialog(
            onDismissRequest = { showForce = false },
            title = { Text("ব্যালেন্স মাইনাস হবে") },
            text = { Text("তবুও সংরক্ষণ করবেন?") },
            confirmButton = { TextButton(onClick = { showForce = false; pendingPayload?.let { submit(it, true) }; pendingPayload = null }) { Text("হ্যাঁ") } },
            dismissButton = { TextButton(onClick = { showForce = false; pendingPayload = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun BalanceRow(label: String, paisa: Long, privacy: Boolean, bnDigits: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        SecretAmount(paisa, privacy, bnDigits)
    }
}

@Composable
private fun AccountChips(selected: String, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MoneyAccount.entries.forEach { a ->
            FilterChip(selected = selected == a.key, onClick = { onPick(a.key) }, label = { Text(a.labelBn) })
        }
    }
}

@Composable
private fun WalletChips(selected: String?, onPick: (String?) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Wallet.selectable.forEach { w ->
            FilterChip(selected = selected == w.key, onClick = { onPick(w.key) }, label = { Text(w.labelBn) })
        }
    }
}