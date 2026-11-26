package com.financetrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.financetrack.data.CalendarEvent
import com.financetrack.data.Dates
import com.financetrack.ui.theme.FT
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(vm: AppViewModel, state: UiState, navController: NavHostController) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(month) {
        val start = month.atDay(1).toString()
        val end = month.atEndOfMonth().toString()
        vm.loadCalendar(start, end)
    }

    val events = state.data.calendar
    val byDate = events.groupBy { it.date }
    val selectedEvents = byDate[selected.toString()].orEmpty()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BackHeader("Calendar", { navController.popBackStack() }, "Expenses, income and dues") }

        item {
            FinanceCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        "Previous month",
                        Modifier.size(22.dp).clickable { month = month.minusMonths(1) },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Icon(
                        Icons.Outlined.ChevronRight,
                        "Next month",
                        Modifier.size(22.dp).clickable { month = month.plusMonths(1) },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                MonthGrid(month, byDate, selected) { selected = it }
            }
        }

        item {
            Text(
                Dates.pretty(selected.toString()),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (selectedEvents.isEmpty()) {
            item {
                Text(
                    "Nothing on this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(selectedEvents.size) { index ->
                EventRow(selectedEvents[index])
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    byDate: Map<String, List<CalendarEvent>>,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val days = month.lengthOfMonth()
    val cells = leading + days
    val rows = (cells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val index = row * 7 + col
                    val dayNumber = index - leading + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (dayNumber in 1..days) {
                            val date = month.atDay(dayNumber)
                            val isSelected = date == selected
                            val isToday = date == LocalDate.now()
                            val dayEvents = byDate[date.toString()].orEmpty()

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        isSelected -> FT.Primary
                                        isToday -> FT.PrimarySoft
                                        else -> Color.Transparent
                                    },
                                    modifier = Modifier.size(34.dp).clickable { onSelect(date) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            dayNumber.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> FT.Primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    dayEvents.take(3).forEach { event ->
                                        Box(
                                            Modifier
                                                .size(4.dp)
                                                .background(eventColor(event.type), CircleShape),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LegendDot("Expense", FT.Red)
        LegendDot("Income", FT.Green)
        LegendDot("Recurring", FT.Amber)
        LegendDot("Goal", FT.Purple)
    }
}

@Composable
private fun EventRow(event: CalendarEvent) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(eventColor(event.type), CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    listOfNotNull(event.type.replaceFirstChar { it.uppercase() }, event.category_name).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                Fmt.money(event.amount),
                style = MaterialTheme.typography.titleMedium,
                color = when (event.type) {
                    "income" -> FT.Green
                    "recurring" -> FT.Amber
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

private fun eventColor(type: String) = when (type) {
    "income" -> FT.Green
    "recurring" -> FT.Amber
    "goal_deadline" -> FT.Purple
    else -> FT.Red
}
