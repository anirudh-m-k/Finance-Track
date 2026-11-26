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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Repeat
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.Dates
import com.financetrack.data.Recurring
import com.financetrack.data.RecurringDraft
import com.financetrack.ui.theme.FT

private val FREQUENCIES = listOf("daily", "weekly", "monthly", "quarterly", "yearly")

private fun frequencyLabel(f: String) = when (f) {
    "daily" -> "Every day"
    "weekly" -> "Every week"
    "monthly" -> "Every month"
    "quarterly" -> "Every 3 months"
    "yearly" -> "Every year"
    else -> f
}

@Composable
fun RecurringScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var filter by remember { mutableStateOf("all") }
    var editing by remember { mutableStateOf<Recurring?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val items = state.data.recurring.filter { filter == "all" || it.type == filter }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackHeader("Recurring", { navController.popBackStack() }, "Rent, subscriptions, salary") }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("all", "expense", "income")) { f ->
                        FilterChipMini(f.replaceFirstChar { it.uppercase() }, filter == f) { filter = f }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        EmptyState(
                            Icons.Outlined.Repeat,
                            "Nothing scheduled",
                            "Add rent, subscriptions or salary so they're logged automatically.",
                            actionText = "Add recurring",
                            onAction = { showEditor = true },
                        )
                    }
                }
            }

            items(items, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clickable { editing = item },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    listOfNotNull(
                                        frequencyLabel(item.frequency),
                                        item.category_name,
                                        item.account_name,
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${if (item.type == "income") "+" else "−"}${Fmt.money(item.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (item.type == "income") FT.Green else FT.Red,
                                )
                                if (item.is_paused) Pill("Paused", FT.Amber)
                                else if (!item.is_active) Pill("Inactive", FT.TextSecondary)
                                else Pill("Active", FT.Green)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Next: ${Fmt.prettyDate(item.next_due_date)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(
                                onClick = { vm.toggleRecurringPause(item.id) },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    if (item.is_paused) "Resume" else "Pause",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(
                                onClick = { vm.skipRecurring(item.id) },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    "Skip next",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showEditor = true }, label = "Add recurring")
    }

    if (showEditor || editing != null) {
        RecurringEditor(vm, state, editing) {
            showEditor = false
            editing = null
        }
    }
}

@Composable
private fun RecurringEditor(
    vm: AppViewModel,
    state: UiState,
    existing: Recurring?,
    onDismiss: () -> Unit,
) {
    var type by remember { mutableStateOf(existing?.type ?: "expense") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amount by remember { mutableStateOf(existing?.amount?.let { trimAmount(it) } ?: "") }
    var frequency by remember { mutableStateOf(existing?.frequency ?: "monthly") }
    var category by remember { mutableStateOf(state.data.categories.firstOrNull { it.id == existing?.category_id }) }
    var account by remember { mutableStateOf(state.data.accounts.firstOrNull { it.id == existing?.account_id }) }
    var startDate by remember { mutableStateOf(existing?.start_date ?: Dates.today()) }
    var autoAdd by remember { mutableStateOf(existing?.auto_add ?: true) }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsed = amount.toDoubleOrNull()
    val categories = if (type == "income") state.data.incomeCategories else state.data.expenseCategories

    FormDialog(
        title = if (existing == null) "New recurring item" else "Edit recurring item",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = title.isNotBlank() && parsed != null && parsed > 0,
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            if (parsed != null) {
                val draft = RecurringDraft(
                    type = type,
                    title = title.trim(),
                    amount = parsed,
                    categoryId = category?.id,
                    frequency = frequency,
                    accountId = account?.id,
                    startDate = startDate,
                    autoAdd = autoAdd,
                )
                if (existing == null) vm.addRecurring(draft, onDismiss) else vm.updateRecurring(existing.id, draft, onDismiss)
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChipMini("Expense", type == "expense") { type = "expense"; category = null }
            FilterChipMini("Income", type == "income") { type = "income"; category = null }
        }
        FinanceField(title, { title = it }, "Title", placeholder = "Netflix, House rent…")
        FinanceField(
            amount,
            { amount = it.filter { c -> c.isDigit() || c == '.' } },
            "Amount",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        PickerField("Frequency", FREQUENCIES, frequency, { frequencyLabel(it) }, { frequency = it })
        PickerField("Category", categories, category, { it.name }, { category = it })
        PickerField(
            "Account (optional)",
            listOf(null) + state.data.accounts,
            account,
            { it?.name ?: "Don't link an account" },
            { account = it },
        )
        DateField("Starts on", startDate) { startDate = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChipMini(if (autoAdd) "Auto-add on" else "Auto-add off", autoAdd) { autoAdd = !autoAdd }
            Text(
                "Creates the transaction automatically when due.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete recurring item?",
            message = "Already-logged transactions stay in your history.",
            onConfirm = {
                confirmDelete = false
                vm.deleteRecurring(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
