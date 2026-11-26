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
import com.financetrack.data.AppEvent
import com.financetrack.data.Dates
import com.financetrack.data.EventExpense
import com.financetrack.data.EventExpenseDraft
import com.financetrack.data.EventMath
import com.financetrack.data.EventTransfer
import com.financetrack.ui.theme.FT

private enum class EventTab(val label: String) {
    OVERVIEW("Overview"),
    EXPENSES("Expenses"),
    MEMBERS("Members"),
    BALANCES("Who owes whom"),
}

@Composable
fun EventDetailScreen(
    vm: AppViewModel,
    state: UiState,
    eventId: Int,
    navController: NavHostController,
) {
    val event = state.data.events.firstOrNull { it.id == eventId }
    var tab by remember { mutableStateOf(EventTab.OVERVIEW) }
    androidx.compose.runtime.LaunchedEffect(eventId) { vm.loadEventDetail(eventId) }
    var showEdit by remember { mutableStateOf(false) }
    var showExpenseEditor by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<EventExpense?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf<String?>(null) }
    var showInvite by remember { mutableStateOf(false) }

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

            when (tab) {
                EventTab.OVERVIEW -> {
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

                        item { SectionHeader("Who paid") }
                        item {
                            FinanceCard {
                                EventMath.balances(event).sortedByDescending { it.paid }.forEach { balance ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = CircleShape, color = Color(android.graphics.Color.parseColor(balance.color)), modifier = Modifier.size(8.dp)) {}
                                        Spacer(Modifier.width(8.dp))
                                        Text(balance.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                        Text(Fmt.money(balance.paid), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }

                EventTab.EXPENSES -> {
                    if (event.expenses.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().height(240.dp)) {
                                EmptyState(
                                    Icons.Outlined.Group,
                                    "No expenses",
                                    "Log what was spent, who paid, and how it splits.",
                                    actionText = "Add expense",
                                    onAction = { showExpenseEditor = true },
                                )
                            }
                        }
                    } else {
                        items(event.expenses.sortedByDescending { it.date }, key = { it.id }) { expense ->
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
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${settlement.from_member_name ?: "?"} → ${settlement.to_member_name ?: "?"}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            Fmt.money(settlement.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
