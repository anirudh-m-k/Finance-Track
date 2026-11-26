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
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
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

/**
 * Pot detail — mirrors the web page: balance with an eye toggle, planned amount
 * you can edit inline, deposit / withdraw, edit, delete-with-refund, and the
 * full transaction history.
 */
@Composable
fun PotDetailScreen(
    vm: AppViewModel,
    state: UiState,
    potId: Int,
    navController: NavHostController,
) {
    val pot = state.data.pots.firstOrNull { it.id == potId }

    var revealed by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showTarget by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var deposit by remember { mutableStateOf(false) }
    var withdraw by remember { mutableStateOf(false) }
    var refundAccount by remember { mutableStateOf<com.financetrack.data.Account?>(null) }

    if (pot == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("This pot no longer exists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    BackHeader(pot.name, { navController.popBackStack() })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Edit,
                        "Edit pot",
                        Modifier.size(20.dp).clickable { showEdit = true },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(16.dp))
                    Icon(
                        Icons.Outlined.Delete,
                        "Delete pot",
                        Modifier.size(20.dp).clickable { showDelete = true },
                        tint = FT.Red,
                    )
                }
            }
        }

        item {
            FinanceCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (revealed) "Hide" else "Show",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { revealed = !revealed },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (revealed) Fmt.money(pot.balance) else "••••••",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))

                // Planned amount row (web parity: "+" when unset, value when set)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Planned", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (pot.target_amount != null) FT.PrimarySoft else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { showTarget = true },
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (pot.target_amount == null) {
                                Icon(Icons.Outlined.Add, "Set planned amount", Modifier.size(13.dp), tint = FT.Primary)
                            } else {
                                Text(
                                    if (revealed) Fmt.money(pot.target_amount!!) else "••••",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FT.Primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                pot.target_amount?.takeIf { it > 0 }?.let { target ->
                    Spacer(Modifier.height(10.dp))
                    val progress = (pot.balance / target * 100).coerceIn(0.0, 100.0)
                    ProgressBar((progress / 100).toFloat(), if (progress >= 100) FT.Green else FT.PrimaryLight, height = 10)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (!revealed) "Tap Show to see progress"
                        else if (pot.balance >= target) "Planned amount reached ✓"
                        else "${Fmt.money(target - pot.balance)} more to reach ${Fmt.compact(target)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { deposit = true }, contentPadding = PaddingValues(0.dp)) {
                        Text("Deposit", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                    if (pot.balance > 0) {
                        TextButton(onClick = { withdraw = true }, contentPadding = PaddingValues(0.dp)) {
                            Text("Withdraw", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Transactions (${pot.transactions.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (pot.transactions.isEmpty()) {
            item {
                Text(
                    "No deposits or withdrawals yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(pot.transactions, key = { it.id }) { txn ->
                val isDeposit = txn.type == "deposit"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = (if (isDeposit) FT.Green else FT.Red).copy(alpha = .12f),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isDeposit) Icons.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                                    null,
                                    Modifier.size(15.dp),
                                    tint = if (isDeposit) FT.Green else FT.Red,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (isDeposit) "Deposit" else "Withdrawal",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                listOfNotNull(Fmt.prettyDate(txn.date), txn.account_name, txn.notes).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (revealed) "${if (isDeposit) "+" else "−"}${Fmt.money(txn.amount)}" else "••••",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDeposit) FT.Green else FT.Red,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEdit) PotEditor(vm, pot) { showEdit = false }

    if (showTarget) {
        var value by remember { mutableStateOf(pot.target_amount?.let { trimAmount(it) } ?: "") }
        FormDialog(
            title = "Planned amount",
            onDismiss = { showTarget = false },
            confirmLabel = "Save",
            onConfirm = {
                vm.updatePot(pot.id, PotDraft(pot.name, pot.description, value.toDoubleOrNull())) { showTarget = false }
            },
            destructiveLabel = if (pot.target_amount != null) "Clear" else null,
            onDestructive = {
                vm.updatePot(pot.id, PotDraft(pot.name, pot.description, null)) { showTarget = false }
            },
        ) {
            Text(
                "How much do you intend to keep in ${pot.name}? Shown as a reminder.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FinanceField(
                value,
                { value = it.filter { c -> c.isDigit() || c == '.' } },
                "Amount",
                prefix = "₹",
                keyboardType = KeyboardType.Decimal,
            )
        }
    }

    if (deposit) {
        AmountDialog(
            title = "Deposit to ${pot.name}",
            subtitle = "Moves money from an account into this pot.",
            accounts = state.data.accounts,
            confirmLabel = "Deposit",
            onDismiss = { deposit = false },
            onConfirm = { amount, accountId, notes ->
                vm.depositPot(pot.id, amount, accountId, notes) { deposit = false }
            },
        )
    }

    if (withdraw) {
        AmountDialog(
            title = "Withdraw from ${pot.name}",
            subtitle = "Available: ${Fmt.money(pot.balance)}",
            accounts = state.data.accounts,
            confirmLabel = "Withdraw",
            onDismiss = { withdraw = false },
            onConfirm = { amount, accountId, notes ->
                vm.withdrawPot(pot.id, amount, accountId, notes) { withdraw = false }
            },
        )
    }

    if (showDelete) {
        FormDialog(
            title = "Delete ${pot.name}?",
            onDismiss = { showDelete = false },
            confirmLabel = "Delete",
            confirmEnabled = true,
            onConfirm = {
                vm.deletePot(pot.id, refundAccount?.id)
                showDelete = false
                navController.popBackStack()
            },
        ) {
            Text(
                if (pot.balance > 0)
                    "This pot still holds ${Fmt.money(pot.balance)}. Choose an account to refund it to, or leave empty to discard the balance."
                else "This pot is empty and can be removed safely.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (pot.balance > 0 && state.data.accounts.isNotEmpty()) {
                PickerField(
                    "Refund to",
                    listOf(null) + state.data.accounts,
                    refundAccount,
                    { it?.let { a -> "${a.name} · ${Fmt.money(a.balance)}" } ?: "Don't refund" },
                    { refundAccount = it },
                )
            }
        }
    }
}
