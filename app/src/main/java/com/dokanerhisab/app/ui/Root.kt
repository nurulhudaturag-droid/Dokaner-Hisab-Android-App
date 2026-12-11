package com.dokanerhisab.app.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dokanerhisab.app.AppContainer
import com.dokanerhisab.app.DokanerApp
import com.dokanerhisab.app.ui.screens.AccountsScreen
import com.dokanerhisab.app.ui.screens.ConnectScreen
import com.dokanerhisab.app.ui.screens.CustomersScreen
import com.dokanerhisab.app.ui.screens.DashboardScreen
import com.dokanerhisab.app.ui.screens.DuesScreen
import com.dokanerhisab.app.ui.screens.EntriesScreen
import com.dokanerhisab.app.ui.screens.ExpensesScreen
import com.dokanerhisab.app.ui.screens.InvestmentScreen
import com.dokanerhisab.app.ui.screens.LoginScreen
import com.dokanerhisab.app.ui.screens.MoreScreen
import com.dokanerhisab.app.ui.screens.CustomerStatementScreen
import com.dokanerhisab.app.ui.screens.ProductsScreen
import com.dokanerhisab.app.ui.screens.PurchaseScreen
import com.dokanerhisab.app.ui.screens.ReceiptScreen
import com.dokanerhisab.app.ui.screens.ReportsScreen
import com.dokanerhisab.app.ui.screens.SaleScreen
import com.dokanerhisab.app.ui.screens.SettingsScreen
import com.dokanerhisab.app.ui.screens.SuppliersScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

val LocalApp = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

object R {
    const val DASHBOARD = "dashboard"
    const val SALE = "sale"
    const val DUES = "dues"
    const val MORE = "more"
    const val PURCHASE = "purchase"
    const val EXPENSES = "expenses"
    const val PRODUCTS = "products"
    const val CUSTOMERS = "customers"
    const val SUPPLIERS = "suppliers"
    const val INVESTMENT = "investment"
    const val ACCOUNTS = "accounts"
    const val ENTRIES = "entries"
    const val SETTINGS = "settings"
    const val REPORTS = "reports"
    const val RECEIPT = "receipt/{id}"
    const val STATEMENT = "statement/{customerId}"
}

enum class Stage { CONNECT, AUTH, MAIN }

class RootViewModel(private val container: AppContainer) : ViewModel() {

    val stage = MutableStateFlow(
        if (container.prefs.baseUrlNow() == null) Stage.CONNECT else Stage.AUTH
    )

    /** (targetRoute, entryId) set by EntriesScreen when the user taps edit/copy. */
    val pendingEdit = MutableStateFlow<Pair<String, Long>?>(null)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    init {
        container.api.onUnauthorized = { forceLogout() }
    }

    suspend fun bootstrap() {
        if (container.prefs.baseUrlNow() == null) {
            stage.value = Stage.CONNECT
            return
        }
        _busy.value = true
        try {
            val st = container.dokaner.authStatus()
            stage.value = if (st.authenticated) Stage.MAIN else Stage.AUTH
        } catch (e: Exception) {
            stage.value = Stage.AUTH
        } finally {
            _busy.value = false
        }
    }

    fun onConnected() { stage.value = Stage.AUTH }
    fun onLoggedIn() { stage.value = Stage.MAIN }

    fun forceLogout() {
        container.prefs.clearAuth()
        stage.value = Stage.AUTH
    }

    fun changeServer() {
        container.prefs.setBaseUrl(null)
        stage.value = Stage.CONNECT
    }

    fun requestEdit(route: String, entryId: Long) {
        pendingEdit.value = route to entryId
    }
}

@Composable
fun <T : ViewModel> containerViewModel(make: (AppContainer) -> T): T {
    val container = LocalApp.current
    val factory = viewModelFactory { initializer { make(container) } }
    return viewModel(factory = factory)
}

