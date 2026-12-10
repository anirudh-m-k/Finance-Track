package com.financetrack.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.financetrack.ui.theme.FT
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("dashboard", "Home", Icons.Outlined.Home),
    Tab("expenses", "Expenses", Icons.Outlined.Receipt),
    Tab("income", "Income", Icons.Outlined.TrendingUp),
    Tab("reports", "Reports", Icons.Outlined.Assessment),
    Tab("settings", "Settings", Icons.Outlined.Settings),
)

@Composable
fun AppNav(vm: AppViewModel, state: UiState) {
    val navController = rememberNavController()
    val accountEmail by vm.session.email.collectAsStateWithLifecycle()
    val displayName = accountEmail?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
    val update by vm.updateState.collectAsStateWithLifecycle()
    var updateDismissed by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { BottomBar(navController) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (update.info != null && !updateDismissed) {
                UpdateAvailableBanner(
                    version = update.info!!.versionName,
                    onOpen = { navController.navigate("settings") },
                    onDismiss = { updateDismissed = true },
                )
            }
            if (state.offline) {
                OfflineBanner(lastSynced = state.lastSynced, onRetry = { vm.refresh() })
            }
            NavHost(
                navController = navController,
                startDestination = "dashboard",
                modifier = Modifier.fillMaxSize(),
            ) {
            composable("dashboard") {
                DashboardScreen(vm, state, displayName) { route -> navController.navigate(route) }
            }
            composable("expenses") { ExpensesScreen(vm, state) }
            composable("income") { IncomeScreen(vm, state) }
            composable("reports") { ReportsScreen(vm, state) }
            composable("settings") { SettingsScreen(vm, state, navController) }
            composable("accounts") { AccountsScreen(vm, state, navController) }
            composable("budgets") { BudgetsScreen(vm, state, navController) }
            composable("budget/{id}") { entry -> BudgetDetailScreen(vm, state, entry.arguments?.getString("id")?.toIntOrNull() ?: 0, navController) }
            composable("goals") { GoalsScreen(vm, state, navController) }
            composable("pots") { PotsScreen(vm, state, navController) }
            composable("recurring") { RecurringScreen(vm, state, navController) }
            composable("pot/{id}") { entry ->
                PotDetailScreen(vm, state, entry.arguments?.getString("id")?.toIntOrNull() ?: -1, navController)
            }
            composable("events") { EventsScreen(vm, state, navController) }
            composable("event/{id}") { entry ->
                EventDetailScreen(vm, state, entry.arguments?.getString("id")?.toIntOrNull() ?: -1, navController)
            }
            composable("admin") { AdminScreen(vm, navController) }
            composable("admin/user/{id}") { entry ->
                AdminUserScreen(vm, entry.arguments?.getString("id").orEmpty(), navController)
            }
            composable("calendar") { CalendarScreen(vm, state, navController) }
                composable("notifications") { NotificationsScreen(vm, state, navController) }
            }
        }
    }
}

@Composable
private fun OfflineBanner(lastSynced: Long, onRetry: () -> Unit) {
    Surface(color = FT.Amber.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (lastSynced == 0L) "Offline — showing cached data"
                else "Offline — cached ${java.time.Instant.ofEpochMilli(lastSynced).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm"))}",
                style = MaterialTheme.typography.labelSmall,
                color = FT.Amber,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("Retry", style = MaterialTheme.typography.labelSmall, color = FT.Amber)
            }
        }
    }
}

@Composable
private fun BottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = backStackEntry?.destination?.route

    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        TABS.forEach { tab ->
            val selected = current == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.route) {
                        // Clear any secondary screens so a tab always lands on its own screen.
                        popUpTo("dashboard") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = if (com.financetrack.ui.theme.LocalIsDark.current) com.financetrack.ui.theme.FT.AccentDark else MaterialTheme.colorScheme.primary,
                    selectedTextColor = if (com.financetrack.ui.theme.LocalIsDark.current) com.financetrack.ui.theme.FT.AccentDark else MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = if (com.financetrack.ui.theme.LocalIsDark.current) 0.22f else 0.16f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun UpdateAvailableBanner(version: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Surface(color = FT.Primary, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.SystemUpdate, null, Modifier.size(18.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(
                "FinanceTrack $version is available",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpen, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("Update", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.Close,
                "Dismiss update",
                Modifier.size(18.dp).clickable { onDismiss() },
                tint = Color.White.copy(alpha = .8f),
            )
        }
    }
}
