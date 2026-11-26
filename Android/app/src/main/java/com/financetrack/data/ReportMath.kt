package com.financetrack.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

/** Client-side aggregations shared by demo mode and the report screens. */
object ReportMath {

    fun expensesInMonth(expenses: List<Expense>, ym: YearMonth): List<Expense> =
        expenses.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) == ym }.getOrDefault(false) }

    fun incomeInMonth(income: List<Income>, ym: YearMonth): List<Income> =
        income.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) == ym }.getOrDefault(false) }

    fun byCategory(expenses: List<Expense>): List<ReportSlice> {
        val total = expenses.sumOf { it.amount }
        return expenses.groupBy { it.category_name ?: "Uncategorized" }
            .map { (name, list) ->
                val sum = list.sumOf { it.amount }
                ReportSlice(
                    label = name,
                    amount = sum,
                    count = list.size,
                    percent = if (total > 0) sum / total * 100 else 0.0,
                )
            }
            .sortedByDescending { it.amount }
    }

    fun bySource(income: List<Income>): List<ReportSlice> {
        val total = income.sumOf { it.amount }
        return income.groupBy { it.category_name ?: "Other" }
            .map { (name, list) ->
                val sum = list.sumOf { it.amount }
                ReportSlice(
                    label = name,
                    amount = sum,
                    count = list.size,
                    percent = if (total > 0) sum / total * 100 else 0.0,
                )
            }
            .sortedByDescending { it.amount }
    }

    fun weeklyTrend(expenses: List<Expense>, income: List<Income>): List<DailyTrend> {
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val iso = day.toString()
            DailyTrend(
                date = iso,
                day_name = day.format(DateTimeFormatter.ofPattern("EEE")),
                expenses = expenses.filter { it.date == iso }.sumOf { it.amount },
                income = income.filter { it.date == iso }.sumOf { it.amount },
            )
        }
    }

    fun monthlyComparison(expenses: List<Expense>, income: List<Income>, months: Int = 6): List<MonthlyComparison> {
        val now = YearMonth.now()
        return (months - 1 downTo 0).map { back ->
            val ym = now.minusMonths(back.toLong())
            val e = expensesInMonth(expenses, ym).sumOf { it.amount }
            val i = incomeInMonth(income, ym).sumOf { it.amount }
            MonthlyComparison(
                month = ym.format(DateTimeFormatter.ofPattern("MMM")),
                year = ym.year,
                expenses = e,
                income = i,
                savings = i - e,
            )
        }
    }

    fun heatmap(expenses: List<Expense>): List<Pair<String, Double>> =
        expenses.groupBy { runCatching { LocalDate.parse(it.date).dayOfWeek.name }.getOrDefault("OTHER") }
            .map { (day, list) -> day to list.sumOf { it.amount } }
            .sortedBy { listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY").indexOf(it.first) }

    fun buildSummary(
        accounts: List<Account>,
        expenses: List<Expense>,
        income: List<Income>,
        pots: List<SavingsPot>,
        goals: List<Goal>,
    ): DashboardSummary {
        val ym = YearMonth.now()
        val today = LocalDate.now().toString()
        val monthExpenses = expensesInMonth(expenses, ym).sumOf { it.amount }
        val monthIncome = incomeInMonth(income, ym).sumOf { it.amount }
        val rate = if (monthIncome > 0) ((monthIncome - monthExpenses) / monthIncome * 100).coerceIn(-999.0, 100.0) else 0.0
        return DashboardSummary(
            total_balance = accounts.filter { it.is_active }.sumOf { it.balance },
            today_expenses = expenses.filter { it.date == today }.sumOf { it.amount },
            today_income = income.filter { it.date == today }.sumOf { it.amount },
            monthly_expenses = monthExpenses,
            monthly_income = monthIncome,
            savings_rate = (rate * 10).roundToInt() / 10.0,
            savings_pot_total = pots.filter { it.is_active }.sumOf { it.balance },
            goal_progress = if (goals.isEmpty()) 0.0 else goals.map { it.progress_percent }.average().let { (it * 10).roundToInt() / 10.0 },
        )
    }

    fun buildInsights(
        expenses: List<Expense>,
        income: List<Income>,
        budgets: List<Budget>,
        recurring: List<Recurring>,
    ): List<Insight> {
        val out = mutableListOf<Insight>()
        val now = YearMonth.now()
        val thisMonth = expensesInMonth(expenses, now).sumOf { it.amount }
        val lastMonth = expensesInMonth(expenses, now.minusMonths(1)).sumOf { it.amount }
        if (lastMonth > 0) {
            val delta = (thisMonth - lastMonth) / lastMonth * 100
            if (delta > 10) {
                out += Insight("warning", "Spending is up", "You've spent ${abs(delta).roundToInt()}% more than last month.")
            } else if (delta < -10) {
                out += Insight("success", "Spending is down", "You've spent ${abs(delta).roundToInt()}% less than last month. Nice work.")
            }
        }
        budgets.filter { it.utilization >= it.alert_threshold }.forEach {
            out += Insight(
                "warning",
                "${it.category_name ?: "Overall"} budget at ${it.utilization.roundToInt()}%",
                "₹${"%,.0f".format(it.remaining)} left in this budget.",
            )
        }
        val soon = LocalDate.now().plusDays(7).toString()
        recurring.filter { !it.is_paused && it.next_due_date.isNotBlank() && it.next_due_date <= soon }
            .take(2)
            .forEach { out += Insight("info", "Upcoming: ${it.title}", "Due ${Dates.pretty(it.next_due_date)} · ₹${"%,.0f".format(it.amount)}") }
        if (income.isNotEmpty() && thisMonth > 0) {
            val rate = (incomeInMonth(income, now).sumOf { it.amount } - thisMonth) /
                incomeInMonth(income, now).sumOf { it.amount }.coerceAtLeast(1.0) * 100
            if (rate > 20) out += Insight("success", "Saving ${rate.roundToInt()}% this month", "Keep it going.")
        }
        if (out.isEmpty()) out += Insight("info", "All clear", "No alerts right now. Add a few transactions to get insights.")
        return out.take(4)
    }

    fun buildCharts(expenses: List<Expense>, income: List<Income>): DashboardCharts {
        val ym = YearMonth.now()
        val monthExpenses = expensesInMonth(expenses, ym)
        val monthIncome = incomeInMonth(income, ym)
        fun map(list: List<ReportSlice>) = list.map {
            CategoryBreakdown(
                category_name = it.label,
                total = it.amount,
                count = it.count,
                percentage = (it.percent * 10).roundToInt() / 10.0,
            )
        }
        return DashboardCharts(
            expense_by_category = map(byCategory(monthExpenses)),
            income_sources = map(bySource(monthIncome)),
            weekly_trend = weeklyTrend(expenses, income),
            monthly_comparison = monthlyComparison(expenses, income),
        )
    }
}

object Dates {
    private val iso = DateTimeFormatter.ISO_LOCAL_DATE
    private val prettyFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun today(): String = LocalDate.now().toString()

    fun pretty(isoDate: String): String =
        runCatching { LocalDate.parse(isoDate).format(prettyFmt) }.getOrDefault(isoDate)

    fun iso(date: LocalDate): String = date.format(iso)

    fun monthLabel(ym: YearMonth): String = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    fun addMonths(isoDate: String, months: Long): String =
        runCatching { LocalDate.parse(isoDate).plusMonths(months).toString() }.getOrDefault(isoDate)
}
