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
import androidx.compose.material.icons.outlined.Flag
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
import com.financetrack.data.Goal
import com.financetrack.data.GoalDraft
import com.financetrack.ui.theme.FT
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun GoalsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var editing by remember { mutableStateOf<Goal?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var contributeTo by remember { mutableStateOf<Goal?>(null) }
    var withdrawFrom by remember { mutableStateOf<Goal?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackHeader("Goals", { navController.popBackStack() }) }

            if (state.data.goals.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(320.dp)) {
                        EmptyState(
                            Icons.Outlined.Flag,
                            "No goals yet",
                            "Set a target — a trip, an emergency fund, a new laptop — and track progress.",
                            actionText = "Create goal",
                            onAction = { showEditor = true },
                        )
                    }
                }
            }

            items(state.data.goals, key = { it.id }) { goal ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clickable { editing = goal },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    listOfNotNull(
                                        goal.priority.replaceFirstChar { it.uppercase() } + " priority",
                                        if (goal.is_completed) "Completed" else goal.deadline?.let { deadlineLabel(it) },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (goal.is_completed) Pill("Completed", FT.Green)
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                Fmt.money(goal.current_amount),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "of ${Fmt.money(goal.target_amount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                Fmt.percent(goal.progress_percent),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (goal.is_completed) FT.Green else FT.PrimaryLight,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        ProgressBar(
                            (goal.progress_percent / 100).toFloat(),
                            if (goal.is_completed) FT.Green else FT.PrimaryLight,
                            height = 10,
                        )

                        if (!goal.is_completed) {
                            val remaining = goal.target_amount - goal.current_amount
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${Fmt.money(remaining)} to go",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TextButton(onClick = { contributeTo = goal }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Contribute", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                }
                                if (goal.current_amount > 0) {
                                    TextButton(onClick = { withdrawFrom = goal }, contentPadding = PaddingValues(0.dp)) {
                                        Text("Withdraw", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showEditor = true }, label = "Add goal")
    }

    if (showEditor || editing != null) {
        GoalEditor(vm, editing) {
            showEditor = false
            editing = null
        }
    }

    contributeTo?.let { goal ->
        AmountDialog(
            title = "Contribute to ${goal.title}",
            subtitle = "Moves money into this goal and out of the chosen account.",
            accounts = state.data.accounts,
            confirmLabel = "Contribute",
            onDismiss = { contributeTo = null },
            onConfirm = { amount, accountId, notes ->
                vm.contribute(goal.id, amount, accountId, notes) { contributeTo = null }
            },
        )
    }

    withdrawFrom?.let { goal ->
        AmountDialog(
            title = "Withdraw from ${goal.title}",
            subtitle = "Available: ${Fmt.money(goal.current_amount)}",
            accounts = state.data.accounts,
            confirmLabel = "Withdraw",
            onDismiss = { withdrawFrom = null },
            onConfirm = { amount, accountId, notes ->
                vm.withdrawGoal(goal.id, amount, accountId, notes) { withdrawFrom = null }
            },
        )
    }
}

private fun deadlineLabel(iso: String): String {
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val days = ChronoUnit.DAYS.between(LocalDate.now(), date)
    return when {
        days < 0 -> "Overdue by ${-days}d"
        days == 0L -> "Due today"
        days < 45 -> "$days days left"
        else -> Fmt.prettyDate(iso)
    }
}

@Composable
private fun GoalEditor(vm: AppViewModel, existing: Goal?, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var target by remember { mutableStateOf(existing?.target_amount?.let { trimAmount(it) } ?: "") }
    var deadline by remember { mutableStateOf(existing?.deadline ?: LocalDate.now().plusMonths(6).toString()) }
    var priority by remember { mutableStateOf(existing?.priority ?: "medium") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    val parsed = target.toDoubleOrNull()

    FormDialog(
        title = if (existing == null) "New goal" else "Edit goal",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = title.isNotBlank() && parsed != null && parsed > 0,
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            if (parsed != null) {
                val draft = GoalDraft(
                    title = title.trim(),
                    targetAmount = parsed,
                    deadline = deadline,
                    priority = priority,
                    description = description.ifBlank { null },
                )
                if (existing == null) vm.addGoal(draft, onDismiss) else vm.updateGoal(existing.id, draft, onDismiss)
            }
        },
    ) {
        FinanceField(title, { title = it }, "Goal name", placeholder = "Goa trip")
        FinanceField(
            target,
            { target = it.filter { c -> c.isDigit() || c == '.' } },
            "Target amount",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        DateField("Target date", deadline) { deadline = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("low", "medium", "high").forEach { p ->
                FilterChipMini(p.replaceFirstChar { it.uppercase() }, priority == p) { priority = p }
            }
        }
        FinanceField(description, { description = it }, "Notes (optional)", singleLine = false)
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete goal?",
            message = "Contributions linked to accounts are refunded.",
            onConfirm = {
                confirmDelete = false
                vm.deleteGoal(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
