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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.AppEvent
import com.financetrack.data.Dates
import com.financetrack.data.EventExpense
import com.financetrack.data.EventExpenseDraft
import com.financetrack.data.EventDashboard
import com.financetrack.data.EventMath
import com.financetrack.data.EventTransfer
import com.financetrack.ui.theme.FT

private enum class EventTab(val label: String) {
    OVERVIEW("Overview"),
    EXPENSES("Expenses"),
    MEMBERS("Members"),
    BALANCES("Who owes whom"),
    ANALYTICS("Analytics"),
}

private fun eventStatusLabel(status: String): String =
    if (status == "completed") "closed" else status.replaceFirstChar { it.uppercase() }

@Composable
fun EventDetailScreen(
    vm: AppViewModel,
    state: UiState,
    eventId: Int,
    navController: NavHostController,
) {
    val event = state.data.events.firstOrNull { it.id == eventId }
    val analyticsMap by vm.eventDashboards.collectAsStateWithLifecycle()
    val analytics = analyticsMap[eventId]
    var tab by remember { mutableStateOf(EventTab.OVERVIEW) }
    androidx.compose.runtime.LaunchedEffect(eventId) {
        vm.loadEventDetail(eventId)
        vm.loadEventAnalytics(eventId)
    }
    androidx.compose.runtime.LaunchedEffect(tab) {
        if (tab == EventTab.ANALYTICS) vm.loadEventAnalytics(eventId)
    }
    var showEdit by remember { mutableStateOf(false) }
    var showExpenseEditor by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<EventExpense?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf<String?>(null) }
    var showInvite by remember { mutableStateOf(false) }
    var expenseSearch by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf<Int?>(null) }
    var expenseFrom by remember { mutableStateOf("") }
    var expenseTo by remember { mutableStateOf("") }

    if (event == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("This event no longer exists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        BackHeader(event.name, { navController.popBackStack() }, "${event.memberCount} members")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.GroupAdd,
                            "Invite",
                            Modifier.size(20.dp).clickable {
                                showInvite = true
                                vm.createJoinCode(event.id) { result ->
                                    result.onSuccess { inviteCode = it }
                                }
                            },
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(16.dp))
                        Icon(
                            Icons.Outlined.Edit,
                            "Edit event",
                            Modifier.size(20.dp).clickable { showEdit = true },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(16.dp))
                        Icon(
                            Icons.Outlined.Delete,
                            "Delete event",
                            Modifier.size(20.dp).clickable { showDelete = true },
                            tint = FT.Red,
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EventTab.entries.toList()) { entry ->
                        FilterChipMini(entry.label, tab == entry) { tab = entry }
                    }
                }
            }

            if (event.can_update_status || vm.session.userId == event.user_id) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Status", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf("planning", "active", "closed").forEach { status ->
                            FilterChipMini(
                                eventStatusLabel(status),
                                (if (event.status == "completed") "closed" else event.status) == status,
                            ) { vm.updateEventStatus(event.id, status) }
                        }
                    }
                }
            }

            when (tab) {
                EventTab.OVERVIEW -> {
                    item {
                        SecondaryButton("View all expenses", onClick = { tab = EventTab.EXPENSES })
                    }
                    item {
                        FinanceCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text("Total spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Fmt.money(event.totalSpent), style = MaterialTheme.typography.titleLarge, color = FT.Red)
                                }
                                if (event.budget != null) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Fmt.money(event.budget!!), style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("Per member", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Fmt.money(if (event.memberCount == 0) 0.0 else event.totalSpent / event.memberCount),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { tab = EventTab.EXPENSES }) {
                                    Text("View all expenses →", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            event.budget?.takeIf { it > 0 }?.let { budget ->
                                Spacer(Modifier.height(12.dp))
                                val used = (event.totalSpent / budget).coerceIn(0.0, 1.0)
                                ProgressBar(
                                    used.toFloat(),
                                    if (used >= 1.0) FT.Red else if (used >= 0.8) FT.Amber else FT.Green,
                                    height = 10,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${Fmt.money(event.budgetRemaining ?: 0.0)} left of ${Fmt.money(budget)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (event.expenses.isEmpty()) {
                        item {
                            Text(
                                "No expenses yet — add the first one from the Expenses tab.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        item { SectionHeader("By category") }
                        item {
                            FinanceCard {
                                EventMath.categoryBreakdown(event).forEachIndexed { index, (label, amount) ->
                                    HorizontalBarRow(
                                        label = label,
                                        value = Fmt.money(amount),
                                        fraction = if (event.totalSpent > 0) (amount / event.totalSpent).toFloat() else 0f,
                                        color = EventPalette.compose(index),
                                    )
                                }
                            }
                        }

                        item { SectionHeader("Member spending") }
                        item {
                            FinanceCard {
                                Text(
                                    "Paid = money fronted · Share = their portion · Balance = paid − share",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                val rows = analytics?.member_spending?.takeIf { it.isNotEmpty() }?.map {
                                    Triple(it.name, it.paid, it.owed)
                                } ?: EventMath.balances(event).map { Triple(it.name, it.paid, it.share) }
                                rows.forEach { (name, paid, share) ->
                                    val net = paid - share
                                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Paid ${Fmt.money(paid)} · Share ${Fmt.money(share)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                if (net > 0.005) "Gets back ${Fmt.money(net)}" else if (net < -0.005) "Owes ${Fmt.money(-net)}" else "Settled",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (net > 0.005) FT.Green else if (net < -0.005) FT.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                EventTab.EXPENSES -> {
                    val filteredExpenses = event.expenses
                        .filter { expenseCategory == null || it.category_id == expenseCategory }
                        .filter { expenseFrom.isBlank() || it.date >= expenseFrom }
                        .filter { expenseTo.isBlank() || it.date <= expenseTo }
                        .filter {
                            expenseSearch.isBlank() || listOfNotNull(it.merchant, it.note, it.category_id?.let { id -> event.categories.firstOrNull { c -> c.id == id }?.name })
                                .any { value -> value.contains(expenseSearch, ignoreCase = true) }
                        }
                    item {
                        FinanceCard {
                            TextField(
                                value = expenseSearch,
                                onValueChange = { expenseSearch = it },
                                placeholder = { Text("Search merchant, note", style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item { FilterChipMini("All categories", expenseCategory == null) { expenseCategory = null } }
                                items(event.categories) { category ->
                                    FilterChipMini(category.name, expenseCategory == category.id) {
                                        expenseCategory = if (expenseCategory == category.id) null else category.id
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f)) { DateField("From", expenseFrom) { expenseFrom = it } }
                                Box(Modifier.weight(1f)) { DateField("To", expenseTo) { expenseTo = it } }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Filtered total ${Fmt.money(filteredExpenses.sumOf { it.amount })} · ${filteredExpenses.size} expenses",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (filteredExpenses.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().height(240.dp)) {
                                EmptyState(
                                    Icons.Outlined.Group,
                                    if (event.expenses.isEmpty()) "No expenses" else "Nothing matches",
                                    if (event.expenses.isEmpty()) "Log what was spent, who paid, and how it splits." else "Try a different filter.",
                                    actionText = if (event.expenses.isEmpty()) "Add expense" else null,
                                    onAction = if (event.expenses.isEmpty()) ({ showExpenseEditor = true }) else null,
                                )
                            }
                        }
                    } else {
                        items(filteredExpenses.sortedByDescending { it.date }, key = { it.id }) { expense ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth().clickable { editingExpense = expense },
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val category = event.categories.firstOrNull { it.id == expense.category_id }
                                    Box(
                                        Modifier.size(34.dp)
                                            .then(
                                                Modifier.clickable { },
                                            ),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(android.graphics.Color.parseColor(category?.color ?: "#94A3B8")).copy(alpha = .18f),
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    (category?.name ?: "?").take(1),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color(android.graphics.Color.parseColor(category?.color ?: "#94A3B8")),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            expense.merchant?.ifBlank { null } ?: (expense.note ?: category?.name ?: "Expense"),
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                        )
                                        Text(
                                            listOfNotNull(
                                                category?.name,
                                                "paid by " + (event.members.firstOrNull { it.id == expense.paid_by_member_id }?.name ?: "?"),
                                                Fmt.shortDate(expense.date),
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        Fmt.money(expense.amount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                EventTab.MEMBERS -> {
                    item {
                        FinanceCard {
                            Text("Members", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            event.members.forEachIndexed { index, member ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = CircleShape, color = EventPalette.compose(index), modifier = Modifier.size(22.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                member.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(member.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    if (member.is_organizer) Pill("Organizer", FT.Blue)
                                    Icon(
                                        Icons.Outlined.Close,
                                        "Remove ${member.name}",
                                        Modifier.size(16.dp).clickable { vm.removeEventMember(event.id, member.id) },
                                        tint = FT.Red,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            AddMemberRow { name -> vm.addEventMember(event.id, name) }
                        }
                    }

                    item {
                        FinanceCard {
                            Text("Categories", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            event.categories.forEachIndexed { index, category ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(android.graphics.Color.parseColor(category.color)).copy(alpha = .9f),
                                        modifier = Modifier.size(8.dp),
                                    ) {}
                                    Spacer(Modifier.width(8.dp))
                                    Text(category.name, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            AddMemberRow(placeholder = "New category", button = "Add") { name ->
                                vm.addEventCategory(event.id, name, null)
                            }
                        }
                    }
                }

                EventTab.BALANCES -> {
                    val pending = event.settled.filter { !it.is_completed }
                    val completed = event.settled.filter { it.is_completed }

                    item {
                        FinanceCard {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Who owes whom", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Recalculated on the server from every expense and split.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { vm.calculateSettlements(event.id) }) {
                                    Text("Calculate", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (pending.isEmpty() && completed.isEmpty()) {
                        item {
                            Text(
                                "Tap Calculate to work out the minimum transfers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (pending.isNotEmpty()) {
                        item { SectionHeader("Pending transfers") }
                        items(pending, key = { it.id }) { settlement ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FT.Amber.copy(alpha = .10f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${settlement.from_member_name ?: "?"} pays ${settlement.to_member_name ?: "?"}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            Fmt.money(settlement.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FT.Amber,
                                        )
                                    }
                                    TextButton(onClick = { vm.completeSettlement(event.id, settlement.id) }) {
                                        Text("Mark paid", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    if (completed.isNotEmpty()) {
                        item { SectionHeader("Settled") }
                        items(completed, key = { it.id }) { settlement ->
                            Text(
                                "${settlement.from_member_name ?: "?"} paid ${settlement.to_member_name ?: "?"} · ${Fmt.money(settlement.amount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FT.Green,
                            )
                        }
                    }
                }

                EventTab.ANALYTICS -> {
                    if (analytics == null) {
                        item {
                            Text("Loading analytics…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        val summary = analytics.summary
                        item {
                            FinanceCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AnalyticsStat("Spent", Fmt.money(summary.total_spent), Modifier.weight(1f))
                                    AnalyticsStat("Members", summary.member_count.toString(), Modifier.weight(1f))
                                    AnalyticsStat("Avg / member", Fmt.money(summary.avg_per_member), Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(12.dp))
                                Text("${summary.expense_count} expenses · ${summary.pending_settlements} pending settlements", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        item { SectionHeader("Expenses by category") }
                        item {
                            FinanceCard {
                                if (analytics.category_breakdown.isEmpty()) {
                                    Text("No expenses yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    val total = analytics.category_breakdown.sumOf { it.total }.takeIf { it > 0 } ?: 1.0
                                    analytics.category_breakdown.sortedByDescending { it.total }.forEach { row ->
                                        HorizontalBarRow(
                                            label = row.name,
                                            value = "${Fmt.money(row.total)} · ${Fmt.percent(row.total / total * 100)}",
                                            fraction = (row.total / total).toFloat().coerceIn(0f, 1f),
                                            color = runCatching { Color(android.graphics.Color.parseColor(row.color)) }.getOrDefault(FT.Primary),
                                        )
                                    }
                                }
                            }
                        }

                        item { SectionHeader("Daily spending") }
                        item {
                            FinanceCard {
                                if (analytics.daily_spending.size < 2) {
                                    Text("Not enough daily data yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Sparkline(analytics.daily_spending.map { it.total.toFloat() })
                                    Spacer(Modifier.height(8.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(Fmt.shortDate(analytics.daily_spending.first().date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Fmt.shortDate(analytics.daily_spending.last().date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        analytics.budget?.let { budget ->
                            item { SectionHeader("Budget burn") }
                            item {
                                FinanceCard {
                                    Text("${Fmt.money(budget.spent)} of ${Fmt.money(budget.total)}", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(8.dp))
                                    val used = ((budget.percent_used ?: 0.0) / 100).toFloat().coerceIn(0f, 1f)
                                    ProgressBar(used, if (used >= 1f) FT.Red else if (used >= .8f) FT.Amber else FT.Green, height = 10)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "${Fmt.percent(budget.percent_used ?: 0.0)} used · ${Fmt.money(budget.remaining ?: 0.0)} left · daily burn ${Fmt.money(budget.daily_burn)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    budget.projected_total?.let {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Projected total ${Fmt.money(it)}", style = MaterialTheme.typography.labelSmall, color = if (it > budget.total) FT.Red else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        item { SectionHeader("Member contribution") }
                        item {
                            FinanceCard {
                                analytics.member_spending.forEach { member ->
                                    val max = analytics.member_spending.maxOfOrNull { maxOf(it.paid, it.owed) }?.takeIf { it > 0 } ?: 1.0
                                    HorizontalBarRow(
                                        label = "${member.name} · paid",
                                        value = Fmt.money(member.paid),
                                        fraction = (member.paid / max).toFloat().coerceIn(0f, 1f),
                                        color = FT.Primary,
                                    )
                                    HorizontalBarRow(
                                        label = "${member.name} · share",
                                        value = Fmt.money(member.owed),
                                        fraction = (member.owed / max).toFloat().coerceIn(0f, 1f),
                                        color = FT.Amber,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(90.dp)) }
        }

        if (tab == EventTab.EXPENSES) {
            FabOverlay(onAdd = { showExpenseEditor = true }, label = "Add event expense")
        }
    }

    if (showEdit) EventEditor(vm, event) { showEdit = false }

    if (showInvite) {
        FormDialog(
            title = "Invite to ${event.name}",
            onDismiss = { showInvite = false },
            confirmLabel = "Done",
            onConfirm = { showInvite = false },
        ) {
            Text(
                "Share this code. Anyone with a FinanceTrack account can enter it under Events → Join. It works for up to 10 people.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (inviteCode == null) {
                Text("Creating code…", style = MaterialTheme.typography.bodyMedium)
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FT.PrimarySoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        inviteCode!!,
                        style = MaterialTheme.typography.headlineMedium,
                        color = FT.Primary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    )
                }
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete ${event.name}?",
            message = "All members, expenses and settlements for this event are removed. Your personal accounts are untouched.",
            onConfirm = {
                showDelete = false
                vm.deleteEvent(event.id) { navController.popBackStack() }
            },
            onDismiss = { showDelete = false },
        )
    }

    if (showExpenseEditor || editingExpense != null) {
        EventExpenseEditor(vm, event, editingExpense) {
            showExpenseEditor = false
            editingExpense = null
        }
    }
}

@Composable
private fun AddMemberRow(
    placeholder: String = "Name",
    button: String = "Add",
    onAdd: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            FinanceField(value, { value = it }, placeholder)
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = {
            if (value.isNotBlank()) {
                onAdd(value.trim())
                value = ""
            }
        }) { Text(button, color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun EventExpenseEditor(
    vm: AppViewModel,
    event: AppEvent,
    existing: EventExpense?,
    onDismiss: () -> Unit,
) {
    var amount by remember { mutableStateOf(existing?.amount?.let { trimAmount(it) } ?: "") }
    var categoryId by remember { mutableStateOf(existing?.category_id ?: event.categories.firstOrNull()?.id) }
    var paidBy by remember { mutableStateOf(existing?.paid_by_member_id ?: event.members.firstOrNull()?.id ?: 0) }
    var date by remember { mutableStateOf(existing?.date ?: Dates.today()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var merchant by remember { mutableStateOf(existing?.merchant ?: "") }
    var splitType by remember { mutableStateOf(existing?.split_type ?: "equal") }
    var participants by remember {
        mutableStateOf(
            existing?.splits?.map { it.member_id }?.toSet()
                ?: event.members.map { it.id }.toSet(),
        )
    }
    var customAmounts by remember {
        mutableStateOf<Map<Int, String>>(
            existing?.splits?.associate { it.member_id to trimAmount(it.amount) } ?: emptyMap(),
        )
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsed = amount.toDoubleOrNull()
    val customTotal = customAmounts.values.sumOf { it.toDoubleOrNull() ?: 0.0 }
    val valid = parsed != null && parsed > 0 && participants.isNotEmpty() &&
        (splitType != "custom" || kotlin.math.abs(customTotal - (parsed ?: 0.0)) < 0.01)

    FormDialog(
        title = if (existing == null) "Add event expense" else "Edit event expense",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Add" else "Save",
        confirmEnabled = valid,
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            if (parsed != null) {
                val draft = EventExpenseDraft(
                    amount = parsed,
                    categoryId = categoryId,
                    paidByMemberId = paidBy,
                    date = date,
                    note = note.ifBlank { null },
                    merchant = merchant.ifBlank { null },
                    participantIds = participants.toList(),
                    splitType = splitType,
                    customAmounts = customAmounts.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                )
                if (existing == null) vm.addEventExpense(event.id, draft, onDismiss)
                else vm.updateEventExpense(event.id, existing.id, draft, onDismiss)
            }
        },
    ) {
        FinanceField(
            amount,
            { amount = it.filter { c -> c.isDigit() || c == '.' } },
            "Amount",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        PickerField(
            "Category",
            event.categories,
            event.categories.firstOrNull { it.id == categoryId },
            { it.name },
            { categoryId = it.id },
        )
        PickerField("Paid by", event.members, event.members.firstOrNull { it.id == paidBy }, { it.name }, { paidBy = it.id })
        DateField("Date", date) { date = it }
        FinanceField(merchant, { merchant = it }, "Merchant (optional)")
        FinanceField(note, { note = it }, "Note (optional)")

        Text("Split between", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(event.members) { member ->
                FilterChipMini(member.name, participants.contains(member.id)) {
                    participants = if (participants.contains(member.id)) participants - member.id else participants + member.id
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChipMini("Equal", splitType == "equal") { splitType = "equal" }
            FilterChipMini("Custom", splitType == "custom") {
                splitType = "custom"
                if (customAmounts.isEmpty()) {
                    val equal = EventMath.equalSplits(parsed ?: 0.0, participants.toList())
                    customAmounts = equal.mapValues { trimAmount(it.value) }
                }
            }
        }

        if (splitType == "custom") {
            participants.forEach { memberId ->
                val member = event.members.firstOrNull { it.id == memberId } ?: return@forEach
                FinanceField(
                    customAmounts[memberId] ?: "",
                    { customAmounts = customAmounts + (memberId to it.filter { c -> c.isDigit() || c == '.' }) },
                    "${member.name}'s share",
                    prefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                )
            }
            Text(
                "Shares total ${Fmt.money(customTotal)} — must equal the amount.",
                style = MaterialTheme.typography.labelSmall,
                color = if (kotlin.math.abs(customTotal - (parsed ?: 0.0)) < 0.01) FT.Green else FT.Red,
            )
        } else if (parsed != null && participants.isNotEmpty()) {
            val each = EventMath.equalSplits(parsed, participants.toList())
            Text(
                "≈ ${Fmt.money(each.values.firstOrNull() ?: 0.0)} each across ${participants.size} members",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete expense?",
            message = "This removes it from the event and recalculates balances.",
            onConfirm = {
                confirmDelete = false
                vm.deleteEventExpense(event.id, existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Suppress("unused")
private fun unusedTransfer(t: EventTransfer) = t


@Composable
private fun AnalyticsStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
