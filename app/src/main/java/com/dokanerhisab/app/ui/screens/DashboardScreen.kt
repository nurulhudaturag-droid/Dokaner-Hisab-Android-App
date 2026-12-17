package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.DashboardDto
import com.dokanerhisab.app.data.api.PeriodDto
import com.dokanerhisab.app.domain.Bangla
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.IconTile
import com.dokanerhisab.app.ui.components.SecretAmount
import com.dokanerhisab.app.ui.components.SectionCard
import com.dokanerhisab.app.ui.theme.Brand
import com.dokanerhisab.app.ui.theme.LocalPalette
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()
    var data by remember { mutableStateOf(com.dokanerhisab.app.data.DataCache.get<DashboardDto>("dashboard")) }
    var loading by remember { mutableStateOf(data == null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (data == null) loading = true
        error = null
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, "dashboard") {
                container.dokaner.dashboard()
            }) {
                is CacheIO.LoadResult.Value -> { data = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(refreshTick) { load() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ড্যাশবোর্ড", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "দোকানের সারসংক্ষেপ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { container.prefs.setPrivacy(!privacy) }) {
                    Icon(
                        if (privacy) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (privacy) "টাকা দেখান" else "টাকা লুকান"
                    )
                }
                IconButton(onClick = { load() }) { Icon(Icons.Default.Refresh, contentDescription = "রিফ্রেশ") }
            }

            val d = data
            when {
                loading && d == null -> Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                error != null && d == null -> ErrorState(error ?: "লোড ব্যর্থ", onRetry = { load() })

                d != null -> {
                    HeroCard(d, privacy, bnDigits)
                    if (d.legacy_commission > 0) LegacyCommissionCard(d.legacy_commission, nav, privacy, bnDigits)
                    QuickActions(nav)
                    PeriodCards(d, privacy, bnDigits)
                    DuesCard(d, nav, privacy, bnDigits)
                    LoansCard(d, privacy, bnDigits)
                    if (d.charts.daily.isNotEmpty()) TrendCard(d)
                    StockCard(d, nav, privacy, bnDigits)
                    OutlinedButton(
                        onClick = { nav.navigate(R.ENTRIES) { launchSingleTop = true } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("সব এন্ট্রি দেখুন") }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(d: DashboardDto, privacy: Boolean, bnDigits: Boolean) {
    val gradient = LocalPalette.current.gradient
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(gradient))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "মোট ব্যালেন্স",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelLarge
                    )
                    SecretAmount(
                        d.balances.total,
                        privacy,
                        bnDigits,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = Color.White)
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WalletItem(
                        "ক্যাশ", Icons.Default.Payments, Brand.Cash, d.balances.cash,
                        privacy, bnDigits, Modifier.weight(1f)
                    )
                    WalletItem(
                        "ডিজিটাল", Icons.Default.Smartphone, Brand.Digital, d.balances.digital,
                        privacy, bnDigits, Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WalletItem(
                        "ব্যাংক", Icons.Default.AccountBalance, Brand.Bank, d.balances.bank,
                        privacy, bnDigits, Modifier.weight(1f)
                    )
                    WalletItem(
                        "সিন্দুক", Icons.Default.Savings, Brand.Vault, d.balances.home,
                        privacy, bnDigits, Modifier.weight(1f)
                    )
                }
            }
            val wallets = d.digital_wallets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroWalletLine("মেইন", wallets["telecom_main"] ?: 0, privacy, bnDigits, Modifier.weight(1f))
                    HeroWalletLine("ড্রাইভ", wallets["telecom_drive"] ?: 0, privacy, bnDigits, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroWalletLine("বিকাশ", wallets["bkash"] ?: 0, privacy, bnDigits, Modifier.weight(1f))
                    HeroWalletLine("টেলিটক", wallets["teletalk"] ?: 0, privacy, bnDigits, Modifier.weight(1f))
                }
                val legacy = wallets["telecom_legacy"] ?: 0L
                val unassigned = wallets["unassigned"] ?: 0L
                if (legacy != 0L || unassigned != 0L) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (legacy != 0L) HeroWalletLine("পুরোনো টেলিকম", legacy, privacy, bnDigits, Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                        if (unassigned != 0L) HeroWalletLine("আনঅ্যাসাইনড", unassigned, privacy, bnDigits, Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroWalletLine(
    label: String,
    amount: Long,
    privacy: Boolean,
    bnDigits: Boolean,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.65f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        SecretAmount(
            amount, privacy, bnDigits,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.95f)
        )
    }
}

@Composable
private fun LegacyCommissionCard(amount: Long, nav: NavHostController, privacy: Boolean, bnDigits: Boolean) {
    SectionCard("পুরোনো কমিশন জমে আছে", icon = Icons.Default.Warning, accent = Brand.Amber) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("জমে থাকা কমিশন", modifier = Modifier.weight(1f))
            SecretAmount(amount, privacy, bnDigits, style = MaterialTheme.typography.titleMedium)
        }
        Text(
            "পুরোনো কমিশনযুক্ত এন্ট্রি এডিট বা ফিরিয়ে আনা যাবে না; প্রয়োজনে ডিলিট করে নতুন নিয়মে নতুন এন্ট্রি দিন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = { nav.navigate(R.REPORTS) { launchSingleTop = true } }) { Text("রিপোর্টে দেখুন") }
    }
}

@Composable
private fun LoansCard(d: DashboardDto, privacy: Boolean, bnDigits: Boolean) {
    val loans = d.loans
    SectionCard("ধার-দেনা", icon = Icons.Default.Savings, accent = Brand.Amber) {
        Text("আমরা পাবো", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("মোট (${Bangla.toBn(loans.receivable_count.toString())} জন)", modifier = Modifier.weight(1f))
            SecretAmount(loans.receivable_total, privacy, bnDigits, style = MaterialTheme.typography.titleMedium)
        }
        loans.top_receivables.forEach { p ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                SecretAmount(p.amount, privacy, bnDigits, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (loans.top_receivables.isEmpty()) {
            Text("নামসহ কোনো পাওনা ধার নেই", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider()
        Text("আমরা দেবো", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("মোট (${Bangla.toBn(loans.payable_count.toString())} জন)", modifier = Modifier.weight(1f))
            SecretAmount(loans.payable_total, privacy, bnDigits, style = MaterialTheme.typography.titleMedium)
        }
        loans.top_payables.forEach { p ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                SecretAmount(p.amount, privacy, bnDigits, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (loans.top_payables.isEmpty()) {
            Text("নামসহ কোনো দেনা ধার নেই", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WalletItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    amount: Long,
    privacy: Boolean,
    bnDigits: Boolean,
    modifier: Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.size(9.dp))
        Column {
            Text(
                label,
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
            SecretAmount(
                amount, privacy, bnDigits,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun QuickActions(nav: NavHostController) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAction("বিক্রি", Icons.Default.PointOfSale, Brand.Teal, Modifier.weight(1f)) {
            nav.navigate(R.SALE) { launchSingleTop = true }
        }
        QuickAction("ক্রয়", Icons.Default.Inventory2, Color(0xFF2563EB), Modifier.weight(1f)) {
            nav.navigate(R.PURCHASE) { launchSingleTop = true }
        }
        QuickAction("খরচ", Icons.Default.Payments, Color(0xFFDC2626), Modifier.weight(1f)) {
            nav.navigate(R.EXPENSES) { launchSingleTop = true }
        }
        QuickAction("বাকি", Icons.Default.CreditCard, Brand.Amber, Modifier.weight(1f)) {
            nav.navigate(R.DUES) { launchSingleTop = true }
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconTile(icon = icon, tint = accent, size = 38.dp)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PeriodCards(d: DashboardDto, privacy: Boolean, bnDigits: Boolean) {
    SectionCard("বিক্রি ও খরচ", icon = Icons.Default.Storefront, accent = Brand.Teal) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("", modifier = Modifier.weight(0.5f))
            PeriodHeader("বিক্রি", Modifier.weight(1f))
            PeriodHeader("খরচ", Modifier.weight(1f))
        }
        HorizontalDivider()
        PeriodRow("আজ", d.periods.today, privacy, bnDigits)
        PeriodRow("সপ্তাহ", d.periods.week, privacy, bnDigits)
        PeriodRow("মাস", d.periods.month, privacy, bnDigits)
    }
}

@Composable
private fun PeriodHeader(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier = modifier,
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PeriodRow(label: String, p: PeriodDto, privacy: Boolean, bnDigits: Boolean) {
    val sales = p.product_sales + p.service_income + p.recharge_sales + p.commission_income
    val valueStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.End)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(0.5f), style = MaterialTheme.typography.bodyMedium)
        SecretAmount(
            sales, privacy, bnDigits,
            Modifier.weight(1f), valueStyle, MaterialTheme.colorScheme.primary
        )
        SecretAmount(
            p.expenses, privacy, bnDigits,
            Modifier.weight(1f), valueStyle, MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun DuesCard(d: DashboardDto, nav: NavHostController, privacy: Boolean, bnDigits: Boolean) {
    SectionCard(
        "বাকি (পাওনা)",
        icon = Icons.Default.CreditCard,
        accent = Brand.Amber
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("মোট বাকি", modifier = Modifier.weight(1f))
            SecretAmount(
                d.dues.total, privacy, bnDigits,
                style = MaterialTheme.typography.titleMedium
            )
        }
        d.dues.top.take(3).forEach { t ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    t.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                SecretAmount(
                    t.due, privacy, bnDigits,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (d.dues.top.isEmpty()) {
            Text(
                "কোনো বাকি নেই",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        TextButton(onClick = { nav.navigate(R.DUES) { launchSingleTop = true } }) {
            Text("সব বাকি দেখুন")
        }
    }
}

@Composable
private fun TrendCard(d: DashboardDto) {
    val days = d.charts.daily.takeLast(7)
    val incomeColor = MaterialTheme.colorScheme.primary
    val expenseColor = MaterialTheme.colorScheme.tertiary
    val maxVal = days.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L)
    SectionCard("সাম্প্রতিক বিক্রি ও খরচ", icon = Icons.Default.BarChart, accent = Brand.Teal) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(incomeColor, "বিক্রি")
            LegendDot(expenseColor, "খরচ")
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
            val n = days.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = (slot * 0.26f).coerceAtLeast(3f)
            val gap = (slot * 0.08f).coerceAtLeast(1f)
            val radius = CornerRadius(barW / 2f, barW / 2f)
            days.forEachIndexed { i, day ->
                val cx = slot * i + slot / 2f
                val ih = (day.income.toFloat() / maxVal.toFloat()) * (size.height - 6f)
                val eh = (day.expense.toFloat() / maxVal.toFloat()) * (size.height - 6f)
                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(cx - gap / 2f - barW, size.height - ih),
                    size = Size(barW, ih.coerceAtLeast(2f)),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(cx + gap / 2f, size.height - eh),
                    size = Size(barW, eh.coerceAtLeast(2f)),
                    cornerRadius = radius
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    Bangla.toBn(day.date.takeLast(2)),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.size(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StockCard(d: DashboardDto, nav: NavHostController, privacy: Boolean, bnDigits: Boolean) {
    SectionCard("স্টক", icon = Icons.Default.Inventory2, accent = Color(0xFF2563EB)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("স্টক মূল্য", modifier = Modifier.weight(1f))
            SecretAmount(
                d.stock.value, privacy, bnDigits,
                style = MaterialTheme.typography.titleMedium
            )
        }
        d.stock.low.take(3).forEach { p ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (p.stock_qty <= 0) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                }
                Text(
                    p.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                Text(
                    if (p.stock_qty <= 0) "শেষ" else "স্টক: " + Bangla.toBn(p.stock_qty.toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (p.stock_qty <= 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = { nav.navigate(R.PRODUCTS) { launchSingleTop = true } }) {
            Text("পণ্য তালিকা")
        }
    }
}