@Composable
fun DokanerRoot(rootVm: RootViewModel) {
    val stage by rootVm.stage.collectAsState()
    LaunchedEffect(stage) {
        if (stage == Stage.AUTH) rootVm.bootstrap()
    }
    when (stage) {
        Stage.CONNECT -> ConnectScreen(onConnected = rootVm::onConnected)
        Stage.AUTH -> LoginScreen(onLoggedIn = rootVm::onLoggedIn, onChangeServer = rootVm::changeServer)
        Stage.MAIN -> MainScaffold(
            rootVm = rootVm,
            onLogout = rootVm::forceLogout,
            onChangeServer = rootVm::changeServer
        )
    }
    AutoUpdateLauncher()
}

@Composable
fun MainScaffold(rootVm: RootViewModel, onLogout: () -> Unit, onChangeServer: () -> Unit) {
    val nav = rememberNavController()
    val backEntry by nav.currentBackStackEntryAsState()
    val current = backEntry?.destination?.route
    val showBar = current == R.DASHBOARD || current == R.SALE || current == R.DUES || current == R.MORE
    var sheetOpen by mutableStateOf(false)

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = current == R.DASHBOARD,
                        onClick = { nav.navigate(R.DASHBOARD) { popUpTo(R.DASHBOARD) { inclusive = false }; launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("হোম") }
                    )
                    NavigationBarItem(
                        selected = current == R.SALE,
                        onClick = { nav.navigate(R.SALE) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                        label = { Text("বিক্রি") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { sheetOpen = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = "নতুন এন্ট্রি") },
                        label = { Text("নতুন") }
                    )
                    NavigationBarItem(
                        selected = current == R.DUES,
                        onClick = { nav.navigate(R.DUES) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                        label = { Text("বাকি") }
                    )
                    NavigationBarItem(
                        selected = current == R.MORE,
                        onClick = { nav.navigate(R.MORE) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.MoreHoriz, contentDescription = null) },
                        label = { Text("আরও") }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = R.DASHBOARD,
            modifier = Modifier.padding(padding)
        ) {
            composable(R.DASHBOARD) { DashboardScreen(nav, rootVm) }
            composable(R.SALE) { SaleScreen(nav, rootVm) }
            composable(R.DUES) { DuesScreen(nav, rootVm) }
            composable(R.MORE) { MoreScreen(nav, rootVm, onLogout, onChangeServer) }
            composable(R.PURCHASE) { PurchaseScreen(nav, rootVm) }
            composable(R.EXPENSES) { ExpensesScreen(nav, rootVm) }
            composable(R.PRODUCTS) { ProductsScreen(nav, rootVm) }
            composable(R.CUSTOMERS) { CustomersScreen(nav, rootVm) }
            composable(R.SUPPLIERS) { SuppliersScreen(nav, rootVm) }
            composable(R.INVESTMENT) { InvestmentScreen(nav, rootVm) }
            composable(R.ACCOUNTS) { AccountsScreen(nav, rootVm) }
            composable(R.ENTRIES) { EntriesScreen(nav, rootVm) }
            composable(R.SETTINGS) { SettingsScreen(nav, rootVm, onChangeServer) }
            composable(R.REPORTS) { ReportsScreen(nav, rootVm) }
            composable(R.RECEIPT) { ReceiptScreen(nav) }
            composable(R.STATEMENT) { CustomerStatementScreen(nav) }
        }
    }

    if (sheetOpen) {
        QuickActionSheet(
            onDismiss = { sheetOpen = false },
            onPick = { route ->
                sheetOpen = false
                nav.navigate(route) { launchSingleTop = true }
            }
        )
    }
}

@Composable
private fun QuickActionSheet(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন এন্ট্রি") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val actions = listOf(
                    "বিক্রি" to R.SALE,
                    "ক্রয় / স্টক" to R.PURCHASE,
                    "খরচ" to R.EXPENSES,
                    "বাকি আদায়" to R.DUES,
                    "গ্রাহক" to R.CUSTOMERS,
                    "ট্রান্সফার / ক্যাশ" to R.ACCOUNTS,
                    "বিনিয়োগ" to R.INVESTMENT,
                    "পণ্য তালিকা" to R.PRODUCTS
                )
                actions.forEach { (label, route) ->
                    TextButton(
                        onClick = { onPick(route) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ") } }
    )
}