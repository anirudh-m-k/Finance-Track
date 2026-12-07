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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financetrack.data.Expense
import com.financetrack.data.ExpenseDraft
import com.financetrack.ui.theme.FT
import java.time.YearMonth

private val PAYMENT_METHODS = listOf("Cash", "UPI", "Credit Card", "Debit Card", "Net Banking", "Wallet", "Cheque")

@Composable
fun ExpensesScreen(vm: AppViewModel, state: UiState) {
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<Int?>(null) }
    var paymentFilter by remember { mutableStateOf<String?>(null) }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Expense?>(null) }

    val all = state.data.expenses
    val filtered = all
        .filter { categoryFilter == null || it.category_id == categoryFilter }
        .filter { paymentFilter == null || it.payment_method == paymentFilter }
        .filter { dateFrom.isBlank() || it.date >= dateFrom }
        .filter { dateTo.isBlank() || it.date <= dateTo }
        .filter {
            search.isBlank() ||
                (it.merchant ?: "").contains(search, ignoreCase = true) ||
                (it.category_name ?: "").contains(search, ignoreCase = true) ||
                (it.notes ?: "").contains(search, ignoreCase = true)
        }

    val filtersActive = search.isNotBlank() || categoryFilter != null || paymentFilter != null || dateFrom.isNotBlank() || dateTo.isNotBlank()
    val filteredTotal = filtered.sumOf { it.amount }
    val grouped = filtered.groupBy { runCatching { YearMonth.from(java.time.LocalDate.parse(it.date)) }.getOrNull() }
        .toSortedMap(compareByDescending { it ?: YearMonth.of(1970, 1) })

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Expenses", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            if (filtersActive) "${filtered.size} of ${all.size} entries" else "${all.size} entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                if (filtersActive) "Filtered" else "This month",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                Fmt.money(if (filtersActive) filteredTotal else all.filter {
                                    runCatching { YearMonth.from(java.time.LocalDate.parse(it.date)) }.getOrNull() == YearMonth.now()
                                }.sumOf { it.amount }),
                                style = MaterialTheme.typography.titleMedium,
                                color = FT.Red,
                            )
                        }
                    }
                }
            }

            item {
                TextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search merchant, category, notes", style = MaterialTheme.typography.bodyMedium) },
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
            }

            item {
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChipMini("All", categoryFilter == null) { categoryFilter = null }
                    }
                    items(state.data.expenseCategories.size) { index ->
                        val cat = state.data.expenseCategories[index]
                        FilterChipMini(cat.name, categoryFilter == cat.id) {
                            categoryFilter = if (categoryFilter == cat.id) null else cat.id
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChipMini("All methods", paymentFilter == null) { paymentFilter = null } }
                    items(PAYMENT_METHODS) { method ->
                        FilterChipMini(method, paymentFilter == method) {
                            paymentFilter = if (paymentFilter == method) null else method
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { DateField("From", dateFrom) { dateFrom = it } }
                    Box(Modifier.weight(1f)) { DateField("To", dateTo) { dateTo = it } }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(320.dp)) {
                        EmptyState(
                            Icons.Outlined.Search,
                            if (all.isEmpty()) "No expenses yet" else "Nothing matches",
                            if (all.isEmpty()) "Track spending in seconds — add your first expense." else "Try a different search or filter.",
                            actionText = if (all.isEmpty()) "Add expense" else null,
                            onAction = if (all.isEmpty()) ({ showEditor = true }) else null,
                        )
                    }
                }
            }

            grouped.forEach { (month, items) ->
                item(key = "h-${month?.toString() ?: "none"}") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            month?.let { Fmt.monthLabel(it) } ?: "Earlier",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            Fmt.money(items.sumOf { it.amount }),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(items, key = { "e-${it.id}" }) { expense ->
                    ExpenseRow(expense) {
                        editing = expense
                    }
                }
            }
        }

        FabOverlay(onAdd = { showEditor = true })
    }

    if (showEditor || editing != null) {
        ExpenseEditorDialog(
            vm = vm,
            state = state,
            existing = editing,
            onDismiss = {
                showEditor = false
                editing = null
            },
        )
    }
}

