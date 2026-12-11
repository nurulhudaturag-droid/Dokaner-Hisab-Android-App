package com.dokanerhisab.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dokanerhisab.app.AppContainer
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.ui.screens.AccountsScreen
import com.dokanerhisab.app.ui.screens.ConnectScreen
import com.dokanerhisab.app.ui.screens.CustomerStatementScreen
import com.dokanerhisab.app.ui.screens.CustomersScreen
import com.dokanerhisab.app.ui.screens.DashboardScreen
import com.dokanerhisab.app.ui.screens.DuesScreen
import com.dokanerhisab.app.ui.screens.EntriesScreen
import com.dokanerhisab.app.ui.screens.ExpensesScreen
import com.dokanerhisab.app.ui.screens.InvestmentScreen
import com.dokanerhisab.app.ui.screens.LoginScreen
import com.dokanerhisab.app.ui.screens.MoreScreen
import com.dokanerhisab.app.ui.screens.NewEntryScreen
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
    const val NEW = "new"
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
        when {
            container.prefs.baseUrlNow() == null -> Stage.CONNECT
            container.prefs.sessionNow() != null -> Stage.MAIN
            else -> Stage.AUTH
        }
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

    /** Revalidates an optimistic MAIN start without blocking the UI; offline stays MAIN. */
    suspend fun validateSession() {
        if (container.prefs.sessionNow() == null) {
            stage.value = Stage.AUTH
            return
        }
        runCatching { container.dokaner.authStatus() }
            .onSuccess { if (!it.authenticated) forceLogout() }
    }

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
fun DokanerRoot(rootVm: RootViewModel) {
    val stage by rootVm.stage.collectAsState()
    LaunchedEffect(Unit) {
        when (rootVm.stage.value) {
            Stage.AUTH -> rootVm.bootstrap()
            Stage.MAIN -> rootVm.validateSession()
            Stage.CONNECT -> Unit
        }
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
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var paused = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> paused = true
                Lifecycle.Event.ON_RESUME -> if (paused) {
                    paused = false
                    LiveRefresh.bump()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val backEntry by nav.currentBackStackEntryAsState()
    val current = backEntry?.destination?.route
    val showBar = current == R.DASHBOARD || current == R.NEW || current == R.SALE ||
        current == R.DUES || current == R.MORE

    Scaffold(
        bottomBar = {
            if (showBar) {
                MainBottomBar(
                    current = current,
                    onNavigate = { route -> nav.navigateTopLevel(route) }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = R.DASHBOARD,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(120)) },
            popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable(R.DASHBOARD) { DashboardScreen(nav, rootVm) }
            composable(R.NEW) { NewEntryScreen(nav) }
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
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun MainBottomBar(current: String?, onNavigate: (String) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        NavTab("হোম", Icons.Default.Home, current == R.DASHBOARD) { onNavigate(R.DASHBOARD) }
        NavTab("বিক্রি", Icons.Default.ShoppingCart, current == R.SALE) { onNavigate(R.SALE) }
        NavigationBarItem(
            selected = current == R.NEW,
            onClick = { onNavigate(R.NEW) },
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "নতুন এন্ট্রি",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            label = { Text("নতুন") },
            colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
        )
        NavTab("বাকি", Icons.Default.CreditCard, current == R.DUES) { onNavigate(R.DUES) }
        NavTab("আরও", Icons.Default.MoreHoriz, current == R.MORE) { onNavigate(R.MORE) }
    }
}

@Composable
private fun RowScope.NavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) }
    )
}
