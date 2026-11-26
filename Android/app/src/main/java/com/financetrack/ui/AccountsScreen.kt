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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.financetrack.data.Account
import com.financetrack.data.AccountDraft
import com.financetrack.ui.theme.FT

private val ACCOUNT_TYPES = listOf("bank", "cash", "credit_card", "upi", "wallet", "investment")

private fun typeLabel(type: String) = when (type) {
    "bank" -> "Bank"
    "cash" -> "Cash"
    "credit_card" -> "Credit card"
    "upi" -> "UPI"
    "wallet" -> "Wallet"
    "investment" -> "Investment"
    else -> type.replaceFirstChar { it.uppercase() }
}

private fun typeColor(type: String) = when (type) {
    "bank" -> FT.Blue
    "cash" -> FT.Green
    "credit_card" -> FT.Purple
    "upi" -> FT.Cyan
    "wallet" -> FT.Amber
    else -> FT.PrimaryLight
}

@Composable
fun AccountsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var editor by remember { mutableStateOf<Account?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showTransfer by remember { mutableStateOf(false) }
    // Amounts stay masked until the user asks to see them.
    var revealed by remember { mutableStateOf(false) }

    val accounts = state.data.accounts
    val total = accounts.sumOf { it.balance }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackHeader("Accounts", { navController.popBackStack() }) }

            item {
                Surface(shape = RoundedCornerShape(18.dp), color = FT.Primary, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Across ${accounts.size} accounts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = .75f),
                            )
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
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            onClick = { showTransfer = true },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Outlined.SwapHoriz, null, Modifier.size(16.dp), tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Transfer between accounts", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        EmptyState(
                            Icons.Outlined.AccountBalance,
                            "No accounts yet",
                            "Add a bank account, wallet or credit card to track balances.",
                            actionText = "Add account",
                            onAction = { showEditor = true },
                        )
                    }
                }
            }

            items(accounts, key = { it.id }) { account ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            Modifier.clickableTo { editor = account },
                        ),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = typeColor(account.type).copy(alpha = .14f), modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.AccountBalance, null, Modifier.size(18.dp), tint = typeColor(account.type))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(account.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                listOfNotNull(typeLabel(account.type), account.institution).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (revealed) Fmt.money(account.balance) else "••••••",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (account.balance < 0) FT.Red else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showEditor = true }, label = "Add account")
    }

    if (showEditor || editor != null) {
        AccountEditor(vm, editor) {
            showEditor = false
            editor = null
        }
    }

    if (showTransfer) {
        TransferDialog(vm, accounts) { showTransfer = false }
    }
}

private fun Modifier.clickableTo(block: () -> Unit): Modifier = this.clickable(onClick = block)

@Composable
private fun AccountEditor(vm: AppViewModel, existing: Account?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "bank") }
    var balance by remember { mutableStateOf(existing?.balance?.let { trimAmount(it) } ?: "") }
    var institution by remember { mutableStateOf(existing?.institution ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    FormDialog(
        title = if (existing == null) "Add account" else "Edit account",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = name.isNotBlank(),
        busy = false,
        destructiveLabel = if (existing != null) "Remove" else null,
        onDestructive = if (existing != null) ({ confirmDelete = true }) else null,
        onConfirm = {
            val draft = AccountDraft(
                name = name.trim(),
                type = type,
                balance = balance.toDoubleOrNull() ?: 0.0,
                institution = institution.ifBlank { null },
            )
            if (existing == null) vm.addAccount(draft, onDismiss) else vm.updateAccount(existing.id, draft, onDismiss)
        },
    ) {
        FinanceField(name, { name = it }, "Account name", placeholder = "HDFC Savings")
        PickerField("Type", ACCOUNT_TYPES, type, { typeLabel(it) }, { type = it })
        FinanceField(
            balance,
            { balance = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
            "Current balance",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        FinanceField(institution, { institution = it }, "Bank / institution (optional)")
        Text(
            "Balances update automatically as you add expenses and income linked to this account.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Remove account?",
            message = "Transactions keep their history. The account is hidden from new entries.",
            confirmLabel = "Remove",
            onConfirm = {
                confirmDelete = false
                vm.deleteAccount(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun TransferDialog(vm: AppViewModel, accounts: List<Account>, onDismiss: () -> Unit) {
    var from by remember { mutableStateOf(accounts.firstOrNull()) }
    var to by remember { mutableStateOf(accounts.getOrNull(1)) }
    var amount by remember { mutableStateOf("") }
    val parsed = amount.toDoubleOrNull()
    val valid = parsed != null && parsed > 0 && from != null && to != null && from != to

    FormDialog(
        title = "Transfer",
        onDismiss = onDismiss,
        confirmLabel = "Transfer",
        confirmEnabled = valid,
        onConfirm = {
            if (valid) vm.transfer(from!!.id, to!!.id, parsed!!, onDismiss)
        },
    ) {
        PickerField("From", accounts, from, { it.name }, { from = it })
        PickerField("To", accounts, to, { it.name }, { to = it })
        FinanceField(
            amount,
            { amount = it.filter { c -> c.isDigit() || c == '.' } },
            "Amount",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )
        if (from != null && to != null && from == to) {
            InfoBanner("Choose two different accounts.", FT.Red)
        }
        if (from != null && parsed != null && parsed > from!!.balance) {
            InfoBanner("Balance in ${from!!.name} is ${Fmt.money(from!!.balance)}.", FT.Amber)
        }
    }
}
