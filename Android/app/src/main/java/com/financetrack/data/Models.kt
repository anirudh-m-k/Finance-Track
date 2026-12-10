package com.financetrack.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire models. Field names match the Flask API exactly (snake_case) so we can
 * serialize straight through without a mapping layer.
 *
 * Every field has a default so a missing key never crashes deserialization.
 */

@Serializable
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "user",
    val avatar_url: String? = null,
    val is_verified: Boolean = false,
    val is_active: Boolean = true,
    val created_at: String? = null,
)

@Serializable
data class Account(
    val id: Int = 0,
    val user_id: String = "",
    val name: String = "",
    val type: String = "cash",
    val balance: Double = 0.0,
    val currency: String = "INR",
    val institution: String? = null,
    val is_active: Boolean = true,
    val is_hidden: Boolean = false,
    val notes: String? = null,
)

@Serializable
data class Category(
    val id: Int = 0,
    val user_id: String? = null,
    val name: String = "",
    val type: String = "expense",
    val icon: String? = null,
    val color: String? = null,
    val is_default: Boolean = false,
    val parent_id: Int? = null,
)

@Serializable
data class Expense(
    val id: Int = 0,
    val user_id: String = "",
    val amount: Double = 0.0,
    val category_id: Int? = null,
    val category_name: String? = null,
    val subcategory_id: Int? = null,
    val date: String = "",
    val time: String? = null,
    val payment_method: String = "Cash",
    val account_id: Int? = null,
    val account_name: String? = null,
    val merchant: String? = null,
    val notes: String? = null,
    val is_recurring_generated: Boolean = false,
    val recurring_id: Int? = null,
    val created_at: String? = null,
)

@Serializable
data class Income(
    val id: Int = 0,
    val user_id: String = "",
    val amount: Double = 0.0,
    val source: String = "",
    val category_id: Int? = null,
    val category_name: String? = null,
    val date: String = "",
    val payment_method: String = "Bank Transfer",
    val account_id: Int? = null,
    val account_name: String? = null,
    val notes: String? = null,
    val is_recurring_generated: Boolean = false,
    val recurring_id: Int? = null,
    val created_at: String? = null,
)

@Serializable
data class Budget(
    val id: Int = 0,
    val user_id: String = "",
    val category_id: Int? = null,
    val category_name: String? = null,
    val amount: Double = 0.0,
    val period: String = "monthly",
    val month: Int? = null,
    val year: Int? = null,
    val alert_threshold: Int = 80,
    val is_active: Boolean = true,
    val auto_adjust: Boolean = false,
    val spent: Double = 0.0,
    val remaining: Double = 0.0,
    val utilization: Double = 0.0,
)

@Serializable
data class BudgetHistoryEntry(
    val label: String = "",
    val budgeted: Double = 0.0,
    val spent: Double = 0.0,
    val remaining: Double = 0.0,
    val utilization: Double = 0.0,
    val month: Int? = null,
    val year: Int? = null,
    val week_start: String? = null,
    val week_end: String? = null,
)

@Serializable
data class BudgetHistory(
    val history: List<BudgetHistoryEntry> = emptyList(),
)

@Serializable
data class BudgetTransaction(
    val id: Int = 0,
    val date: String = "",
    val amount: Double = 0.0,
    val category: String = "Unknown",
    val notes: String = "",
)

@Serializable
data class BudgetTransactions(
    val transactions: List<BudgetTransaction> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @kotlinx.serialization.SerialName("per_page") val perPage: Int = 20,
    val pages: Int = 1,
    val has_next: Boolean = false,
)

@Serializable
data class Goal(
    val id: Int = 0,
    val user_id: String = "",
    val title: String = "",
    val description: String? = null,
    val target_amount: Double = 0.0,
    val current_amount: Double = 0.0,
    val deadline: String? = null,
    val priority: String = "medium",
    val is_completed: Boolean = false,
    val completed_at: String? = null,
    val auto_save_amount: Double? = null,
    val auto_save_frequency: String? = null,
    val progress_percent: Double = 0.0,
    val contributions: List<GoalContribution> = emptyList(),
)

@Serializable
data class GoalContribution(
    val id: Int = 0,
    val goal_id: Int = 0,
    val account_id: Int? = null,
    val account_name: String? = null,
    val amount: Double = 0.0,
    val type: String = "manual",
    val date: String = "",
    val notes: String? = null,
)

@Serializable
data class SavingsPot(
    val id: Int = 0,
    val user_id: String = "",
    val name: String = "",
    val description: String? = null,
    val balance: Double = 0.0,
    val target_amount: Double? = null,
    val icon: String? = null,
    val color: String? = null,
    val is_active: Boolean = true,
    val transactions: List<PotTransaction> = emptyList(),
)

