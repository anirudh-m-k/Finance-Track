package com.financetrack.ui

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.financetrack.data.Expense
import com.financetrack.data.Income
import com.financetrack.data.MonthlyComparison
import com.financetrack.data.ReportMath
import com.financetrack.ui.theme.FT
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private enum class ReportRange(val label: String) {
    THIS_MONTH("This month"),
    LAST_MONTH("Last month"),
    LAST_3("3 months"),
    YEAR("This year"),
    CUSTOM("Custom dates"),
}

private enum class ReportTab(val label: String) {
    SPENDING("Spending"),
    FLOW("Income vs expense"),
    SAVINGS("Savings"),
    HEATMAP("Heatmap"),
}

@Composable
fun ReportsScreen(vm: AppViewModel, state: UiState) {
    var range by remember { mutableStateOf(ReportRange.THIS_MONTH) }
    var tab by remember { mutableStateOf(ReportTab.SPENDING) }
    var fromDate by remember { mutableStateOf(com.financetrack.data.Dates.today().let { java.time.LocalDate.parse(it).withDayOfMonth(1).toString() }) }
    var toDate by remember { mutableStateOf(com.financetrack.data.Dates.today()) }
    val context = LocalContext.current

    val now = YearMonth.now()
    val months: List<YearMonth> = when (range) {
        ReportRange.THIS_MONTH -> listOf(now)
        ReportRange.LAST_MONTH -> listOf(now.minusMonths(1))
        ReportRange.LAST_3 -> listOf(now.minusMonths(2), now.minusMonths(1), now)
        ReportRange.YEAR -> (0 until now.monthValue).map { YearMonth.of(now.year, it + 1) }
        ReportRange.CUSTOM -> {
            val start = runCatching { YearMonth.from(LocalDate.parse(fromDate)) }.getOrDefault(now)
            val end = runCatching { YearMonth.from(LocalDate.parse(toDate)) }.getOrDefault(start)
            if (start > end) emptyList() else generateSequence(start) { it.plusMonths(1) }
                .takeWhile { it <= end }.toList()
        }
    }

    val comparison: List<MonthlyComparison> = (if (range == ReportRange.CUSTOM) months else months).map { ym ->
        val monthExpenses = state.data.expenses.filter {
            runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == ym
        }.sumOf { it.amount }
        val monthIncome = state.data.income.filter {
            runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == ym
        }.sumOf { it.amount }
        MonthlyComparison(
            month = ym.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3),
            year = ym.year,
            expenses = monthExpenses,
            income = monthIncome,
            savings = monthIncome - monthExpenses,
        )
    }

    fun inRange(date: String): Boolean {
        if (range == ReportRange.CUSTOM) return date >= fromDate && date <= toDate
        return runCatching { months.contains(YearMonth.from(LocalDate.parse(date))) }.getOrDefault(false)
    }

    val expenses = state.data.expenses.filter { inRange(it.date) }
    val income = state.data.income.filter { inRange(it.date) }
    val spent = expenses.sumOf { it.amount }
    val earned = income.sumOf { it.amount }
    val saved = earned - spent

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Reports", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Understand where your money goes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportRange.entries.toList()) { r ->
                    FilterChipMini(r.label, range == r) { range = r }
                }
            }
        }

        if (range == ReportRange.CUSTOM) {
            item {
                FinanceCard {
                    Text("Custom range", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { DateField("From", fromDate) { fromDate = it } }
                        Box(Modifier.weight(1f)) { DateField("To", toDate) { toDate = it } }
                    }
                    if (fromDate > toDate) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner("The start date is after the end date.", FT.Red)
                    }
                }
            }
        }

        item {
            FinanceCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Fmt.money(spent), style = MaterialTheme.typography.titleLarge, color = FT.Red)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Earned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Fmt.money(earned), style = MaterialTheme.typography.titleLarge, color = FT.Green)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            Fmt.money(saved),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (saved >= 0) FT.Green else FT.Red,
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportTab.entries.toList()) { t ->
                    FilterChipMini(t.label, tab == t) { tab = t }
                }
            }
        }

        when (tab) {
            ReportTab.SPENDING -> {
                val slices = ReportMath.byCategory(expenses)
                if (slices.isEmpty()) {
                    item { EmptyReport("No spending in this period") }
                } else {
                    item {
                        FinanceCard {
                            Text("By category", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            slices.forEachIndexed { index, slice ->
                                HorizontalBarRow(
                                    label = slice.label,
                                    value = "${Fmt.money(slice.amount)}  ·  ${Fmt.percent(slice.percent)}",
                                    fraction = (slice.percent / 100).toFloat(),
                                    color = FT.CategoryColors[index % FT.CategoryColors.size],
                                )
                            }
                        }
                    }
                }
            }

            ReportTab.FLOW -> {
                item {
                    FinanceCard {
                        Text("Income vs expense", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Selected range",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        GroupedBarChart(
                            groups = comparison.map { Triple(it.month, it.income.toFloat(), it.expenses.toFloat()) },
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            LegendDot("Income", FT.Green)
                            LegendDot("Expense", FT.Red)
                        }
                    }
                }
                item {
                    FinanceCard {
                        val rate = if (earned > 0) saved / earned * 100 else 0.0
                        Text("Savings rate", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            Fmt.percent(rate),
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (rate >= 20) FT.Green else FT.Amber,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when {
                                rate >= 50 -> "Excellent — you're keeping over half of what you earn."
                                rate >= 20 -> "Healthy — you're keeping ${rate.roundToInt()}% of what you earn."
                                rate > 0 -> "Aim for 20% or more to build a buffer."
                                else -> "You spent more than you earned in this period."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        ProgressBar((rate / 100).toFloat().coerceIn(0f, 1f), if (rate >= 20) FT.Green else FT.Amber, height = 10)
                    }
                }
            }

            ReportTab.SAVINGS -> {
                item {
                    FinanceCard {
                        Text("Monthly savings", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        val maxAbs = comparison.maxOfOrNull { kotlin.math.abs(it.savings) }?.toFloat() ?: 1f
                        comparison.forEach { m ->
                            HorizontalBarRow(
                                label = "${m.month} ${m.year}",
                                value = Fmt.money(m.savings),
                                fraction = (kotlin.math.abs(m.savings).toFloat() / maxAbs).coerceIn(0f, 1f),
                                color = if (m.savings >= 0) FT.Green else FT.Red,
                            )
                        }
                    }
                }
            }

            ReportTab.HEATMAP -> {
                item {
                    FinanceCard {
                        Text("Spending by weekday", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Where your week actually goes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        val heat = ReportMath.heatmap(state.data.expenses)
                        val max = heat.maxOfOrNull { it.second }?.toFloat() ?: 1f
                        if (heat.isEmpty()) {
                            Text("No data yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            heat.forEach { (day, total) ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        day.lowercase().replaceFirstChar { it.uppercase() }.take(3),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(end = 10.dp),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = FT.Red.copy(alpha = 0.10f + 0.55f * (total.toFloat() / max)),
                                        modifier = Modifier.weight(1f).height(26.dp),
                                    ) {}
                                    Spacer(Modifier.padding(end = 10.dp))
                                    Text(
                                        Fmt.compact(total),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val (rangeFrom, rangeTo) = rangeBounds(range, fromDate, toDate)
                SecondaryButton("Export CSV", onClick = {
                    download(vm, context, "csv", rangeFrom, rangeTo)
                })
                PrimaryButton("Export PDF", onClick = {
                    download(vm, context, "pdf", rangeFrom, rangeTo)
                })
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun EmptyReport(message: String) {
    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun download(
    vm: AppViewModel,
    context: android.content.Context,
    kind: String,
    from: String,
    to: String,
) {
    vm.downloadReport(kind, from, to) { result ->
        result.onSuccess { bytes ->
            val ext = if (kind == "pdf") "pdf" else "csv"
            val mime = if (kind == "pdf") "application/pdf" else "text/csv"
            runCatching { saveToDownloads(context, bytes, "FinanceTrack-$from-to-$to.$ext", mime) }
                .onSuccess { uri ->
                    val open = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val opened = runCatching { context.startActivity(open) }.isSuccess
                    android.widget.Toast.makeText(
                        context,
                        if (opened) "Saved to Downloads/FinanceTrack"
                        else "Saved to Downloads/FinanceTrack — no viewer for this file",
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
                .onFailure {
                    android.widget.Toast.makeText(context, it.message ?: "Export failed", android.widget.Toast.LENGTH_LONG).show()
                }
        }.onFailure {
            android.widget.Toast.makeText(context, it.message ?: "Export failed", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

/** Start/end of the selected range, used for the export endpoints. */
private fun rangeBounds(range: ReportRange, customFrom: String, customTo: String): Pair<String, String> {
    val today = java.time.LocalDate.now()
    return when (range) {
        ReportRange.THIS_MONTH -> today.withDayOfMonth(1).toString() to today.toString()
        ReportRange.LAST_MONTH -> {
            val last = java.time.YearMonth.now().minusMonths(1)
            last.atDay(1).toString() to last.atEndOfMonth().toString()
        }
        ReportRange.LAST_3 -> java.time.YearMonth.now().minusMonths(2).atDay(1).toString() to today.toString()
        ReportRange.YEAR -> today.withDayOfYear(1).toString() to today.toString()
        ReportRange.CUSTOM -> customFrom to customTo
    }
}

/** MediaStore write, no storage permission required on API 29+. */
private fun saveToDownloads(
    context: android.content.Context,
    bytes: ByteArray,
    fileName: String,
    mime: String,
): android.net.Uri {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.Downloads.MIME_TYPE, mime)
            put(
                android.provider.MediaStore.Downloads.RELATIVE_PATH,
                android.os.Environment.DIRECTORY_DOWNLOADS + "/FinanceTrack",
            )
            put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("insert failed")
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("stream failed")
        values.clear()
        values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return uri
    }
    val dir = java.io.File(
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS),
        "FinanceTrack",
    ).apply { mkdirs() }
    val file = java.io.File(dir, fileName)
    file.writeBytes(bytes)
    return androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
}
