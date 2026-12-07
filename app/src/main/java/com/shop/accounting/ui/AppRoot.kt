package com.shop.accounting.ui
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.shop.accounting.features.customers.CustomerDetailScreen
import com.shop.accounting.features.customers.CustomersScreen
import com.shop.accounting.features.expenses.DebtsScreen
import com.shop.accounting.features.expenses.ExpensesScreen
import com.shop.accounting.features.home.HomeScreen
import com.shop.accounting.features.home.MoreScreen
import com.shop.accounting.features.inventory.InventoryScreen
import com.shop.accounting.features.reports.ReportsScreen
import com.shop.accounting.features.sales.SalesScreen
import com.shop.accounting.features.settings.SettingsScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("home", "خانه", Icons.Filled.Home), Tab("sales", "فروش", Icons.Filled.ShoppingCart),
    Tab("customers", "مشتریان", Icons.Filled.People), Tab("inventory", "انبار", Icons.Filled.Inventory2), Tab("more", "بیشتر", Icons.Filled.Apps))

@Composable fun AppRoot(vm: ShopVM) {
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.events.collect { snack.showSnackbar(it) } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    Scaffold(snackbarHost = { SnackbarHost(snack) }, containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(tabs.any { it.route == route }, enter = slideInVertically(tween(250)) { it } + fadeIn(), exit = slideOutVertically(tween(200)) { it } + fadeOut()) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(selected = route == t.route, icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                            onClick = { nav.navigate(t.route) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } })
                    }
                }
            }
        }) { pad ->
        NavHost(nav, "home", Modifier.padding(pad),
            enterTransition = { fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f) },
            popExitTransition = { fadeOut(tween(160)) }) {
            composable("home") { HomeScreen(vm) }
            composable("sales") { SalesScreen(vm) }
            composable("customers") { CustomersScreen(vm) { nav.navigate("customer/$it") } }
            composable("customer/{id}", listOf(navArgument("id") { type = NavType.LongType })) { CustomerDetailScreen(vm, it.arguments?.getLong("id") ?: 0L) { nav.popBackStack() } }
            composable("inventory") { InventoryScreen(vm) }
            composable("more") { MoreScreen { nav.navigate(it) } }
            composable("reports") { ReportsScreen(vm) { nav.popBackStack() } }
            composable("expenses") { ExpensesScreen(vm) { nav.popBackStack() } }
            composable("debts") { DebtsScreen(vm) { nav.popBackStack() } }
            composable("settings") { SettingsScreen(vm) { nav.popBackStack() } }
        }
    }
}