@Serializable
data class PotTransaction(
    val id: Int = 0,
    val pot_id: Int = 0,
    val account_id: Int? = null,
    val account_name: String? = null,
    val amount: Double = 0.0,
    val type: String = "deposit",
    val date: String = "",
    val notes: String? = null,
)

@Serializable
data class Recurring(
    val id: Int = 0,
    val user_id: String = "",
    val type: String = "expense",
    val title: String = "",
    val amount: Double = 0.0,
    val category_id: Int? = null,
    val category_name: String? = null,
    val frequency: String = "monthly",
    val payment_method: String? = null,
    val account_id: Int? = null,
    val account_name: String? = null,
    val start_date: String = "",
    val end_date: String? = null,
    val next_due_date: String = "",
    val is_active: Boolean = true,
    val is_paused: Boolean = false,
    val auto_add: Boolean = true,
    val reminder_days_before: Int = 3,
    val notes: String? = null,
)

@Serializable
data class AppNotification(
    val id: Int = 0,
    val user_id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "system",
    val is_read: Boolean = false,
    val related_entity_type: String? = null,
    val related_entity_id: Int? = null,
    val created_at: String? = null,
)

@Serializable
data class UserSettings(
    val id: Int = 0,
    val user_id: String = "",
    val currency: String = "INR",
    val timezone: String = "Asia/Kolkata",
    val theme: String = "system",
    val date_format: String = "DD/MM/YYYY",
    val month_start_day: Int = 1,
    val session_timeout_minutes: Int = 60,
    val notification_email: Boolean = true,
    val notification_browser: Boolean = true,
    val backup_frequency: String = "weekly",
)

// ---------- dashboard ----------

@Serializable
data class DashboardSummary(
    val total_balance: Double = 0.0,
    val today_expenses: Double = 0.0,
    val today_income: Double = 0.0,
    val monthly_expenses: Double = 0.0,
    val monthly_income: Double = 0.0,
    val savings_rate: Double = 0.0,
    val savings_pot_total: Double = 0.0,
    val goal_progress: Double = 0.0,
    val range: DateRange? = null,
    val period_expenses: Double? = null,
    val period_income: Double? = null,
    val period_net: Double? = null,
    val period_savings_rate: Double? = null,
    val expense_count: Int = 0,
    val income_count: Int = 0,
)

@Serializable
data class DateRange(
    val date_from: String = "",
    val date_to: String = "",
    val is_custom: Boolean = false,
)

@Serializable
data class CategoryBreakdown(
    val category_id: Int = 0,
    val category_name: String = "Uncategorized",
    val category_color: String? = null,
    val total: Double = 0.0,
    val count: Int = 0,
    val percentage: Double = 0.0,
)

@Serializable
data class DailyTrend(
    val date: String = "",
    val day_name: String = "",
    val expenses: Double = 0.0,
    val income: Double = 0.0,
    val amount: Double = 0.0,
)

@Serializable
data class MonthlyComparison(
    val month: String = "",
    val year: Int = 0,
    val expenses: Double = 0.0,
    val income: Double = 0.0,
    val savings: Double = 0.0,
)

@Serializable
data class DashboardCharts(
    val expense_by_category: List<CategoryBreakdown> = emptyList(),
    val income_sources: List<CategoryBreakdown> = emptyList(),
    val weekly_trend: List<DailyTrend> = emptyList(),
    val daily_trend: List<DailyTrend> = emptyList(),
    val monthly_comparison: List<MonthlyComparison> = emptyList(),
    val range: DateRange? = null,
)

@Serializable
data class Insight(
    val type: String = "info",
    val title: String = "",
    val message: String = "",
    val icon: String? = null,
)

@Serializable
data class DashboardData(
    val summary: DashboardSummary = DashboardSummary(),
    val charts: DashboardCharts = DashboardCharts(),
    val insights: List<Insight> = emptyList(),
)

// ---------- calendar ----------

@Serializable
data class CalendarEvent(
    val id: Int = 0,
    val type: String = "expense",
    val title: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val category_name: String? = null,
    val category_color: String? = null,
    val entity_id: Int = 0,
    val is_recurring_generated: Boolean = false,
)

// ---------- envelope ----------

@Serializable
data class AuthResult(val token: String = "", val user: User = User())

@Serializable
data class NotificationPayload(
    val notifications: List<AppNotification> = emptyList(),
    val unread_count: Int = 0,
)

@Serializable
data class TransferResult(
    val from_account: Account = Account(),
    val to_account: Account = Account(),
    val amount: Double = 0.0,
)

@Serializable
data class PotTransactionResult(
    val transaction: PotTransaction = PotTransaction(),
    val pot: SavingsPot = SavingsPot(),
)

@Serializable
data class ContributionResult(
    val contribution: GoalContribution = GoalContribution(),
    val goal: Goal = Goal(),
)
