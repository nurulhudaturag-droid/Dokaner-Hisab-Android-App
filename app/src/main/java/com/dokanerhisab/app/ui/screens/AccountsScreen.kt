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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.AccountsDto
import com.dokanerhisab.app.data.api.EntryDto
import com.dokanerhisab.app.data.api.LoanPartiesDto
import com.dokanerhisab.app.domain.Dates
import com.dokanerhisab.app.domain.EntryType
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val LOAN_TYPES = setOf("loan_taken", "loan_repayment", "loan_given", "loan_recovery")

@Composable
fun AccountsScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var accounts by remember { mutableStateOf(DataCache.get<AccountsDto>("accounts")) }
    var loanParties by remember { mutableStateOf(LoanPartiesDto()) }
    var loading by remember { mutableStateOf(accounts == null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("balance") }
    var editId by remember { mutableStateOf<Long?>(null) }
    var editType by remember { mutableStateOf<String?>(null) }

    var date by remember { mutableStateOf(Dates.today()) }
    var fromAccount by remember { mutableStateOf("cash") }
    var fromWallet by remember { mutableStateOf<String?>("telecom_main") }
    var toAccount by remember { mutableStateOf("digital") }
    var toWallet by remember { mutableStateOf<String?>("telecom_main") }
    var trAmount by remember { mutableStateOf<Long?>(null) }
    var trFee by remember { mutableStateOf<Long?>(0) }
    var trCommission by remember { mutableStateOf<Long?>(0) }

    var loadFrom by remember { mutableStateOf("cash") }
    var loadFromWallet by remember { mutableStateOf<String?>("bkash") }
    var loadToWallet by remember { mutableStateOf("telecom_main") }
    var loadAmount by remember { mutableStateOf<Long?>(null) }
    var loadFee by remember { mutableStateOf<Long?>(0) }
    var loadCommission by remember { mutableStateOf<Long?>(0) }
    var loadNote by remember { mutableStateOf("") }

    var loanDir by remember { mutableStateOf("loan_taken") }
    var loanAccount by remember { mutableStateOf("cash") }
    var loanWallet by remember { mutableStateOf<String?>("bkash") }
    var loanAmount by remember { mutableStateOf<Long?>(null) }
    var loanParty by remember { mutableStateOf("") }
    var loanNote by remember { mutableStateOf("") }

    var wdAccount by remember { mutableStateOf("cash") }
    var wdWallet by remember { mutableStateOf<String?>("bkash") }
    var wdAmount by remember { mutableStateOf<Long?>(null) }
    var wdNote by remember { mutableStateOf("") }

    var adjAccount by remember { mutableStateOf("cash") }
    var adjCounted by remember { mutableStateOf<Long?>(null) }
    var adjOldAccount by remember { mutableStateOf("cash") }
    var adjOldDifference by remember { mutableStateOf(0L) }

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

    fun loadLoanParties() {
        scope.launch {
            runCatching { container.dokaner.loanParties() }.onSuccess { loanParties = it }
        }
    }

    fun hydrate(e: EntryDto) {
        editId = e.id
        editType = e.type
        date = e.entry_date
        val meta = e.meta?.let { runCatching { container.api.json.parseToJsonElement(it) as JsonObject }.getOrNull() }
        fun s(k: String): String? = (meta?.get(k) as? JsonPrimitive)?.content?.takeIf { it != "null" }
        fun n(k: String): Long = s(k)?.toLongOrNull() ?: 0L
        when (e.type) {
            "transfer" -> {
                tab = "transfer"
                fromAccount = s("from") ?: s("from_account") ?: "cash"
                toAccount = s("to") ?: s("to_account") ?: "digital"
                fromWallet = s("from_wallet")
                toWallet = s("to_wallet")
                trAmount = e.total
                trFee = n("fee")
                trCommission = n("commission")
            }
            "telecom_load" -> {
                tab = "load"
                loadFrom = s("from_account") ?: "cash"
                loadFromWallet = s("from_wallet") ?: "bkash"
                loadToWallet = if (s("to_wallet") == "telecom_drive") "telecom_drive" else "telecom_main"
                val paid = n("paid").takeIf { it > 0 } ?: e.total
                val charge = n("charge")
                loadAmount = (paid - charge).coerceAtLeast(0)
                loadFee = charge
                loadCommission = n("commission")
                loadNote = e.note ?: ""
            }
            in LOAN_TYPES -> {
                tab = "loan"
                loanDir = e.type
                loanAccount = s("account") ?: "cash"
                loanWallet = s("wallet") ?: "bkash"
                loanAmount = e.total
                loanParty = e.party_name ?: ""
                loanNote = e.note ?: ""
            }
            "withdrawal" -> {
                tab = "withdraw"
                wdAccount = s("account") ?: "cash"
                wdWallet = s("wallet") ?: "bkash"
                wdAmount = e.total
                wdNote = e.note ?: ""
            }
            "cash_adjustment" -> {
                tab = "adjust"
                adjAccount = s("account") ?: "cash"
                adjOldAccount = adjAccount
                adjCounted = n("counted")
                adjOldDifference = n("difference")
            }
        }
    }

    LaunchedEffect(refreshTick) {
        load()
        loadLoanParties()
        val pending = rootVm.pendingEdit.value
        if (pending != null && pending.first == R.ACCOUNTS) {
            rootVm.pendingEdit.value = null
            scope.launch {
                runCatching { container.dokaner.entryDetail(pending.second) }.onSuccess { e -> hydrate(e) }
            }
        }
    }

    fun submit(payload: String, force: Boolean = false) {
        busy = true; formError = null
        val wasEdit = editId != null
        scope.launch {
            when (val r = EntrySave.save(container.api, container.queue, payload, editId, force)) {
                is EntrySave.Result.Ok -> {
                    busy = false; message = "সংরক্ষিত"
                    load(); loadLoanParties()
                    if (wasEdit) { editId = null; editType = null; nav.popBackStack() }
                }
                is EntrySave.Result.Queued -> {
                    busy = false; message = "অফলাইনে সংরক্ষিত — সিঙ্কের অপেক্ষায়"
                    load()
                    if (wasEdit) { editId = null; editType = null; nav.popBackStack() }
                }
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
            if (editId == null) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "balance" to "ব্যালেন্স", "transfer" to "ট্রান্সফার", "load" to "টেলিকম লোড",
                        "loan" to "ধার", "withdraw" to "উত্তোলন", "adjust" to "ক্যাশ মিলান"
                    ).forEach { (k, l) ->
                        FilterChip(selected = tab == k, onClick = { tab = k; formError = null }, label = { Text(l) })
                    }
                }
            } else {
                Text(
                    "এন্ট্রি এডিট • " + (EntryType.fromKey(editType)?.labelBn ?: editType ?: ""),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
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
                            listOf(
                                "telecom_main" to "টেলিকম মেইন",
                                "telecom_drive" to "টেলিকম ড্রাইভ",
                                "bkash" to "বিকাশ",
                                "teletalk" to "টেলিটক সিম"
                            ).forEach { (k, l) ->
                                WalletBalanceRow(l, a.digital_wallets[k] ?: 0, privacy, bnDigits)
                            }
                            val legacy = a.digital_wallets["telecom_legacy"] ?: 0L
                            if (legacy != 0L) WalletBalanceRow("টেলিকম (পুরোনো)", legacy, privacy, bnDigits)
                            val unassigned = a.digital_wallets["unassigned"] ?: 0L
                            if (unassigned != 0L) WalletBalanceRow("আনঅ্যাসাইনড", unassigned, privacy, bnDigits)
                            BalanceRow("ব্যাংক", a.balances["bank"] ?: 0, privacy, bnDigits)
                            BalanceRow("বাসা/সিন্দুক", a.balances["home"] ?: 0, privacy, bnDigits)
                            (a.balances["payable"] ?: 0).takeIf { it != 0L }?.let { BalanceRow("দেনা (ধার)", -it, privacy, bnDigits) }
                            (a.balances["loan_receivable"] ?: 0).takeIf { it != 0L }?.let { BalanceRow("ধার পাওনা", it, privacy, bnDigits) }
                            (a.balances["income_commission"] ?: 0).takeIf { it != 0L }?.let { BalanceRow("কমিশন আয় (মোট)", -it, privacy, bnDigits) }
                        }
                    }
                    "transfer" -> {
                        Text("যেকোনো অ্যাকাউন্ট/ওয়ালেটে টাকা সরান।", style = MaterialTheme.typography.bodySmall)
                        Text("থেকে", style = MaterialTheme.typography.labelMedium)
                        AccountChips(fromAccount) { fromAccount = it; formError = null }
                        if (fromAccount == "digital") WalletChips(fromWallet) { fromWallet = it }
                        Text("যেখানে", style = MaterialTheme.typography.labelMedium)
                        AccountChips(toAccount) { toAccount = it; formError = null }
                        if (toAccount == "digital") WalletChips(toWallet) { toWallet = it }
                        MoneyInput(trAmount, { trAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ", resetKey = editId)
                        MoneyInput(trFee, { trFee = it }, Modifier.fillMaxWidth(), "ফি (ঐচ্ছিক)", resetKey = editId)
                        val canCommission = toAccount == "digital" && (toWallet == "telecom_main" || toWallet == "telecom")
                        if (canCommission) {
                            MoneyInput(trCommission, { trCommission = it }, Modifier.fillMaxWidth(), "টেলিকম কমিশন", resetKey = editId)
                            Text("কমিশন মেইন ওয়ালেটে যোগ হবে এবং এখনই কমিশন আয় হিসেবে হিসাব হবে।", style = MaterialTheme.typography.bodySmall)
                        }
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "ট্রান্সফার", loading = busy, onClick = {
                            val amt = trAmount ?: 0
                            if (amt <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            if (fromAccount == "digital" && fromWallet == null) { formError = "সোর্স ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                            if (toAccount == "digital" && toWallet == null) { formError = "গন্তব্য ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                            if (fromAccount == toAccount && fromWallet == toWallet) { formError = "একই অ্যাকাউন্ট/ওয়ালেট"; return@LoadingButton }
                            val commission = if (canCommission) trCommission ?: 0 else 0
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
                    "load" -> {
                        Text("মেইন বা ড্রাইভ ওয়ালেটে টেলিকম লোড করুন। লোড পরিমাণ ও ফি সোর্স থেকে কাটবে; মেইনে লোডের সাথে কোম্পানি কমিশন যোগ হবে।", style = MaterialTheme.typography.bodySmall)
                        Text("টাকা থেকে", style = MaterialTheme.typography.labelMedium)
                        AccountChips(loadFrom) { loadFrom = it; formError = null }
                        if (loadFrom == "digital") {
                            Text("সোর্স ওয়ালেট", style = MaterialTheme.typography.labelMedium)
                            WalletChips(loadFromWallet) { loadFromWallet = it }
                        }
                        Text("যে ওয়ালেটে লোড", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(Wallet.TelecomMain, Wallet.TelecomDrive).forEach { w ->
                                FilterChip(selected = loadToWallet == w.key, onClick = { loadToWallet = w.key }, label = { Text(w.labelBn) })
                            }
                        }
                        MoneyInput(loadAmount, { loadAmount = it }, Modifier.fillMaxWidth(), "লোড পরিমাণ", resetKey = editId)
                        MoneyInput(loadFee, { loadFee = it }, Modifier.fillMaxWidth(), "লোড ফি", resetKey = editId)
                        if (loadToWallet == "telecom_main") {
                            MoneyInput(loadCommission, { loadCommission = it }, Modifier.fillMaxWidth(), "কোম্পানি কমিশন", resetKey = editId)
                        }
                        OutlinedTextField(value = loadNote, onValueChange = { loadNote = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)
                        val amt = loadAmount ?: 0
                        val fee = loadFee ?: 0
                        val comm = if (loadToWallet == "telecom_main") loadCommission ?: 0 else 0
                        val credited = amt + comm
                        Text("সোর্স থেকে যাবে: " + Money.format(amt + fee, bnDigits = bnDigits), style = MaterialTheme.typography.bodySmall)
                        Text("ফি (খরচ): " + Money.format(fee, bnDigits = bnDigits), style = MaterialTheme.typography.bodySmall)
                        if (loadToWallet == "telecom_main") Text("কমিশন (আয়): " + Money.format(comm, bnDigits = bnDigits), style = MaterialTheme.typography.bodySmall)
                        Text(
                            "ওয়ালেটে যোগ: " + Money.format(credited, bnDigits = bnDigits),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (credited < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "লোড সংরক্ষণ", loading = busy, onClick = {
                            if (amt <= 0) { formError = "লোডের পরিমাণ দিন"; return@LoadingButton }
                            if (loadFrom == "digital" && loadFromWallet == null) { formError = "সোর্স ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
                            if (loadFrom == "digital" && loadFromWallet == loadToWallet) { formError = "একই ওয়ালেটে লোড করা যাবে না"; return@LoadingButton }
                            if (loadToWallet == "telecom_drive" && (loadCommission ?: 0) > 0) { formError = "ড্রাইভ ওয়ালেটে কমিশন যোগ করা যাবে না"; return@LoadingButton }
                            if (credited <= 0) { formError = "লোডের পরিমাণ শূন্যের বেশি হতে হবে"; return@LoadingButton }
                            submit(buildJsonObject {
                                put("type", "telecom_load")
                                put("entry_date", date)
                                put("from_account", loadFrom)
                                if (loadFrom == "digital") put("from_wallet", loadFromWallet)
                                put("to_wallet", loadToWallet)
                                put("paid", amt + fee)
                                put("charge", fee)
                                put("commission", comm)
                                if (loadNote.isNotBlank()) put("note", loadNote)
                            }.toString())
                        })
                    }
                    "loan" -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "loan_taken" to "ধার নিলাম", "loan_repayment" to "ধার পরিশোধ",
                                "loan_given" to "ধার দিলাম", "loan_recovery" to "ধার ফেরত"
                            ).forEach { (k, l) ->
                                FilterChip(selected = loanDir == k, onClick = { loanDir = k; formError = null }, label = { Text(l) })
                            }
                        }
                        val loanIncreases = loanDir == "loan_taken" || loanDir == "loan_recovery"
                        val loanIsReturn = loanDir == "loan_repayment" || loanDir == "loan_recovery"
                        val suggestions = if (loanDir == "loan_taken" || loanDir == "loan_repayment") loanParties.payable else loanParties.receivable
                        val matchedParty = suggestions.firstOrNull {
                            loanParty.isNotBlank() && it.name.trim().lowercase() == loanParty.trim().lowercase()
                        }
                        fun amountLabel(amount: Long): String = if (privacy) "৳ •••••" else Money.format(amount, bnDigits = bnDigits)
                        Text("অ্যাকাউন্ট", style = MaterialTheme.typography.labelMedium)
                        AccountChips(loanAccount) { loanAccount = it; formError = null }
                        if (loanAccount == "digital") WalletChips(loanWallet) { loanWallet = it }
                        MoneyInput(loanAmount, { loanAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ", resetKey = editId)
                        OutlinedTextField(
                            value = loanParty,
                            onValueChange = { value ->
                                loanParty = value
                                if (loanIsReturn && loanAmount == null) {
                                    val match = suggestions.firstOrNull { it.name.trim().lowercase() == value.trim().lowercase() }
                                    if (match != null) loanAmount = match.amount
                                }
                                formError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (loanIncreases) "কার থেকে (ঐচ্ছিক)" else "কার কাছে (ঐচ্ছিক)") },
                            singleLine = true
                        )
                        if (suggestions.isNotEmpty()) {
                            Text(
                                if (loanIsReturn) "আগের ধার থেকে বেছে নিন — ক্লিক করলে বাকি টাকা বসবে" else "আগের নাম",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                suggestions.forEach { party ->
                                    FilterChip(
                                        selected = matchedParty?.name == party.name,
                                        onClick = {
                                            loanParty = party.name
                                            if (loanIsReturn) loanAmount = party.amount
                                            formError = null
                                        },
                                        label = { Text(party.name + " · " + amountLabel(party.amount)) }
                                    )
                                }
                            }
                        }
                        if (matchedParty != null && loanIsReturn) {
                            Text(
                                matchedParty.name + " এর বাকি: " + amountLabel(matchedParty.amount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(value = loanNote, onValueChange = { loanNote = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নোট") }, singleLine = true)
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "ধার সংরক্ষণ", loading = busy, onClick = {
                            if ((loanAmount ?: 0) <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            if (loanAccount == "digital" && loanWallet == null) { formError = "ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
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
                        AccountChips(wdAccount) { wdAccount = it; formError = null }
                        if (wdAccount == "digital") WalletChips(wdWallet) { wdWallet = it }
                        MoneyInput(wdAmount, { wdAmount = it }, Modifier.fillMaxWidth(), "পরিমাণ", resetKey = editId)
                        OutlinedTextField(value = wdNote, onValueChange = { wdNote = it }, modifier = Modifier.fillMaxWidth(), label = { Text("কারণ/নোট") }, singleLine = true)
                        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        LoadingButton(text = "উত্তোলন সংরক্ষণ", loading = busy, onClick = {
                            if ((wdAmount ?: 0) <= 0) { formError = "পরিমাণ দিন"; return@LoadingButton }
                            if (wdAccount == "digital" && wdWallet == null) { formError = "ওয়ালেট নির্বাচন করুন"; return@LoadingButton }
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
                        if (editId == null) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("cash", "bank", "home").forEach { k ->
                                    FilterChip(selected = adjAccount == k, onClick = { adjAccount = k }, label = { Text(MoneyAccount.fromKey(k)?.labelBn ?: k) })
                                }
                            }
                        }
                        val baseBalance = a?.balances?.get(adjAccount) ?: 0
                        val oldDiff = if (editType == "cash_adjustment" && adjAccount == adjOldAccount) adjOldDifference else 0L
                        val expected = baseBalance - oldDiff
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("বই অনুযায়ী", modifier = Modifier.weight(1f))
                            Text(Money.format(expected, bnDigits = bnDigits))
                        }
                        MoneyInput(adjCounted, { adjCounted = it }, Modifier.fillMaxWidth(), "গণনা করা", resetKey = editId)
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
private fun WalletBalanceRow(label: String, paisa: Long, privacy: Boolean, bnDigits: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        SecretAmount(paisa, privacy, bnDigits)
    }
}

@Composable
private fun AccountChips(selected: String, onPick: (String) -> Unit) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MoneyAccount.entries.forEach { a ->
            FilterChip(selected = selected == a.key, onClick = { onPick(a.key) }, label = { Text(a.labelBn) })
        }
    }
}

@Composable
private fun WalletChips(
    selected: String?,
    choices: List<Wallet> = Wallet.choices(selected),
    onPick: (String?) -> Unit
) {
    choices.chunked(2).forEach { row ->
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { w ->
                FilterChip(selected = selected == w.key, onClick = { onPick(w.key) }, label = { Text(w.labelBn) })
            }
        }
    }
}