@Composable
fun ExpenseRow(expense: Expense, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .background(FT.CategoryColors[(expense.category_id ?: 0) % FT.CategoryColors.size].copy(alpha = .14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (expense.merchant ?: expense.category_name ?: "E").take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = FT.CategoryColors[(expense.category_id ?: 0) % FT.CategoryColors.size],
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    expense.merchant?.ifBlank { expense.category_name ?: "Expense" } ?: (expense.category_name ?: "Expense"),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        expense.category_name,
                        expense.payment_method,
                        Fmt.shortDate(expense.date),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            AmountText(expense.amount, isIncome = false)
        }
    }
}

@Composable
fun ExpenseEditorDialog(
    vm: AppViewModel,
    state: UiState,
    existing: Expense?,
    onDismiss: () -> Unit,
) {
    var amount by remember { mutableStateOf(existing?.amount?.let { trimAmount(it) } ?: "") }
    var merchant by remember { mutableStateOf(existing?.merchant ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: com.financetrack.data.Dates.today()) }
    var category by remember {
        mutableStateOf(state.data.expenseCategories.firstOrNull { it.id == existing?.category_id })
    }
    var method by remember { mutableStateOf(existing?.payment_method ?: "UPI") }
    var account by remember {
        mutableStateOf(state.data.accounts.firstOrNull { it.id == existing?.account_id })
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val parsed = amount.toDoubleOrNull()
    val valid = parsed != null && parsed > 0

    FormDialog(
        title = if (existing == null) "Add expense" else "Edit expense",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Add" else "Save",
        confirmEnabled = valid,
        busy = state.busy,
        destructiveLabel = if (existing != null) "Delete" else null,
        onDestructive = if (existing != null) {
            { confirmDelete = true }
        } else null,
        onConfirm = {
            if (valid) {
                val draft = ExpenseDraft(
                    amount = parsed!!,
                    date = date,
                    categoryId = category?.id,
                    paymentMethod = method,
                    accountId = account?.id,
                    merchant = merchant.ifBlank { null },
                    notes = notes.ifBlank { null },
                )
                if (existing == null) vm.addExpense(draft, onDismiss) else vm.updateExpense(existing.id, draft, onDismiss)
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                FinanceField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Amount",
                    prefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                )
            }
            TextButton(onClick = { showCalculator = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Outlined.Calculate, "Open calculator", Modifier.size(20.dp))
            }
        }
        FinanceField(merchant, { merchant = it }, "Merchant (optional)", placeholder = "Swiggy, Big Bazaar…")
        DateField("Date", date) { date = it }
        PickerField(
            "Category",
            state.data.expenseCategories,
            category,
            { it.name },
            { category = it },
        )
        PickerField("Payment method", PAYMENT_METHODS, method, { it }, { method = it })
        PickerField(
            "Account (optional)",
            listOf(null) + state.data.accounts,
            account,
            { it?.let { a -> "${a.name} · ${Fmt.money(a.balance)}" } ?: "Don't link an account" },
            { account = it },
        )
        if (account != null && valid) {
            InfoBanner("${Fmt.money(parsed ?: 0.0)} will be deducted from ${account!!.name}.", FT.Amber)
        }
        FinanceField(notes, { notes = it }, "Notes (optional)")
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete expense?",
            message = "This will restore ${Fmt.money(existing.amount)} to the linked account.",
            onConfirm = {
                confirmDelete = false
                vm.deleteExpense(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (showCalculator) {
        CalculatorDialog(
            initial = amount,
            onDismiss = { showCalculator = false },
            onUse = { value -> amount = value; showCalculator = false },
        )
    }
}

fun trimAmount(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
fun FilterChipMini(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun FabOverlay(onAdd: () -> Unit, label: String = "Add") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(20.dp)
                .size(56.dp)
                .clickable { onAdd() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
