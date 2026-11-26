package com.financetrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financetrack.data.Insight
import com.financetrack.data.ReportMath
import com.financetrack.ui.theme.FT
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun DashboardScreen(
    vm: AppViewModel,
    state: UiState,
    userName: String?,
    onNavigate: (String) -> Unit,
) {
    val data = state.data
    val summary = data.dashboard?.summary
    val charts = data.dashboard?.charts
    val insights = data.dashboard?.insights.orEmpty()
    // Everything monetary starts hidden; one tap reveals the whole page.
    var hideMoney by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        userName?.substringBefore(' ')?.takeIf { it.isNotBlank() }
                            ?: Fmt.prettyDate(java.time.LocalDate.now().toString()),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Box {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(44.dp).clickable { onNavigate("notifications") },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Notifications, "Notifications", Modifier.size(21.dp))
                        }
                    }
                    if (data.unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = FT.Red,
                            modifier = Modifier.size(18.dp).align(Alignment.TopEnd),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    if (data.unreadCount > 9) "9+" else data.unreadCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hero balance
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = FT.Primary, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Total balance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = .72f),
                        )
                        Text(
                            if (hideMoney) "Show" else "Hide",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = .85f),
                            modifier = Modifier
                                .clickable { hideMoney = !hideMoney }
                                .padding(4.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (hideMoney) "••••••" else Fmt.money(summary?.total_balance ?: 0.0),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .16f)) {
                            Text(
                                if (hideMoney) "Savings rate •••" else "Savings rate ${Fmt.percent(summary?.savings_rate ?: 0.0)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hideMoney) "Saved •••• in pots" else "Saved ${Fmt.money(summary?.savings_pot_total ?: 0.0)} in pots",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = .75f),
                        )
                    }
                }
            }
        }

        // Month stats
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    "Spent this month",
                    if (hideMoney) "••••••" else Fmt.money(summary?.monthly_expenses ?: 0.0),
                    Icons.Outlined.TrendingDown,
                    FT.Red,
                    Modifier.weight(1f),
                )
                StatTile(
                    "Earned this month",
                    if (hideMoney) "••••••" else Fmt.money(summary?.monthly_income ?: 0.0),
                    Icons.Outlined.TrendingUp,
                    FT.Green,
                    Modifier.weight(1f),
                    trailing = {
                        Text(
                            if (hideMoney) "Show" else "Hide",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { hideMoney = !hideMoney }
                                .padding(4.dp),
                        )
                    },
                )
            }
        }

        // Quick actions
        item {
            Column {
                SectionHeader("Manage")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickAction("Accounts", Icons.Outlined.AccountBalance, onNavigate, "accounts", Modifier.weight(1f))
                    QuickAction("Budgets", Icons.Outlined.PieChart, onNavigate, "budgets", Modifier.weight(1f))
                    QuickAction("Goals", Icons.Outlined.Flag, onNavigate, "goals", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickAction("Pots", Icons.Outlined.Savings, onNavigate, "pots", Modifier.weight(1f))
                    QuickAction("Recurring", Icons.Outlined.Repeat, onNavigate, "recurring", Modifier.weight(1f))
                    QuickAction("Calendar", Icons.Outlined.CalendarMonth, onNavigate, "calendar", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickAction("Events", Icons.Outlined.Group, onNavigate, "events", Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Spending breakdown
        val breakdown = charts?.expense_by_category.orEmpty().take(5)
        if (breakdown.isNotEmpty()) {
            item {
                FinanceCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Where money went", style = MaterialTheme.typography.titleLarge)
                        Text(
                            Fmt.monthLabel(YearMonth.now()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(
                            values = breakdown.map { it.total.toFloat() },
                            colors = FT.CategoryColors,
                            modifier = Modifier.size(132.dp),
                            centerValue = if (hideMoney) "••••" else Fmt.compact(breakdown.sumOf { it.total }),
                            centerLabel = "spent",
                            strokeWidth = 26f,
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            breakdown.forEachIndexed { index, slice ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .background(FT.CategoryColors[index % FT.CategoryColors.size], CircleShape),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        slice.category_name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        if (hideMoney) "••••" else Fmt.compact(slice.total),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly trend
        val weekly = charts?.weekly_trend.orEmpty()
        if (weekly.isNotEmpty()) {
            item {
                FinanceCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Last 7 days", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (hideMoney) "••••" else Fmt.money(weekly.sumOf { it.expenses }),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Sparkline(weekly.map { it.expenses.toFloat() })
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weekly.forEach {
                            Text(
                                it.day_name.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Insights
        if (insights.isNotEmpty()) {
            item { SectionHeader("Insights") }
            items(insights) { insight -> InsightCard(insight) }
        }

        // Recent transactions
        val recent = (data.expenses.map { Triple(it.date, it.merchant ?: it.category_name ?: "Expense", it.amount) } +
            data.income.map { Triple(it.date, it.source.ifBlank { "Income" }, -it.amount) })
            .sortedByDescending { it.first }
            .take(5)

        if (recent.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader("Recent")
                    Text(
                        "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigate("expenses") },
                    )
                }
            }
            item {
                FinanceCard(padding = 6) {
                    recent.forEach { (date, label, signedAmount) ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = (if (signedAmount < 0) FT.Green else FT.Red).copy(alpha = .12f),
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (signedAmount < 0) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                                        null,
                                        Modifier.size(16.dp),
                                        tint = if (signedAmount < 0) FT.Green else FT.Red,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    Fmt.prettyDate(date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hideMoney) {
                                Text("••••", style = MaterialTheme.typography.titleMedium)
                            } else {
                                AmountText(kotlin.math.abs(signedAmount), isIncome = signedAmount < 0)
                            }
                        }
                    }
                }
            }
        }

        if (data.expenses.isEmpty() && data.income.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().height(260.dp)) {
                    EmptyState(
                        Icons.Outlined.AccountBalanceWallet,
                        "Nothing here yet",
                        "Add your first expense to see your dashboard come alive.",
                        actionText = "Add expense",
                        onAction = { onNavigate("add_expense") },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        hour < 21 -> "Good evening"
        else -> "Good night"
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = tint.copy(alpha = .12f), modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, Modifier.size(15.dp), tint = tint)
                    }
                }
                trailing?.invoke()
            }
            Spacer(Modifier.height(10.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    onNavigate: (String) -> Unit,
    route: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.clickable { onNavigate(route) },
    ) {
        Column(
            Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(7.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun InsightCard(insight: Insight) {
    val (tint, icon) = when (insight.type) {
        "warning" -> FT.Amber to Icons.Outlined.TrendingDown
        "success" -> FT.Green to Icons.Outlined.TrendingUp
        else -> FT.Blue to Icons.Outlined.PieChart
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = .08f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = tint.copy(alpha = .15f), modifier = Modifier.size(30.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(15.dp), tint = tint)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(insight.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    insight.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
