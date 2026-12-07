package com.financetrack.data

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonPrimitive

/**
 * The single implementation of [FinanceRepository]: every read hits the server,
 * every write goes to the server, and the cache is only ever written from a
 * server response.
 *
 * Phase 1 wires authentication, all reads and settings/category writes.
 * Remaining mutations (expenses, income, accounts, …) land in Phase 2 and
 * currently fail with a clear, non-crashing message.
 */
class ServerRepository(
    private val api: ServerApi,
    private val cache: CacheStore,
    private val userIdProvider: () -> String?,
) : FinanceRepository {

    // ---------- reads ----------

    override suspend fun dashboard(dateFrom: String?, dateTo: String?): DashboardData {
        val params = mapOf("date_from" to dateFrom, "date_to" to dateTo)
        val summary: DashboardSummary = decodeNullableData(api.get("dashboard/summary", params)) ?: DashboardSummary()
        val charts: DashboardCharts = decodeNullableData(api.get("dashboard/charts", params)) ?: DashboardCharts()
        val insights: List<Insight> = decodeNullableData(api.get("dashboard/insights")) ?: emptyList()
        return DashboardData(summary, charts, insights)
    }

    override suspend fun expenses(page: Int, perPage: Int): List<Expense> =
        decodeNullableData(api.get("expenses", mapOf("page" to "$page", "per_page" to "$perPage")))
            ?: emptyList()

    override suspend fun income(page: Int, perPage: Int): List<Income> =
        decodeNullableData(api.get("income", mapOf("page" to "$page", "per_page" to "$perPage")))
            ?: emptyList()

    override suspend fun accounts(): List<Account> =
        decodeNullableData(api.get("accounts")) ?: emptyList()

    override suspend fun categories(type: String?): List<Category> =
        decodeNullableData(api.get("settings/categories", mapOf("type" to type))) ?: emptyList()

    override suspend fun budgets(): List<Budget> =
        decodeNullableData(api.get("budgets")) ?: emptyList()

    override suspend fun goals(): List<Goal> =
        decodeNullableData(api.get("goals")) ?: emptyList()

    override suspend fun pots(): List<SavingsPot> =
        decodeNullableData(api.get("savings-pots")) ?: emptyList()

    override suspend fun potTransactions(potId: Int): List<PotTransaction> {
        val text = api.get("savings-pots/$potId/transactions", mapOf("page" to "1", "per_page" to "50"))
        val payload: PotTransactionPage = decodeNullableData(text) ?: return emptyList()
        return payload.transactions
    }

    override suspend fun recurring(): List<Recurring> =
        decodeNullableData(api.get("recurring")) ?: emptyList()

    override suspend fun notifications(): NotificationPayload =
        decodeNullableData(api.get("notifications", mapOf("page" to "1", "per_page" to "20")))
            ?: NotificationPayload()

    override suspend fun calendarEvents(start: String, end: String): List<CalendarEvent> =
        decodeNullableData(api.get("calendar/events", mapOf("start" to start, "end" to end)))
            ?: emptyList()

    override suspend fun settings(): UserSettings =
        decodeNullableData(api.get("settings")) ?: UserSettings()

    override suspend fun events(): List<AppEvent> =
        decodeNullableData(api.get("events", mapOf("page" to "1", "per_page" to "50")))
            ?: emptyList()

    override fun cachedSnapshot(userId: String): Snapshot? = cache.load(userId)

    // ---------- writes (Phase 1: settings + categories only) ----------

    override suspend fun updateSettings(body: Map<String, String>): UserSettings {
        val json = buildJsonObject { body.forEach { (k, v) -> put(k, v) } }.toString()
        return decodeNullableData(api.put("settings", json)) ?: settings()
    }

    override suspend fun addCategory(name: String, type: String, color: String?): Category {
        val json = buildJsonObject {
            put("name", name)
            put("type", type)
            if (color != null) put("color", color)
        }.toString()
        return decodeNullableData(api.post("settings/categories", json))
            ?: throw ApiException(0, "EMPTY", "Category was not created.")
    }

    override suspend fun deleteCategory(id: Int) {
        api.delete("settings/categories/$id")
    }

    // ---------- writes ----------

    private fun body(block: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit): String =
        buildJsonObject(block).toString()

    private fun ExpenseDraft.toJson() = body {
        put("amount", amount)
        put("date", date)
        put("payment_method", paymentMethod)
        if (time != null) put("time", time)
        if (categoryId != null) put("category_id", categoryId)
        if (subcategoryId != null) put("subcategory_id", subcategoryId)
        if (accountId != null) put("account_id", accountId)
        if (merchant != null) put("merchant", merchant)
        if (notes != null) put("notes", notes)
    }

    override suspend fun addExpense(draft: ExpenseDraft): Expense =
        decodeData(api.post("expenses", draft.toJson()))

    override suspend fun updateExpense(id: Int, draft: ExpenseDraft): Expense =
        decodeData(api.put("expenses/$id", draft.toJson()))

    override suspend fun deleteExpense(id: Int) {
        api.delete("expenses/$id")
    }

    override suspend fun addIncome(draft: IncomeDraft): Income = decodeData(
        api.post(
            "income",
            body {
                put("amount", draft.amount)
                put("date", draft.date)
                put("payment_method", draft.paymentMethod)
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                if (draft.accountId != null) put("account_id", draft.accountId)
                if (draft.source != null) put("source", draft.source)
                if (draft.notes != null) put("notes", draft.notes)
            },
        ),
    )

    override suspend fun updateIncome(id: Int, draft: IncomeDraft): Income = decodeData(
        api.put(
            "income/$id",
            body {
                put("amount", draft.amount)
                put("date", draft.date)
                put("payment_method", draft.paymentMethod)
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                if (draft.accountId != null) put("account_id", draft.accountId)
                if (draft.source != null) put("source", draft.source)
                if (draft.notes != null) put("notes", draft.notes)
            },
        ),
    )

    override suspend fun deleteIncome(id: Int) {
        api.delete("income/$id")
    }

    private fun AccountDraft.toJson() = body {
        put("name", name)
        put("type", type)
        put("balance", balance)
        if (institution != null) put("institution", institution)
        if (notes != null) put("notes", notes)
    }

    override suspend fun addAccount(draft: AccountDraft): Account =
        decodeData(api.post("accounts", draft.toJson()))

    override suspend fun updateAccount(id: Int, draft: AccountDraft): Account =
        decodeData(api.put("accounts/$id", draft.toJson()))

    override suspend fun deleteAccount(id: Int) {
        api.delete("accounts/$id")
    }

    override suspend fun transfer(fromId: Int, toId: Int, amount: Double) {
        api.post(
            "accounts/transfer",
            body {
                put("from_account_id", fromId)
                put("to_account_id", toId)
                put("amount", amount)
            },
        )
    }

    override suspend fun addBudget(draft: BudgetDraft): Budget = decodeData(
        api.post(
            "budgets",
            body {
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                put("amount", draft.amount)
                put("period", draft.period)
                put("month", draft.month)
                put("year", draft.year)
                put("alert_threshold", draft.alertThreshold)
            },
        ),
    )

    override suspend fun updateBudget(id: Int, draft: BudgetDraft): Budget = decodeData(
        api.put(
            "budgets/$id",
            body {
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                put("amount", draft.amount)
                put("period", draft.period)
                put("alert_threshold", draft.alertThreshold)
            },
        ),
    )

    override suspend fun deleteBudget(id: Int) {
        api.delete("budgets/$id")
    }

    override suspend fun budgetHistory(id: Int, months: Int): List<BudgetHistoryEntry> {
        val payload: BudgetHistory = decodeNullableData(
            api.get("budgets/$id/history", mapOf("months" to "$months")),
        ) ?: BudgetHistory()
        return payload.history
    }

    override suspend fun budgetTransactions(id: Int, page: Int, perPage: Int): BudgetTransactions =
        decodeNullableData(
            api.get(
                "budgets/$id/transactions",
                mapOf("page" to "$page", "per_page" to "$perPage"),
            ),
        ) ?: BudgetTransactions()

    override suspend fun addGoal(draft: GoalDraft): Goal = decodeData(
        api.post(
            "goals",
            body {
                put("title", draft.title)
                put("target_amount", draft.targetAmount)
                put("priority", draft.priority)
                if (draft.deadline != null) put("deadline", draft.deadline)
                if (draft.description != null) put("description", draft.description)
            },
        ),
    )

    override suspend fun updateGoal(id: Int, draft: GoalDraft): Goal = decodeData(
        api.put(
            "goals/$id",
            body {
                put("title", draft.title)
                put("target_amount", draft.targetAmount)
                put("priority", draft.priority)
                if (draft.deadline != null) put("deadline", draft.deadline)
                if (draft.description != null) put("description", draft.description)
            },
        ),
    )

    override suspend fun deleteGoal(id: Int) {
        api.delete("goals/$id")
    }

    override suspend fun contribute(goalId: Int, amount: Double, accountId: Int?, notes: String?): Goal {
        val text = api.post(
            "goals/$goalId/contribute",
            body {
                put("amount", amount)
                put("type", "manual")
                if (accountId != null) put("account_id", accountId)
                if (notes != null) put("notes", notes)
            },
        )
        val payload: ContributionResult = decodeData(text)
        return payload.goal
    }

    override suspend fun withdrawGoal(goalId: Int, amount: Double, accountId: Int?, notes: String?): Goal {
        val text = api.post(
            "goals/$goalId/withdraw",
            body {
                put("amount", amount)
                if (accountId != null) put("account_id", accountId)
                if (notes != null) put("notes", notes)
            },
        )
        val payload: ContributionResult = decodeData(text)
        return payload.goal
    }

    private fun PotDraft.toJson() = body {
        put("name", name)
        if (description != null) put("description", description)
        // Explicit null clears the planned amount server-side.
        put("target_amount", targetAmount)
    }

    override suspend fun addPot(draft: PotDraft): SavingsPot =
        decodeData(api.post("savings-pots", draft.toJson()))

    override suspend fun updatePot(id: Int, draft: PotDraft): SavingsPot =
        decodeData(api.put("savings-pots/$id", draft.toJson()))

    override suspend fun deletePot(id: Int, refundAccountId: Int?) {
        api.delete("savings-pots/$id", mapOf("account_id" to refundAccountId?.toString()))
    }

    override suspend fun depositPot(id: Int, amount: Double, accountId: Int?, notes: String?): SavingsPot =
        potTransaction("savings-pots/$id/deposit", amount, accountId, notes)

    override suspend fun withdrawPot(id: Int, amount: Double, accountId: Int?, notes: String?): SavingsPot =
        potTransaction("savings-pots/$id/withdraw", amount, accountId, notes)

    private suspend fun potTransaction(
        path: String,
        amount: Double,
        accountId: Int?,
        notes: String?,
    ): SavingsPot {
        val text = api.post(
            path,
            body {
                put("amount", amount)
                if (accountId != null) put("account_id", accountId)
                if (notes != null) put("notes", notes)
            },
        )
        val payload: PotTransactionResult = decodeData(text)
        return payload.pot
    }

    private fun RecurringDraft.toJson() = body {
        put("type", type)
        put("title", title)
        put("amount", amount)
        put("frequency", frequency)
        put("payment_method", paymentMethod)
        put("start_date", startDate)
        put("auto_add", autoAdd)
        put("reminder_days_before", reminderDays)
        if (categoryId != null) put("category_id", categoryId)
        if (accountId != null) put("account_id", accountId)
        if (notes != null) put("notes", notes)
    }

    override suspend fun addRecurring(draft: RecurringDraft): Recurring =
        decodeData(api.post("recurring", draft.toJson()))

    override suspend fun updateRecurring(id: Int, draft: RecurringDraft): Recurring =
        decodeData(api.put("recurring/$id", draft.toJson()))

    override suspend fun deleteRecurring(id: Int) {
        api.delete("recurring/$id")
    }

    override suspend fun toggleRecurringPause(id: Int): Recurring =
        decodeData(api.post("recurring/$id/pause"))

    override suspend fun skipRecurring(id: Int): Recurring =
        decodeData(api.post("recurring/$id/skip"))

    override suspend fun markNotificationRead(id: Int) {
        api.put("notifications/$id/read")
    }

    override suspend fun markAllNotificationsRead() {
        api.put("notifications/read-all")
    }

    override suspend fun deleteNotification(id: Int) {
        api.delete("notifications/$id")
    }

    override suspend fun deleteAllNotifications() {
        api.delete("notifications")
    }

    // ---------- events ----------

    override suspend fun addEvent(draft: EventDraft): AppEvent = decodeData(
        api.post(
            "events",
            body {
                put("name", draft.name)
                if (draft.description != null) put("description", draft.description)
                if (draft.startDate != null) put("start_date", draft.startDate)
                if (draft.endDate != null) put("end_date", draft.endDate)
                if (draft.budget != null) put("budget", draft.budget)
                put("status", draft.status)
                // Members can be created with the event, and the server can mint
                // the invite code in the same call.
                put("generate_join_code", true)
                put(
                    "members",
                    kotlinx.serialization.json.JsonArray(
                        draft.members.mapIndexed { index, name ->
                            buildJsonObject {
                                put("name", name)
                                put("is_organizer", index == 0)
                            }
                        },
                    ),
                )
            },
        ),
    )

    override suspend fun updateEvent(id: Int, draft: EventDraft): AppEvent = decodeData(
        api.put(
            "events/$id",
            body {
                put("name", draft.name)
                if (draft.description != null) put("description", draft.description)
                if (draft.startDate != null) put("start_date", draft.startDate)
                if (draft.endDate != null) put("end_date", draft.endDate)
                if (draft.budget != null) put("budget", draft.budget)
                put("status", draft.status)
            },
        ),
    )

    override suspend fun deleteEvent(id: Int) {
        api.delete("events/$id")
    }

    override suspend fun addEventMember(eventId: Int, name: String): AppEvent {
        api.post("events/$eventId/members", body { put("name", name) })
        return eventDetail(eventId)
    }

    override suspend fun removeEventMember(eventId: Int, memberId: Int): AppEvent {
        api.delete("events/$eventId/members/$memberId")
        return eventDetail(eventId)
    }

    override suspend fun addEventCategory(eventId: Int, name: String, color: String?): AppEvent {
        api.post(
            "events/$eventId/categories",
            body {
                put("name", name)
                if (color != null) put("color", color)
            },
        )
        return eventDetail(eventId)
    }

    override suspend fun addEventExpense(eventId: Int, draft: EventExpenseDraft): AppEvent {
        api.post(
            "events/$eventId/expenses",
            body {
                put("amount", draft.amount)
                put("paid_by_member_id", draft.paidByMemberId)
                put("date", draft.date)
                put("split_type", draft.splitType)
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                if (draft.note != null) put("note", draft.note)
                if (draft.merchant != null) put("merchant", draft.merchant)
                put(
                    "participant_ids",
                    kotlinx.serialization.json.JsonArray(draft.participantIds.map { kotlinx.serialization.json.JsonPrimitive(it) }),
                )
            },
        )
        return eventDetail(eventId)
    }

    override suspend fun updateEventExpense(eventId: Int, expenseId: Int, draft: EventExpenseDraft): AppEvent {
        api.put(
            "events/$eventId/expenses/$expenseId",
            body {
                put("amount", draft.amount)
                put("paid_by_member_id", draft.paidByMemberId)
                put("date", draft.date)
                put("split_type", draft.splitType)
                if (draft.categoryId != null) put("category_id", draft.categoryId)
                if (draft.note != null) put("note", draft.note)
                if (draft.merchant != null) put("merchant", draft.merchant)
                put(
                    "participant_ids",
                    kotlinx.serialization.json.JsonArray(draft.participantIds.map { kotlinx.serialization.json.JsonPrimitive(it) }),
                )
            },
        )
        return eventDetail(eventId)
    }

    override suspend fun deleteEventExpense(eventId: Int, expenseId: Int): AppEvent {
        api.delete("events/$eventId/expenses/$expenseId")
        return eventDetail(eventId)
    }

    override suspend fun settleEvent(eventId: Int, transfer: EventTransfer): AppEvent {
        api.post("events/$eventId/settlements/calculate")
        return eventDetail(eventId)
    }

    /** Re-reads an event and attaches its members, categories, expenses and settlements. */
    suspend fun eventDetail(eventId: Int): AppEvent {
        val event: AppEvent = decodeData(api.get("events/$eventId"))
        val members: List<EventMember> = decodeNullableData(api.get("events/$eventId/members")) ?: emptyList()
        val categories: List<EventCategory> = decodeNullableData(api.get("events/$eventId/categories")) ?: emptyList()
        val expenses = allEventExpenses(eventId)
        val settlements: List<EventSettlement> =
            decodeNullableData(api.get("events/$eventId/settlements")) ?: emptyList()
        return event.copy(
            members = members,
            categories = categories,
            expenses = expenses,
            settled = settlements,
        )
    }

    /**
     * The expenses endpoint paginates (20/page by default). Reading only the
     * first page under-reported totals and category breakdowns, so walk every
     * page with a large page size.
     */
    private suspend fun allEventExpenses(eventId: Int): List<EventExpense> {
        val rows = mutableListOf<EventExpense>()
        var page = 1
        while (true) {
            val (batch, pagination) = decodePage<EventExpense>(
                api.get(
                    "events/$eventId/expenses",
                    mapOf("page" to "$page", "per_page" to "100"),
                ),
            )
            rows += batch
            val pages = pagination?.pages ?: 1
            if (batch.isEmpty() || page >= pages) break
            page++
        }
        return rows
    }

    suspend fun calculateSettlements(eventId: Int): List<EventSettlement> {
        val text = api.post("events/$eventId/settlements/calculate")
        return decodeNullableData<List<EventSettlement>>(text) ?: emptyList()
    }

    suspend fun completeSettlement(eventId: Int, settlementId: Int) {
        api.put("events/$eventId/settlements/$settlementId", buildJsonObject {
            put("is_completed", true)
        }.toString())
    }

    /** Creates an invite code that up to 10 people can use. */
    suspend fun createJoinCode(eventId: Int): String {
        val text = api.post(
            "events/$eventId/join-codes",
            buildJsonObject { put("max_uses", 10) }.toString(),
        )
        val payload: JoinCode = decodeData(text)
        return payload.code
    }

    override suspend fun joinByCode(code: String, memberId: Int?): AppEvent = decodeData(
        api.post("events/join-by-code", buildJsonObject {
            put("code", code)
            if (memberId != null) put("member_id", memberId)
        }.toString()),
    )

    override suspend fun previewJoinCode(code: String): JoinPreview =
        decodeData(api.get("events/join-by-code/${code.trim().uppercase()}"))

    override suspend fun eventDashboard(eventId: Int): EventDashboard =
        decodeData(api.get("events/$eventId/dashboard"))

    override suspend fun updateEventStatus(eventId: Int, status: String): AppEvent =
        decodeData(api.put("events/$eventId", buildJsonObject { put("status", status) }.toString()))
}

@kotlinx.serialization.Serializable
data class JoinCode(
    val id: Int = 0,
    val code: String = "",
    val event_id: Int = 0,
)

/** `GET /savings-pots/{id}/transactions` wraps rows in an object. */
@kotlinx.serialization.Serializable
data class PotTransactionPage(
    val transactions: List<PotTransaction> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pages: Int = 1,
)

/** Login/logout live here so the ViewModel never builds URLs. */
class AuthRepository(private val api: ServerApi) {

    suspend fun login(email: String, password: String): AuthResult {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString()
        return decodeNullableData(api.post("auth/login", body))
            ?: throw ApiException(0, "EMPTY", "Login failed.")
    }

    suspend fun logout() {
        runCatching { api.post("auth/logout") }
    }
}

@Suppress("unused")
private val keep = JsonPrimitive("")
