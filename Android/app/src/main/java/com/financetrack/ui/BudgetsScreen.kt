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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PieChart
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.Budget
import com.financetrack.data.BudgetDraft
import com.financetrack.ui.theme.FT
import java.time.YearMonth

@Composable
fun BudgetsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var editing by remember { mutableStateOf<Budget?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackHeader("Budgets", { navController.popBackStack() }, Fmt.monthLabel(YearMonth.now())) }

            val totals = state.data.budgets.firstOrNull { it.category_id == null }
            if (totals != null) {
                item {
                    FinanceCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Overall budget", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${Fmt.money(state.data.budgets.first { it.category_id == null }.spent)} of ${Fmt.money(totals.amount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                Fmt.percent(totals.utilization),
                                style = MaterialTheme.typography.titleLarge,
                                color = utilizationColor(totals.utilization),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        ProgressBar(
                            fraction = (totals.utilization / 100).toFloat(),
                            color = utilizationColor(totals.utilization),
                            height = 10,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${Fmt.money(totals.remaining)} left this month",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state.data.budgets.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        EmptyState(
                            Icons.Outlined.PieChart,
                            "No budgets yet",
                            "Set a monthly limit per category and get warned before you overspend.",
                            actionText = "Create budget",
                            onAction = { showEditor = true },
                        )
                    }
                }
            }

            items(state.data.budgets.filter { it.category_id != null }, key = { it.id }) { budget ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clickable { editing = budget },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(budget.category_name ?: "Category", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${Fmt.money(budget.spent)} of ${Fmt.money(budget.amount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Fmt.percent(budget.utilization),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = utilizationColor(budget.utilization),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (budget.utilization >= budget.alert_threshold) {
                                    Pill("Alert", FT.Red)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ProgressBar((budget.utilization / 100).toFloat(), utilizationColor(budget.utilization))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${Fmt.money(budget.remaining)} remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showEditor = true }, label = "Add budget")
    }

    if (showEditor || editing != null) {
        BudgetEditor(vm, state, editing) {
            showEditor = false
            editing = null
        }
    }
}

private fun utilizationColor(utilization: Double) = when {
    utilization >= 80 -> FT.Red
    utilization >= 60 -> FT.Amber
    else -> FT.Green
}

@Composable
private fun BudgetEditor(
    vm: AppViewModel,
    state: UiState,
    existing: Budget?,
    onDismiss: () -> Unit,
) {
    val ym = YearMonth.now()
    var category by remember {
        mutableStateOf(state.data.expenseCategories.firstOrNull { it.id == existing?.category_id })
    }
    var amount by remember { mutableStateOf(existing?.amount?.let { trimAmount(it) } ?: "") }
    var period by remember { mutableStateOf(existing?.period ?: "monthly") }
    var threshold by remember { mutableStateOf(existing?.alert_threshold ?: 80) }
    var confirmDelete by remember { mutableStateOf(false) }
    val parsed = amount.toDoubleOrNull()

    FormDialog(
        title = if (existing == null) "New budget" else "Edit budget",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = parsed != null && parsed > 0,
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            if (parsed != null) {
                val draft = BudgetDraft(
                    categoryId = category?.id,
                    amount = parsed,
                    period = period,
                    month = existing?.month ?: ym.monthValue,
                    year = existing?.year ?: ym.year,
                    alertThreshold = threshold,
                )
                if (existing == null) vm.addBudget(draft, onDismiss) else vm.updateBudget(existing.id, draft, onDismiss)
            }
        },
    ) {
        PickerField(
            "Applies to",
            listOf(null) + state.data.expenseCategories,
            category,
            { it?.name ?: "Overall (all spending)" },
            { category = it },
        )
        FinanceField(
            amount,
            { amount = it.filter { c -> c.isDigit() || c == '.' } },
            "Limit",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("weekly", "monthly").forEach { p ->
                FilterChipMini(p.replaceFirstChar { it.uppercase() }, period == p) { period = p }
            }
        }
        Text("Alert me at", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 70, 80, 90).forEach { t ->
                FilterChipMini("$t%", threshold == t) { threshold = t }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "A budget must be unique per category, period and month — the server rejects duplicates.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete budget?",
            message = "Your expenses are not affected.",
            onConfirm = {
                confirmDelete = false
                vm.deleteBudget(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
