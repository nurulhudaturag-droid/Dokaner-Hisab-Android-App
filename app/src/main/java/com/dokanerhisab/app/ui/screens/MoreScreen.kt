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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.IconTile
import com.dokanerhisab.app.ui.theme.Brand

private data class MenuItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String? = null,
    val action: (() -> Unit)? = null
)

@Composable
fun MoreScreen(nav: NavHostController, rootVm: RootViewModel, onLogout: () -> Unit, onChangeServer: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("আরও", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "সব ফিচার ও সেটিংস",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val onPick: (MenuItem) -> Unit = { item ->
                val route = item.route
                if (route != null) {
                    nav.navigate(route) { launchSingleTop = true }
                } else {
                    item.action?.invoke()
                }
            }

            MenuGroup(
                "হিসাব ও রিপোর্ট",
                listOf(
                    MenuItem("রিপোর্ট", Icons.Default.BarChart, Brand.Teal, route = R.REPORTS),
                    MenuItem("সব এন্ট্রি", Icons.Default.History, Color(0xFF2563EB), route = R.ENTRIES)
                ),
                onPick
            )

            MenuGroup(
                "তালিকা",
                listOf(
                    MenuItem("পণ্য তালিকা", Icons.Default.Inventory2, Color(0xFF65A30D), route = R.PRODUCTS),
                    MenuItem("গ্রাহক", Icons.Default.Group, Color(0xFFDB2777), route = R.CUSTOMERS),
                    MenuItem("সরবরাহকারী", Icons.Default.LocalShipping, Color(0xFFEA580C), route = R.SUPPLIERS)
                ),
                onPick
            )

            MenuGroup(
                "অর্থ",
                listOf(
                    MenuItem("খরচ", Icons.Default.Payments, Color(0xFFDC2626), route = R.EXPENSES),
                    MenuItem("বিনিয়োগ / সরঞ্জাম", Icons.Default.Savings, Color(0xFF0891B2), route = R.INVESTMENT),
                    MenuItem("ক্যাশ ও ব্যালেন্স", Icons.Default.AccountBalanceWallet, Color(0xFF059669), route = R.ACCOUNTS)
                ),
                onPick
            )

            MenuGroup(
                "অন্যান্য",
                listOf(
                    MenuItem("সেটিংস", Icons.Default.Settings, Color(0xFF64748B), route = R.SETTINGS),
                    MenuItem("সার্ভার বদলান", Icons.Default.Refresh, Color(0xFF7C3AED), action = onChangeServer),
                    MenuItem("লগআউট", Icons.AutoMirrored.Filled.ExitToApp, MaterialTheme.colorScheme.error, action = onLogout)
                ),
                onPick
            )
        }
    }
}

@Composable
private fun MenuGroup(title: String, items: List<MenuItem>, onPick: (MenuItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(item) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(icon = item.icon, tint = item.accent, size = 36.dp)
                        Spacer(Modifier.size(12.dp))
                        Text(
                            item.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (item.accent == MaterialTheme.colorScheme.error)
                                MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 62.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
