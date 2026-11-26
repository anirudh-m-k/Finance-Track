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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Savings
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.PotDraft
import com.financetrack.data.SavingsPot
import com.financetrack.ui.theme.FT

@Composable
fun PotsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var showEditor by remember { mutableStateOf(false) }
    var depositTo by remember { mutableStateOf<SavingsPot?>(null) }
    var withdrawFrom by remember { mutableStateOf<SavingsPot?>(null) }
    // Amounts are masked until the user asks to see them.
    var revealed by remember { mutableStateOf(false) }

    val pots = state.data.pots.filter { it.is_active }
    val total = pots.sumOf { it.balance }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackHeader("Savings pots", { navController.popBackStack() }) }

            item {
                Surface(shape = RoundedCornerShape(18.dp), color = FT.Primary, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total saved", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .75f))
                            Text(
                                if (revealed) "Hide" else "Show",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = .9f),
                                modifier = Modifier.clickable { revealed = !revealed }.padding(4.dp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (revealed) Fmt.money(total) else "••••••",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Kept aside from your spending money",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = .7f),
                        )
                    }
                }
            }

            if (pots.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        EmptyState(
                            Icons.Outlined.Savings,
                            "No pots yet",
                            "Earmark money for a purpose without touching your main balance.",
                            actionText = "Create pot",
                            onAction = { showEditor = true },
                        )
                    }
                }
            }

            items(pots, key = { it.id }) { pot ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = FT.PrimarySoft, modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Savings, null, Modifier.size(18.dp), tint = FT.Primary)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pot.name, style = MaterialTheme.typography.titleMedium)
                                pot.description?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (pot.target_amount != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = FT.PrimarySoft,
                                    modifier = Modifier.clickable { navController.navigate("pot/${pot.id}") },
                                ) {
                                    Text(
                                        if (revealed) Fmt.compact(pot.target_amount!!) else "•••",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FT.Primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { navController.navigate("pot/${pot.id}") },
                                ) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        "Set planned amount",
                                        Modifier.padding(6.dp).size(14.dp),
                                        tint = FT.Primary,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (revealed) Fmt.money(pot.balance) else "••••••",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        pot.target_amount?.takeIf { it > 0 }?.let { target ->
                            Spacer(Modifier.height(8.dp))
                            val progress = (pot.balance / target * 100).coerceIn(0.0, 100.0)
                            ProgressBar((progress / 100).toFloat(), if (progress >= 100) FT.Green else FT.PrimaryLight)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (!revealed) "Plan set · tap View to see progress"
                                else if (pot.balance >= target) "Planned amount reached ✓"
                                else "${Fmt.money(target - pot.balance)} more to reach ${Fmt.compact(target)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            TextButton(onClick = { depositTo = pot }, contentPadding = PaddingValues(0.dp)) {
                                Text("Deposit", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            }
                            if (pot.balance > 0) {
                                TextButton(onClick = { withdrawFrom = pot }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Withdraw", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            TextButton(onClick = { navController.navigate("pot/${pot.id}") }, contentPadding = PaddingValues(0.dp)) {
                                Text("View", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showEditor = true }, label = "Add pot")
    }

    if (showEditor) {
        PotEditor(vm, null) { showEditor = false }
    }

    depositTo?.let { pot ->
        AmountDialog(
            title = "Deposit to ${pot.name}",
            subtitle = "Moves money from an account into this pot.",
            accounts = state.data.accounts,
            confirmLabel = "Deposit",
            onDismiss = { depositTo = null },
            onConfirm = { amount, accountId, notes ->
                vm.depositPot(pot.id, amount, accountId, notes) { depositTo = null }
            },
        )
    }

    withdrawFrom?.let { pot ->
        AmountDialog(
            title = "Withdraw from ${pot.name}",
            subtitle = "Available: ${Fmt.money(pot.balance)}",
            accounts = state.data.accounts,
            confirmLabel = "Withdraw",
            onDismiss = { withdrawFrom = null },
            onConfirm = { amount, accountId, notes ->
                vm.withdrawPot(pot.id, amount, accountId, notes) { withdrawFrom = null }
            },
        )
    }
}

@Composable
fun PotEditor(vm: AppViewModel, existing: SavingsPot?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var target by remember { mutableStateOf(existing?.target_amount?.let { trimAmount(it) } ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    FormDialog(
        title = if (existing == null) "New pot" else "Edit pot",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = name.isNotBlank(),
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            val draft = PotDraft(
                name = name.trim(),
                description = description.ifBlank { null },
                targetAmount = target.toDoubleOrNull(),
            )
            if (existing == null) vm.addPot(draft, onDismiss) else vm.updatePot(existing.id, draft, onDismiss)
        },
    ) {
        FinanceField(name, { name = it }, "Pot name", placeholder = "Vacation fund")
        FinanceField(description, { description = it }, "Description (optional)")
        FinanceField(
            target,
            { target = it.filter { c -> c.isDigit() || c == '.' } },
            "Planned amount (optional)",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        Text(
            "The planned amount is a reminder of how much you intend to save — it never changes your balance.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete pot?",
            message = if (existing.balance > 0) {
                "It holds ${Fmt.money(existing.balance)}. Delete it from the pot's detail screen to choose where the balance goes."
            } else "This pot is empty and can be removed safely.",
            onConfirm = {
                confirmDelete = false
                vm.deletePot(existing.id, null)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
