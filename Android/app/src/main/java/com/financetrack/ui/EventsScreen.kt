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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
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
import com.financetrack.data.EventDraft
import com.financetrack.data.JoinPreview
import com.financetrack.ui.theme.FT
import java.time.LocalDate

private val EVENT_STATUS = listOf("planning", "active", "closed")

private fun statusColor(status: String) = when (status) {
    "active" -> FT.Primary
    "closed", "completed" -> FT.Green
    "archived" -> FT.TextSecondary
    else -> FT.Amber
}

private fun statusLabel(status: String) =
    if (status == "completed") "Closed" else status.replaceFirstChar { it.uppercase() }

private fun eventDates(event: AppEvent): String {
    val start = event.start_date?.let { Fmt.prettyDate(it) }
    val end = event.end_date?.let { Fmt.prettyDate(it) }
    return when {
        start != null && end != null -> "$start – $end"
        start != null -> "From $start"
        end != null -> "Until $end"
        else -> "No dates"
    }
}

@Composable
fun EventsScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    val events = state.data.events

    Box(Modifier.fillMaxSize()) {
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
                        BackHeader(
                            "Events",
                            { navController.popBackStack() },
                            "Group trips & shared spending",
                        )
                    }
                    TextButton(onClick = { showJoin = true }) {
                        Text("Join", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (events.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(320.dp)) {
                        EmptyState(
                            Icons.Outlined.Group,
                            "No events yet",
                            "Track a trip or a shared bill: add members, log who paid, and see exactly who owes whom.",
                            actionText = "Create event",
                            onAction = { showCreate = true },
                        )
                    }
                }
            }

            items(events, key = { it.id }) { event ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clickable { navController.navigate("event/${event.id}") },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(event.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    eventDates(event),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Pill(statusLabel(event.status), statusColor(event.status))
                                event.join_code?.takeIf { it.isNotBlank() }?.let { code ->
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Code $code",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Fmt.money(event.totalSpent), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Members", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${event.memberCount}", style = MaterialTheme.typography.titleMedium)
                            }
                            if (event.budget != null) {
                                Column(Modifier.weight(1f)) {
                                    Text("Budget left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Fmt.money(event.budgetRemaining ?: 0.0),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if ((event.budgetRemaining ?: 0.0) < 0) FT.Red else FT.Green,
                                    )
                                }
                            }
                        }

                        event.budget?.takeIf { it > 0 }?.let { budget ->
                            Spacer(Modifier.height(10.dp))
                            val used = (event.totalSpent / budget).coerceIn(0.0, 1.0)
                            ProgressBar(
                                used.toFloat(),
                                if (used >= 1.0) FT.Red else if (used >= 0.8) FT.Amber else FT.Green,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${Fmt.money(event.totalSpent)} of ${Fmt.money(budget)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FabOverlay(onAdd = { showCreate = true }, label = "Create event")
    }

    if (showCreate) {
        EventEditor(vm, null) { showCreate = false }
    }

    if (showJoin) {
        JoinEventDialog(
            vm = vm,
            onDismiss = { showJoin = false },
            onJoined = { eventId ->
                showJoin = false
                navController.navigate("event/$eventId")
            },
        )
    }
}

@Composable
private fun JoinEventDialog(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onJoined: (Int) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<JoinPreview?>(null) }
    var selectedMember by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (preview == null) "Join an event" else "Join ${preview!!.event.name}",
        onDismiss = onDismiss,
        confirmLabel = if (preview == null) "Check code" else "Join event",
        confirmEnabled = !busy && if (preview == null) code.isNotBlank() else true,
        busy = busy,
        onConfirm = {
            error = null
            if (preview == null) {
                busy = true
                vm.previewJoinCode(code) { result ->
                    busy = false
                    result.onSuccess { data ->
                        preview = data
                        if (data.already_joined) onJoined(data.event.id)
                    }.onFailure { error = it.message ?: "Could not check the code" }
                }
            } else {
                busy = true
                vm.joinByCode(code, selectedMember) { result ->
                    busy = false
                    result.onSuccess { event -> onJoined(event.id) }
                        .onFailure { error = it.message ?: "Could not join the event" }
                }
            }
        },
    ) {
        if (preview == null) {
            Text(
                "Ask the organiser for their 6-character code.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FinanceField(code, { code = it.uppercase().take(8) }, "Event code", placeholder = "ABC123")
        } else {
            Text(
                "Are you already on the member list?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChipMini("No — add me as a new member", selectedMember == null) { selectedMember = null }
            preview!!.members.forEach { member ->
                FilterChipMini(member.name, selectedMember == member.id) { selectedMember = member.id }
            }
            Text(
                "Choosing your name keeps your existing expenses and balance linked to you.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = FT.Red) }
    }
}

@Composable
fun EventEditor(vm: AppViewModel, existing: AppEvent?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var startDate by remember { mutableStateOf(existing?.start_date ?: Dates.today()) }
    var hasEnd by remember { mutableStateOf(existing?.end_date != null) }
    var endDate by remember { mutableStateOf(existing?.end_date ?: LocalDate.now().plusDays(3).toString()) }
    var budget by remember { mutableStateOf(existing?.budget?.let { trimAmount(it) } ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: "active") }
    var memberInput by remember { mutableStateOf("") }
    var members by remember {
        mutableStateOf(existing?.members?.map { it.name }?.toMutableList() ?: mutableListOf<String>())
    }

    FormDialog(
        title = if (existing == null) "New event" else "Edit event",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Create" else "Save",
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            val draft = EventDraft(
                name = name.trim(),
                description = description.ifBlank { null },
                startDate = startDate,
                endDate = if (hasEnd) endDate else null,
                budget = budget.toDoubleOrNull(),
                status = status,
                members = members,
            )
            if (existing == null) vm.addEvent(draft, onDismiss) else vm.updateEvent(existing.id, draft, onDismiss)
        },
    ) {
        FinanceField(name, { name = it }, "Event name", placeholder = "Goa trip 2026")
        FinanceField(description, { description = it }, "Description (optional)")

        DateField("Starts", startDate) { startDate = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChipMini(if (hasEnd) "Has end date" else "No end date", hasEnd) { hasEnd = !hasEnd }
        }
        if (hasEnd) DateField("Ends", endDate) { endDate = it }

        FinanceField(
            budget,
            { budget = it.filter { c -> c.isDigit() || c == '.' } },
            "Total budget (optional)",
            prefix = "₹",
            keyboardType = KeyboardType.Decimal,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EVENT_STATUS) { s ->
                FilterChipMini(statusLabel(s), status == s) { status = s }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "Members (${members.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        members.forEachIndexed { index, member ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color(android.graphics.Color.parseColor(EventPalette.color(index))), modifier = Modifier.size(10.dp)) {}
                Spacer(Modifier.width(8.dp))
                Text(member, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Outlined.Close,
                    "Remove $member",
                    Modifier.size(16.dp).clickable { members.removeAt(index) },
                    tint = FT.Red,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                FinanceField(memberInput, { memberInput = it }, "Add member", placeholder = "Name")
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = {
                    val trimmed = memberInput.trim()
                    if (trimmed.isNotEmpty() && members.none { it.equals(trimmed, true) }) {
                        members.add(trimmed)
                    }
                    memberInput = ""
                },
            ) { Text("Add", color = MaterialTheme.colorScheme.primary) }
        }
        Text(
            "The first member is treated as the organizer.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

object EventPalette {
    fun color(index: Int): String =
        com.financetrack.data.EventMath.memberColors[index % com.financetrack.data.EventMath.memberColors.size]

    fun compose(index: Int): Color = Color(android.graphics.Color.parseColor(color(index)))
}

@Suppress("unused")
private val unusedCalendarIcon = Icons.Outlined.CalendarMonth
