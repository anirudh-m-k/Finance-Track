package com.financetrack.ui

import com.financetrack.BuildConfig

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.financetrack.ui.theme.FT
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    val theme by vm.session.theme.collectAsStateWithLifecycle()
    val email by vm.session.email.collectAsStateWithLifecycle()
    val role by vm.session.role.collectAsStateWithLifecycle()
    val update by vm.updateState.collectAsStateWithLifecycle()
    var showUpdate by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        vm.probeAdminAccess()
        vm.refreshStoredUpdate()
    }

    var showCurrency by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }

    val currencies = listOf("INR", "USD", "EUR", "GBP", "AED", "SGD")

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineMedium) }

        item {
            FinanceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = FT.Primary, modifier = Modifier.size(46.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                (email ?: "?").take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(email ?: "Signed in", style = MaterialTheme.typography.titleMedium)
                        Text(
                            syncLabel(state),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.offline) Pill("Offline", FT.Amber)
                }
            }
        }

        item { GroupLabel("Preferences") }
        item {
            FinanceCard(padding = 0) {
                SettingRow("Appearance", themeLabel(theme), null) { }
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                        FilterChipMini(label, theme == key) { vm.setTheme(key) }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Currency", state.data.settings.currency, null) { showCurrency = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Categories", "${state.data.categories.size}", Icons.Outlined.Category) {
                    showCategories = true
                }
            }
        }

        item { GroupLabel("Your money") }
        item {
            FinanceCard(padding = 0) {
                SettingRow("Accounts", "${state.data.accounts.size}", Icons.Outlined.AccountBalance) { navController.navigate("accounts") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Budgets", "${state.data.budgets.size}", Icons.Outlined.PieChart) { navController.navigate("budgets") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Goals", "${state.data.goals.size}", Icons.Outlined.Flag) { navController.navigate("goals") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Savings pots", "${state.data.pots.size}", Icons.Outlined.Savings) { navController.navigate("pots") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Recurring", "${state.data.recurring.size}", Icons.Outlined.Repeat) { navController.navigate("recurring") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Events", "${state.data.events.size}", Icons.Outlined.Group) { navController.navigate("events") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Calendar", "", Icons.Outlined.CalendarMonth) { navController.navigate("calendar") }
            }
        }

        if (role == "admin") {
            item { GroupLabel("Administration") }
            item {
                FinanceCard(padding = 0) {
                    SettingRow(
                        "Admin panel",
                        "Users · audit logs",
                        Icons.Outlined.AdminPanelSettings,
                    ) { navController.navigate("admin") }
                }
            }
        }

        item { GroupLabel("About") }
        item {
            FinanceCard(padding = 0) {
                SettingRow(
                    "Check for updates",
                    when {
                        update.checking -> "Checking…"
                        update.info != null -> "v${update.info!!.versionName} available"
                        update.upToDate -> "Up to date"
                        else -> "Current ${BuildConfig.VERSION_NAME}"
                    },
                    Icons.Outlined.SystemUpdate,
                ) {
                    showUpdate = true
                    vm.checkForUpdates()
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                SettingRow("Current version", BuildConfig.VERSION_NAME, null) {}
            }
        }

        item { GroupLabel("Data") }
        item {
            FinanceCard(padding = 0) {
                SettingRow(
                    "Refresh from server",
                    if (state.offline) "Offline — showing cache" else "Up to date",
                    Icons.Outlined.CloudOff,
                ) { vm.refresh() }
            }
        }

        item {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().clickable { showLogout = true },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp), tint = FT.Red)
                    Spacer(Modifier.width(12.dp))
                    Text("Sign out", style = MaterialTheme.typography.titleMedium, color = FT.Red)
                }
            }
        }

        item {
            Text(
                "FinanceTrack ${BuildConfig.VERSION_NAME} · connected to fintrack.dpdns.org",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showUpdate) {
        val info = update.info
        FormDialog(
            title = "App updates",
            onDismiss = { showUpdate = false },
            confirmLabel = when {
                update.readyFile != null -> "Install"
                info != null -> "Download"
                else -> "Close"
            },
            confirmEnabled = !update.checking && !update.downloading && (update.readyFile != null || info != null || update.upToDate),
            busy = update.checking || update.downloading,
            onConfirm = {
                when {
                    update.readyFile != null -> vm.installUpdate()
                    info != null -> vm.downloadUpdate()
                    else -> showUpdate = false
                }
            },
        ) {
            Text("Current version: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            when {
                update.checking -> Text("Checking GitHub Releases…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                update.error != null -> Text(update.error!!, style = MaterialTheme.typography.bodyMedium, color = FT.Red)
                update.upToDate -> Text("You're on the latest release.", style = MaterialTheme.typography.bodyMedium, color = FT.Green)
                info != null -> {
                    Text("Version ${info.versionName} is available", style = MaterialTheme.typography.titleMedium)
                    Text(info.tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (info.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(info.notes.take(500), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (update.downloading || update.readyFile != null) {
                        Spacer(Modifier.height(10.dp))
                        ProgressBar(update.progress / 100f, FT.Primary, height = 8)
                        Text(
                            if (update.readyFile != null) "Downloaded — tap Install" else "Downloading ${update.progress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> Text("Tap Check again to look for a newer release.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showCurrency) {
        FormDialog("Currency", { showCurrency = false }, "Done", { showCurrency = false }) {
            Text(
                "Symbols update across the app. Amounts are not converted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            currencies.forEach { code ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { vm.updateSettings(mapOf("currency" to code)); showCurrency = false }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(code, style = MaterialTheme.typography.bodyLarge)
                    if (code == state.data.settings.currency) {
                        Text("Selected", style = MaterialTheme.typography.labelSmall, color = FT.Green)
                    }
                }
            }
        }
    }

    if (showCategories) {
        var newName by remember { mutableStateOf("") }
        var newType by remember { mutableStateOf("expense") }
        FormDialog("Categories", { showCategories = false }, "Done", { showCategories = false }) {
            Text(
                "Add your own expense or income categories — they are saved to your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipMini("Expense", newType == "expense") { newType = "expense" }
                FilterChipMini("Income", newType == "income") { newType = "income" }
            }
            FinanceField(newName, { newName = it }, "New category name", placeholder = "Pets, Subscriptions…")
            PrimaryButton(
                "Add category",
                onClick = {
                    if (newName.isNotBlank()) {
                        vm.addCategory(newName, newType, null) { newName = "" }
                    }
                },
                enabled = newName.isNotBlank(),
            )
            Spacer(Modifier.height(4.dp))
            listOf("expense" to "Expense", "income" to "Income").forEach { (type, label) ->
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.data.categories.filter { it.type == type }.forEach { cat ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(cat.name, style = MaterialTheme.typography.bodyLarge)
                        if (cat.is_default) {
                            Text("Default", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            TextButton(onClick = { vm.deleteCategory(cat.id) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Delete", style = MaterialTheme.typography.labelSmall, color = FT.Red)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogout) {
        ConfirmDialog(
            title = "Sign out?",
            message = "Your data stays on the server. The cached copy on this phone is removed.",
            confirmLabel = "Sign out",
            onConfirm = {
                showLogout = false
                vm.logout()
            },
            onDismiss = { showLogout = false },
        )
    }
}

private fun syncLabel(state: UiState): String {
    if (state.lastSynced == 0L) return "Waiting for first sync"
    val time = Instant.ofEpochMilli(state.lastSynced)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))
    return if (state.offline) "Offline · cached $time" else "Synced $time"
}

private fun themeLabel(theme: String) = when (theme) {
    "dark" -> "Dark"
    "light" -> "Light"
    else -> "System"
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

@Composable
private fun SettingRow(label: String, value: String, icon: ImageVector?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
