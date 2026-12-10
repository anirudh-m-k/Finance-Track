package com.financetrack.data

data class ExpenseDraft(
    val amount: Double,
    val date: String,
    val time: String? = null,
    val categoryId: Int? = null,
    val subcategoryId: Int? = null,
    val paymentMethod: String = "cash",
    val accountId: Int? = null,
    val merchant: String? = null,
    val notes: String? = null,
)

data class IncomeDraft(
    val amount: Double,
    val date: String,
    val categoryId: Int? = null,
    val paymentMethod: String = "bank_transfer",
    val accountId: Int? = null,
    val source: String? = null,
    val notes: String? = null,
)

data class AccountDraft(
    val name: String,
    val type: String = "bank",
    val balance: Double = 0.0,
    val institution: String? = null,
    val notes: String? = null,
)

data class BudgetDraft(
    val categoryId: Int?,
    val amount: Double,
    val period: String = "monthly",
    val month: Int,
    val year: Int,
    val alertThreshold: Int = 80,
)

data class GoalDraft(
    val title: String,
    val targetAmount: Double,
    val deadline: String? = null,
    val priority: String = "medium",
    val description: String? = null,
)

data class PotDraft(
    val name: String,
    val description: String? = null,
    val targetAmount: Double? = null,
)

data class RecurringDraft(
    val type: String,
    val title: String,
    val amount: Double,
    val categoryId: Int? = null,
    val frequency: String = "monthly",
    val paymentMethod: String = "bank_transfer",
    val accountId: Int? = null,
    val startDate: String,
    val autoAdd: Boolean = true,
    val reminderDays: Int = 3,
    val notes: String? = null,
)

data class ReportSlice(
    val label: String,
    val amount: Double,
    val count: Int = 0,
    val percent: Double = 0.0,
)

/**
 * Everything the UI can ask for. The only implementation is [ServerRepository];
 * the server is the single source of truth, the local cache is a read-through.
 */
interface FinanceRepository {

    suspend fun dashboard(dateFrom: String? = null, dateTo: String? = null): DashboardData
    suspend fun expenses(page: Int = 1, perPage: Int = 100): List<Expense>
    suspend fun income(page: Int = 1, perPage: Int = 100): List<Income>
    suspend fun accounts(): List<Account>
    suspend fun categories(type: String? = null): List<Category>
    suspend fun budgets(): List<Budget>
    suspend fun goals(): List<Goal>
    suspend fun pots(): List<SavingsPot>
    suspend fun potTransactions(potId: Int): List<PotTransaction>
    suspend fun recurring(): List<Recurring>
    suspend fun notifications(): NotificationPayload
    suspend fun calendarEvents(start: String, end: String): List<CalendarEvent>
    suspend fun settings(): UserSettings
    suspend fun events(): List<AppEvent>

    suspend fun updateSettings(body: Map<String, String>): UserSettings
    suspend fun addCategory(name: String, type: String, color: String?): Category
    suspend fun deleteCategory(id: Int)

    suspend fun addExpense(draft: ExpenseDraft): Expense
    suspend fun updateExpense(id: Int, draft: ExpenseDraft): Expense
    suspend fun deleteExpense(id: Int)

    suspend fun addIncome(draft: IncomeDraft): Income
    suspend fun updateIncome(id: Int, draft: IncomeDraft): Income
    suspend fun deleteIncome(id: Int)

    suspend fun addAccount(draft: AccountDraft): Account
    suspend fun updateAccount(id: Int, draft: AccountDraft): Account
    suspend fun deleteAccount(id: Int)
    suspend fun transfer(fromId: Int, toId: Int, amount: Double)

    suspend fun addBudget(draft: BudgetDraft): Budget
    suspend fun updateBudget(id: Int, draft: BudgetDraft): Budget
    suspend fun deleteBudget(id: Int)
    suspend fun budgetHistory(id: Int, months: Int = 6): List<BudgetHistoryEntry>
    suspend fun budgetTransactions(id: Int, page: Int = 1, perPage: Int = 20): BudgetTransactions

    suspend fun addGoal(draft: GoalDraft): Goal
    suspend fun updateGoal(id: Int, draft: GoalDraft): Goal
    suspend fun deleteGoal(id: Int)
    suspend fun contribute(goalId: Int, amount: Double, accountId: Int?, notes: String?): Goal
    suspend fun withdrawGoal(goalId: Int, amount: Double, accountId: Int?, notes: String?): Goal

    suspend fun addPot(draft: PotDraft): SavingsPot
    suspend fun updatePot(id: Int, draft: PotDraft): SavingsPot
    suspend fun deletePot(id: Int, refundAccountId: Int?)
    suspend fun depositPot(id: Int, amount: Double, accountId: Int?, notes: String?): SavingsPot
    suspend fun withdrawPot(id: Int, amount: Double, accountId: Int?, notes: String?): SavingsPot

    suspend fun addRecurring(draft: RecurringDraft): Recurring
    suspend fun updateRecurring(id: Int, draft: RecurringDraft): Recurring
    suspend fun deleteRecurring(id: Int)
    suspend fun toggleRecurringPause(id: Int): Recurring
    suspend fun skipRecurring(id: Int): Recurring

    suspend fun markNotificationRead(id: Int)
    suspend fun markAllNotificationsRead()
    suspend fun deleteNotification(id: Int)
    suspend fun deleteAllNotifications()

    suspend fun addEventMember(eventId: Int, name: String): AppEvent
    suspend fun removeEventMember(eventId: Int, memberId: Int): AppEvent
    suspend fun addEventCategory(eventId: Int, name: String, color: String?): AppEvent
    suspend fun addEventExpense(eventId: Int, draft: EventExpenseDraft): AppEvent
    suspend fun updateEventExpense(eventId: Int, expenseId: Int, draft: EventExpenseDraft): AppEvent
    suspend fun deleteEventExpense(eventId: Int, expenseId: Int): AppEvent
    suspend fun settleEvent(eventId: Int, transfer: EventTransfer): AppEvent
    suspend fun eventDashboard(eventId: Int): EventDashboard
    suspend fun updateEventStatus(eventId: Int, status: String): AppEvent
    suspend fun previewJoinCode(code: String): JoinPreview
    suspend fun joinByCode(code: String, memberId: Int? = null): AppEvent
    suspend fun addEvent(draft: EventDraft): AppEvent
    suspend fun updateEvent(id: Int, draft: EventDraft): AppEvent
    suspend fun deleteEvent(id: Int)

    /** Rows last fetched from the server (cache only). */
    fun cachedSnapshot(userId: String): Snapshot?
}
