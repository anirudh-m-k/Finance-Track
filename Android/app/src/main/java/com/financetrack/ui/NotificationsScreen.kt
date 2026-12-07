package com.financetrack.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsNone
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.AppNotification
import com.financetrack.ui.theme.FT

@Composable
fun NotificationsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    val items = state.data.notifications.sortedByDescending { it.id }
    var showClear by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackHeader("Notifications", { navController.popBackStack() })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (items.any { !it.is_read }) {
                        TextButton(onClick = { vm.markAllNotificationsRead() }) {
                            Text("Mark all read", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { showClear = true }) {
                            Text("Clear all", style = MaterialTheme.typography.labelLarge, color = FT.Red)
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().height(300.dp)) {
                    EmptyState(
                        Icons.Outlined.NotificationsNone,
                        "You're all caught up",
                        "Budget alerts, due reminders and summaries will appear here.",
                    )
                }
            }
        }

        items(items, key = { it.id }) { notification ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().clickable { vm.markNotificationRead(notification.id) },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .padding(top = 6.dp)
                            .background(
                                if (notification.is_read) Color.Transparent else FT.Primary,
                                CircleShape,
                            ),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            notification.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (notification.is_read) FontWeight.Normal else FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            notification.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            notification.created_at?.let { Fmt.prettyDate(it.take(10)) } ?: typeLabel(notification.type),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.Outlined.Delete,
                        "Delete notification",
                        Modifier.size(16.dp).clickable { vm.deleteNotification(notification.id) },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showClear) {
        ConfirmDialog(
            title = "Clear all notifications?",
            message = "Every notification will be deleted from your account. This cannot be undone.",
            confirmLabel = "Clear all",
            onConfirm = {
                showClear = false
                vm.deleteAllNotifications()
            },
            onDismiss = { showClear = false },
        )
    }
}

private fun typeLabel(type: String) = when (type) {
    "budget_exceeded" -> "Budget alert"
    "emi_due" -> "Due reminder"
    "weekly_summary" -> "Weekly summary"
    "monthly_summary" -> "Monthly summary"
    "salary_credited" -> "Income"
    else -> "Update"
}
