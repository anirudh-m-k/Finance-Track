package com.financetrack.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.AdminUser
import com.financetrack.ui.theme.FT

private enum class AdminTab(val label: String) { OVERVIEW("Overview"), USERS("Users"), AUDIT("Audit logs") }

@Composable
fun AdminScreen(vm: AppViewModel, navController: NavHostController) {
    val state by vm.adminState.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (state.dashboard == null) vm.loadAdminDashboard()
        if (state.users.isEmpty()) vm.loadAdminUsers()
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    BackHeader("Admin", { navController.popBackStack() }, "Server administration")
                }
                Icon(Icons.Outlined.AdminPanelSettings, null, Modifier.size(22.dp), tint = FT.Primary)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminTab.entries.toList()) { entry ->
                    FilterChipMini(entry.label, tab == entry) {
                        tab = entry
                        when (entry) {
                            AdminTab.AUDIT -> vm.loadAdminLogs()
                            AdminTab.USERS -> vm.loadAdminUsers()
                            else -> Unit
                        }
                    }
                }
            }
        }

        when (tab) {
            AdminTab.OVERVIEW -> {
                val dash = state.dashboard
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStat("Total users", dash?.total_users?.toString() ?: "—", Modifier.weight(1f))
                        AdminStat("Active today", dash?.active_users_today?.toString() ?: "—", Modifier.weight(1f))
                        AdminStat("New this week", dash?.new_users_this_week?.toString() ?: "—", Modifier.weight(1f))
                    }
                }
                item {
                    FinanceCard {
                        Text("Before you change anything", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Actions apply to the live server database and are written to the audit log. " +
                                "The server does not allow changing your own role or deleting your own account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    FinanceCard(padding = 0) {
                        AdminRowLink("Manage users", "${state.totalUsers} accounts", Icons.Outlined.Group) {
                            tab = AdminTab.USERS
                            vm.loadAdminUsers()
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                        AdminRowLink("Audit logs", "Recent activity", Icons.Outlined.Search) {
                            tab = AdminTab.AUDIT
                            vm.loadAdminLogs()
                        }
                    }
                }
            }

            AdminTab.USERS -> {
                item {
                    FinanceField(
                        search,
                        { search = it },
                        "Search name or email",
                        placeholder = "test@gmail.com",
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "All", "active" to "Active", "inactive" to "Inactive").forEach { (value, label) ->
                            FilterChipMini(label, state.statusFilter == value) {
                                vm.loadAdminUsers(search = search.ifBlank { null }, status = value)
                            }
                        }
                    }
                }

                if (state.users.isEmpty()) {
                    item {
                        Text(
                            if (state.loading) "Loading…" else "No users match.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                items(state.users, key = { it.id }) { user ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.loadAdminUser(user.id)
                            navController.navigate("admin/user/${user.id}")
                        },
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = if (user.is_active) FT.PrimarySoft else FT.Amber.copy(alpha = .15f),
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        user.name.take(1).uppercase().ifBlank { "?" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (user.is_active) FT.Primary else FT.Amber,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user.name.ifBlank { "(no name)" }, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    user.email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Pill(
                                    user.role,
                                    if (user.role == "admin") FT.Purple else FT.Blue,
                                )
                                if (!user.is_active) {
                                    Spacer(Modifier.height(4.dp))
                                    Pill("inactive", FT.Amber)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.AUDIT -> {
                if (state.logs.isEmpty()) {
                    item {
                        Text(
                            if (state.loading) "Loading…" else "No audit entries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.logs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(log.action.replace('_', ' '), style = MaterialTheme.typography.titleMedium)
                            log.details?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                listOfNotNull(log.ip_address, Fmt.prettyDate(log.created_at?.take(10) ?: "")).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun AdminUserScreen(vm: AppViewModel, userId: String, navController: NavHostController) {
    val state by vm.adminState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(userId) { vm.loadAdminUser(userId) }

    val detail = state.detail
    val user = detail?.user ?: AdminUser(id = userId)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BackHeader(user.name.ifBlank { "User" }, { navController.popBackStack() }, user.email) }

        item {
            FinanceCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(user.email, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Joined ${user.created_at?.take(10)?.let { Fmt.prettyDate(it) } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Pill(user.role, if (user.role == "admin") FT.Purple else FT.Blue)
                        if (!user.is_active) {
                            Spacer(Modifier.height(4.dp))
                            Pill("inactive", FT.Amber)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Accounts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(detail?.counts?.accounts?.toString() ?: "—", style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Goals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(detail?.counts?.goals?.toString() ?: "—", style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Last login", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            user.last_login?.take(10)?.let { Fmt.prettyDate(it) } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        val isSelf = user.id == vm.session.userId

        if (isSelf) {
            item {
                Surface(shape = RoundedCornerShape(12.dp), color = FT.Blue.copy(alpha = .12f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, Modifier.size(16.dp), tint = FT.Blue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "This is your own account. The server blocks changing your own role, deactivating it, or deleting it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FT.Blue,
                        )
                    }
                }
            }
        } else {
            item {
                FinanceCard(padding = 0) {
                    TextButton(
                        onClick = { vm.adminSetActive(user, !user.is_active) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy,
                    ) {
                        Text(
                            if (user.is_active) "Deactivate account" else "Activate account",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (user.is_active) FT.Amber else FT.Green,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                    TextButton(
                        onClick = { vm.adminSetRole(user, if (user.role == "admin") "user" else "admin") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy,
                    ) {
                        Text(
                            if (user.role == "admin") "Demote to user" else "Promote to admin",
                            style = MaterialTheme.typography.labelLarge,
                            color = FT.Blue,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy,
                    ) {
                        Text("Delete account…", style = MaterialTheme.typography.labelLarge, color = FT.Red)
                    }
                }
            }
        }

        item { SectionHeader("Recent activity") }
        if (detail?.recent_activity.isNullOrEmpty()) {
            item {
                Text("No recorded activity.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(detail!!.recent_activity, key = { it.id }) { log ->
                Text(
                    "• ${log.action.replace('_', ' ')}" + (log.details?.let { " — $it" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (confirmDelete) {
        FormDialog(
            title = "Delete ${user.email}?",
            onDismiss = { confirmDelete = false; password = "" },
            confirmLabel = "Delete",
            confirmEnabled = password.isNotBlank(),
            onConfirm = {
                vm.adminDeleteUser(user, password) {
                    confirmDelete = false
                    password = ""
                    navController.popBackStack()
                }
            },
        ) {
            Text(
                "This removes the account and all of its data. Enter your own admin password to confirm.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FinanceField(password, { password = it }, "Your password", keyboardType = KeyboardType.Password)
        }
    }
}

@Composable
private fun AdminStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminRowLink(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


