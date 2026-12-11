package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.components.AppTopBar
import com.dokanerhisab.app.ui.components.IconTile
import com.dokanerhisab.app.ui.theme.Brand

private data class NewAction(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String
)

@Composable
fun NewEntryScreen(nav: NavHostController) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AppTopBar(title = "নতুন এন্ট্রি", onBack = { nav.popBackStack() })
            Text(
                "কী যোগ করতে চান?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NewGroup(
                "আয় ও বিক্রি",
                listOf(
                    NewAction("বিক্রি", Icons.Default.PointOfSale, Brand.Teal, R.SALE)
                ),
                nav
            )

            NewGroup(
                "ক্রয় ও ব্যয়",
                listOf(
                    NewAction("ক্রয় / স্টক", Icons.Default.Inventory2, Color(0xFF2563EB), R.PURCHASE),
                    NewAction("খরচ", Icons.Default.Payments, Color(0xFFDC2626), R.EXPENSES),
                    NewAction("বিনিয়োগ / সরঞ্জাম", Icons.Default.Savings, Color(0xFF0891B2), R.INVESTMENT)
                ),
                nav
            )

            NewGroup(
                "হিসাব",
                listOf(
                    NewAction("বাকি আদায়", Icons.Default.CreditCard, Brand.Amber, R.DUES),
                    NewAction("ট্রান্সফার", Icons.Default.SwapHoriz, Color(0xFF7C3AED), R.ACCOUNTS),
                    NewAction("ক্যাশ ও ব্যালেন্স", Icons.Default.AccountBalanceWallet, Color(0xFF059669), R.ACCOUNTS),
                    NewAction("সব এন্ট্রি", Icons.Default.History, Color(0xFF2563EB), R.ENTRIES)
                ),
                nav
            )

            NewGroup(
                "তালিকা",
                listOf(
                    NewAction("গ্রাহক", Icons.Default.Group, Color(0xFFDB2777), R.CUSTOMERS),
                    NewAction("পণ্য তালিকা", Icons.Default.ShoppingCart, Color(0xFF65A30D), R.PRODUCTS),
                    NewAction("সরবরাহকারী", Icons.Default.LocalShipping, Color(0xFFEA580C), R.SUPPLIERS)
                ),
                nav
            )

            Spacer(Modifier.size(12.dp))
        }
    }
}

@Composable
private fun NewGroup(title: String, actions: List<NewAction>, nav: NavHostController) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        actions.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { a ->
                    NewActionTile(a, Modifier.weight(1f)) {
                        nav.navigate(a.route) { launchSingleTop = true }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NewActionTile(action: NewAction, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(icon = action.icon, tint = action.accent, size = 38.dp)
            Spacer(Modifier.size(10.dp))
            Text(
                action.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2
            )
        }
    }
}
