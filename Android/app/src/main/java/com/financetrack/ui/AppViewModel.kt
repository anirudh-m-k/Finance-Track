package com.financetrack.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financetrack.data.Account
import com.financetrack.data.AccountDraft
import com.financetrack.data.ApiException
import com.financetrack.data.AppNotification
import com.financetrack.data.AppEvent
import com.financetrack.data.AuthRepository
import com.financetrack.data.AuthSession
import com.financetrack.data.Budget
import com.financetrack.data.BudgetDraft
import com.financetrack.data.BudgetHistoryEntry
import com.financetrack.data.BudgetTransaction
import com.financetrack.data.BudgetTransactions
import com.financetrack.data.CacheStore
import com.financetrack.data.CalendarEvent
import com.financetrack.data.Category
import com.financetrack.data.DashboardData
import com.financetrack.data.EventDraft
import com.financetrack.data.EventDashboard
import com.financetrack.data.EventExpenseDraft
import com.financetrack.data.JoinPreview
import com.financetrack.data.EventTransfer
import com.financetrack.data.Expense
import com.financetrack.data.ExpenseDraft
import com.financetrack.data.FinanceRepository
import com.financetrack.data.Goal
import com.financetrack.data.GoalDraft
import com.financetrack.data.Income
import com.financetrack.data.IncomeDraft
import com.financetrack.data.PotDraft
import com.financetrack.data.Recurring
import com.financetrack.data.RecurringDraft
import com.financetrack.data.SavingsPot
import com.financetrack.data.ServerApi
import com.financetrack.data.ServerRepository
import com.financetrack.data.Snapshot
import com.financetrack.data.UserSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AppData(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val income: List<Income> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val pots: List<SavingsPot> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
    val dashboard: DashboardData? = null,
    val settings: UserSettings = UserSettings(),
    val calendar: List<CalendarEvent> = emptyList(),
    val events: List<AppEvent> = emptyList(),
) {
    val expenseCategories: List<Category> get() = categories.filter { it.type == "expense" }
    val incomeCategories: List<Category> get() = categories.filter { it.type == "income" }
    val isEmpty: Boolean get() = expenses.isEmpty() && income.isEmpty()
}

data class UiState(
    val data: AppData = AppData(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val lastSynced: Long = 0L,
)

class AppViewModel(context: Context) : ViewModel() {

    private val appContext = context.applicationContext

    val session = AuthSession(appContext)
    private val cache = CacheStore(appContext)
    private val api = ServerApi(tokenProvider = { session.tokens.token() })
    private val auth = AuthRepository(api)
    private val repo: FinanceRepository =
        ServerRepository(api, cache, userIdProvider = { session.userId })

    private val admin = com.financetrack.data.AdminRepository(api)

    data class AdminUiState(
        val dashboard: com.financetrack.data.AdminDashboard? = null,
        val users: List<com.financetrack.data.AdminUser> = emptyList(),
        val totalUsers: Int = 0,
        val detail: com.financetrack.data.AdminUserDetail? = null,
        val logs: List<com.financetrack.data.AdminAuditLog> = emptyList(),
        val loading: Boolean = false,
        val busy: Boolean = false,
        val error: String? = null,
        val search: String = "",
        val statusFilter: String? = null,
    )

    private val _admin = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _admin.asStateFlow()

    val role: StateFlow<String> = session.role

    /** Probed once per session so a role granted on the web shows up without re-login. */
    private var adminProbed = false

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _eventDashboards = MutableStateFlow<Map<Int, EventDashboard>>(emptyMap())
    val eventDashboards: StateFlow<Map<Int, EventDashboard>> = _eventDashboards.asStateFlow()

    data class BudgetDetailUiState(
        val history: List<BudgetHistoryEntry> = emptyList(),
        val transactions: List<BudgetTransaction> = emptyList(),
        val page: Int = 1,
        val hasNext: Boolean = false,
        val loading: Boolean = false,
        val error: String? = null,
    )

    private val _budgetDetails = MutableStateFlow<Map<Int, BudgetDetailUiState>>(emptyMap())
    val budgetDetails: StateFlow<Map<Int, BudgetDetailUiState>> = _budgetDetails.asStateFlow()

    data class UpdateUiState(
        val checking: Boolean = false,
        val info: com.financetrack.update.UpdateInfo? = null,
        val downloading: Boolean = false,
        val progress: Int = 0,
        val readyFile: File? = null,
        val upToDate: Boolean = false,
        val error: String? = null,
    )

    private val updateStore = com.financetrack.update.UpdateStore(appContext)
    private val _update = MutableStateFlow(UpdateUiState(info = updateStore.load()))
    val updateState: StateFlow<UpdateUiState> = _update.asStateFlow()

    fun refreshStoredUpdate() {
        if (_update.value.info == null) _update.value = _update.value.copy(info = updateStore.load())
    }

    fun checkForUpdates() {
        if (_update.value.checking) return
        viewModelScope.launch {
            _update.value = _update.value.copy(checking = true, error = null, upToDate = false)
            val result = withContext(Dispatchers.IO) {
                runCatching { com.financetrack.update.UpdateChecker().latest() }
            }
            result.onSuccess { info ->
                updateStore.save(info)
                _update.value = _update.value.copy(
                    checking = false,
                    info = info,
                    upToDate = info == null,
                )
            }.onFailure { failure ->
                _update.value = _update.value.copy(
                    checking = false,
                    error = failure.message ?: "Could not check for updates",
                )
            }
        }
    }

    fun downloadUpdate() {
        val info = _update.value.info ?: return
        if (_update.value.downloading) return
        viewModelScope.launch {
            _update.value = _update.value.copy(downloading = true, progress = 0, error = null)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    com.financetrack.update.UpdateInstaller(appContext).download(info) { progress ->
                        _update.value = _update.value.copy(progress = progress)
                    }
                }
            }
            result.onSuccess { file ->
                _update.value = _update.value.copy(downloading = false, progress = 100, readyFile = file)
            }.onFailure { failure ->
                _update.value = _update.value.copy(
                    downloading = false,
                    error = failure.message ?: "Download failed",
                )
            }
        }
    }

    fun installUpdate() {
        val file = _update.value.readyFile ?: return
        val installer = com.financetrack.update.UpdateInstaller(appContext)
        if (!installer.canInstall()) {
            runCatching { installer.unknownSourcesIntent()?.let { appContext.startActivity(it) } }
            _messages.tryEmit("Allow FinanceTrack to install unknown apps, then tap Install again.")
            return
        }
        runCatching { installer.install(file) }
            .onFailure { _messages.tryEmit(it.message ?: "Could not open the installer") }
    }

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _loginBusy = MutableStateFlow(false)
    val loginBusy: StateFlow<Boolean> = _loginBusy.asStateFlow()

    init {
        session.tokens.token()?.let { restoreFromCache() }
        if (session.signedIn.value) refresh()
        // Surface an update banner immediately; the worker continues hourly checks.
        checkForUpdates()
    }

    // ---------- auth ----------

    fun login(email: String, password: String) {
        if (_loginBusy.value) return
        viewModelScope.launch {
            _loginBusy.value = true
            _loginError.value = null
            try {
                val result = auth.login(email.trim().lowercase(), password)
                session.onLoggedIn(result)
                _state.value = UiState()
                refresh()
            } catch (e: ApiException) {
                _loginError.value = if (e.status == 429) {
                    "Too many attempts. Wait a minute and try again."
                } else if (e.status == 401 || e.code == "INVALID_CREDENTIALS") {
                    "Incorrect email or password."
                } else {
                    e.message
                }
            } catch (e: Exception) {
                _loginError.value = e.message ?: "Sign in failed."
            } finally {
                _loginBusy.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            // Best effort: revoke server-side, then wipe locally regardless.
            runCatching { auth.logout() }
            endSession()
        }
    }

    private fun endSession() {
        session.endSession()
        cache.clear()
        _state.value = UiState()
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    // ---------- reads ----------

    fun loadDashboard(dateFrom: String? = null, dateTo: String? = null) {
        viewModelScope.launch {
            runCatching { serverRepo().dashboard(dateFrom, dateTo) }
                .onSuccess { dashboard ->
                    _state.value = _state.value.copy(data = _state.value.data.copy(dashboard = dashboard))
                }
                .onFailure { failure ->
                    if (failure is ApiException && failure.isAuthError) endSession()
                    else _messages.emit(failure.message ?: "Could not load dashboard")
                }
        }
    }

    fun loadBudgetDetail(budgetId: Int) {
        viewModelScope.launch {
            _budgetDetails.value = _budgetDetails.value + (budgetId to BudgetDetailUiState(loading = true))
            runCatching {
                val history = serverRepo().budgetHistory(budgetId)
                val transactions = serverRepo().budgetTransactions(budgetId, 1)
                history to transactions
            }.onSuccess { (history, transactions) ->
                _budgetDetails.value = _budgetDetails.value + (budgetId to BudgetDetailUiState(
                    history = history,
                    transactions = transactions.transactions,
                    page = transactions.page,
                    hasNext = transactions.has_next,
                ))
            }.onFailure { failure ->
                _budgetDetails.value = _budgetDetails.value + (budgetId to BudgetDetailUiState(
                    error = failure.message ?: "Could not load budget history",
                ))
            }
        }
    }

    fun loadMoreBudgetTransactions(budgetId: Int) {
        val current = _budgetDetails.value[budgetId] ?: return
        if (current.loading || !current.hasNext) return
        viewModelScope.launch {
            _budgetDetails.value = _budgetDetails.value + (budgetId to current.copy(loading = true))
            runCatching { serverRepo().budgetTransactions(budgetId, current.page + 1) }
                .onSuccess { page ->
                    _budgetDetails.value = _budgetDetails.value + (budgetId to current.copy(
                        transactions = current.transactions + page.transactions,
                        page = page.page,
                        hasNext = page.has_next,
                        loading = false,
                    ))
                }
                .onFailure { failure ->
                    _budgetDetails.value = _budgetDetails.value + (budgetId to current.copy(
                        loading = false,
                        error = failure.message,
                    ))
                }
        }
    }

    fun loadEventAnalytics(eventId: Int) {
        viewModelScope.launch {
            runCatching { serverRepo().eventDashboard(eventId) }
                .onSuccess { data ->
                    _eventDashboards.value = _eventDashboards.value + (eventId to data)
                }
                .onFailure { _messages.emit(it.message ?: "Could not load analytics") }
        }
    }

    fun updateEventStatus(eventId: Int, status: String) {
        viewModelScope.launch {
            runCatching {
                serverRepo().updateEventStatus(eventId, status)
                serverRepo().eventDetail(eventId)
            }.onSuccess { detail ->
                _state.value = _state.value.copy(
                    data = _state.value.data.copy(
                        events = _state.value.data.events.filter { it.id != eventId } + detail,
                    ),
                )
            }.onFailure { _messages.emit(it.message ?: "Could not update status") }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = _state.value.data.isEmpty)
            try {
                val data = fetchAll()
                _state.value = _state.value.copy(
                    data = data,
                    loading = false,
                    error = null,
                    offline = false,
                    lastSynced = System.currentTimeMillis(),
                )
                persist(data)
            } catch (e: ApiException) {
                if (e.isAuthError) {
                    endSession()
                    return@launch
                }
                _state.value = _state.value.copy(
                    loading = false,
                    offline = e.status == 0,
                    error = if (e.status == 0) null else e.message,
                )
                if (e.status != 0) _messages.emit(e.message)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message)
                _messages.emit(e.message ?: "Refresh failed")
            }
        }
    }

    private suspend fun fetchAll(): AppData {
        val payload = repo.notifications()
        return AppData(
            accounts = repo.accounts(),
            categories = repo.categories(),
            expenses = repo.expenses(),
            income = repo.income(),
            budgets = repo.budgets(),
            goals = repo.goals(),
            pots = repo.pots(),
            recurring = repo.recurring(),
            notifications = payload.notifications,
            unreadCount = payload.unread_count,
            dashboard = runCatching { repo.dashboard() }.getOrNull(),
            settings = runCatching { repo.settings() }.getOrDefault(UserSettings()),
            events = runCatching { repo.events() }.getOrDefault(emptyList()),
        )
    }

    private fun persist(data: AppData) {
        val userId = session.userId ?: return
        cache.save(
            Snapshot(
                user_id = userId,
                synced_at = System.currentTimeMillis(),
                accounts = data.accounts,
                categories = data.categories,
                expenses = data.expenses,
                income = data.income,
                budgets = data.budgets,
                goals = data.goals,
                pots = data.pots,
                recurring = data.recurring,
                notifications = data.notifications,
                settings = data.settings,
                events = data.events,
            ),
        )
    }

    private fun restoreFromCache() {
        val userId = session.userId ?: return
        val snapshot = cache.load(userId) ?: return
        _state.value = _state.value.copy(
            data = AppData(
                accounts = snapshot.accounts,
                categories = snapshot.categories,
                expenses = snapshot.expenses,
                income = snapshot.income,
                budgets = snapshot.budgets,
                goals = snapshot.goals,
                pots = snapshot.pots,
                recurring = snapshot.recurring,
                notifications = snapshot.notifications,
                unreadCount = snapshot.notifications.count { !it.is_read },
                settings = snapshot.settings,
                events = snapshot.events,
            ),
            lastSynced = snapshot.synced_at,
            offline = true,
        )
    }

    fun loadCalendar(start: String, end: String) {
        viewModelScope.launch {
            runCatching { repo.calendarEvents(start, end) }
                .onSuccess { events ->
                    _state.value = _state.value.copy(data = _state.value.data.copy(calendar = events))
                }
        }
    }

    // ---------- mutations ----------

    fun addExpense(draft: ExpenseDraft, onDone: () -> Unit = {}) = mutate({ repo.addExpense(draft) }, onDone)
    fun updateExpense(id: Int, draft: ExpenseDraft, onDone: () -> Unit = {}) = mutate({ repo.updateExpense(id, draft) }, onDone)
    fun deleteExpense(id: Int) = mutate({ repo.deleteExpense(id) })

    fun addIncome(draft: IncomeDraft, onDone: () -> Unit = {}) = mutate({ repo.addIncome(draft) }, onDone)
    fun updateIncome(id: Int, draft: IncomeDraft, onDone: () -> Unit = {}) = mutate({ repo.updateIncome(id, draft) }, onDone)
    fun deleteIncome(id: Int) = mutate({ repo.deleteIncome(id) })

    fun addAccount(draft: AccountDraft, onDone: () -> Unit = {}) = mutate({ repo.addAccount(draft) }, onDone)
    fun updateAccount(id: Int, draft: AccountDraft, onDone: () -> Unit = {}) = mutate({ repo.updateAccount(id, draft) }, onDone)
    fun deleteAccount(id: Int) = mutate({ repo.deleteAccount(id) })
    fun transfer(from: Int, to: Int, amount: Double, onDone: () -> Unit = {}) =
        mutate({ repo.transfer(from, to, amount) }, onDone)

    fun addBudget(draft: BudgetDraft, onDone: () -> Unit = {}) = mutate({ repo.addBudget(draft) }, onDone)
    fun updateBudget(id: Int, draft: BudgetDraft, onDone: () -> Unit = {}) = mutate({ repo.updateBudget(id, draft) }, onDone)
    fun deleteBudget(id: Int) = mutate({ repo.deleteBudget(id) })

    fun addGoal(draft: GoalDraft, onDone: () -> Unit = {}) = mutate({ repo.addGoal(draft) }, onDone)
    fun updateGoal(id: Int, draft: GoalDraft, onDone: () -> Unit = {}) = mutate({ repo.updateGoal(id, draft) }, onDone)
    fun deleteGoal(id: Int) = mutate({ repo.deleteGoal(id) })
    fun contribute(goalId: Int, amount: Double, accountId: Int?, notes: String?, onDone: () -> Unit = {}) =
        mutate({ repo.contribute(goalId, amount, accountId, notes) }, onDone)
    fun withdrawGoal(goalId: Int, amount: Double, accountId: Int?, notes: String?, onDone: () -> Unit = {}) =
        mutate({ repo.withdrawGoal(goalId, amount, accountId, notes) }, onDone)

    fun addPot(draft: PotDraft, onDone: () -> Unit = {}) = mutate({ repo.addPot(draft) }, onDone)
    fun updatePot(id: Int, draft: PotDraft, onDone: () -> Unit = {}) = mutate({ repo.updatePot(id, draft) }, onDone)
    fun deletePot(id: Int, refundAccountId: Int?) = mutate({ repo.deletePot(id, refundAccountId) })
    fun depositPot(id: Int, amount: Double, accountId: Int?, notes: String?, onDone: () -> Unit = {}) =
        mutate({ repo.depositPot(id, amount, accountId, notes) }, onDone)
    fun withdrawPot(id: Int, amount: Double, accountId: Int?, notes: String?, onDone: () -> Unit = {}) =
        mutate({ repo.withdrawPot(id, amount, accountId, notes) }, onDone)

    fun addRecurring(draft: RecurringDraft, onDone: () -> Unit = {}) = mutate({ repo.addRecurring(draft) }, onDone)
    fun updateRecurring(id: Int, draft: RecurringDraft, onDone: () -> Unit = {}) = mutate({ repo.updateRecurring(id, draft) }, onDone)
    fun deleteRecurring(id: Int) = mutate({ repo.deleteRecurring(id) })
    fun toggleRecurringPause(id: Int) = mutate({ repo.toggleRecurringPause(id) })
    fun skipRecurring(id: Int) = mutate({ repo.skipRecurring(id) })

    fun markNotificationRead(id: Int) = mutate({ repo.markNotificationRead(id) }, silent = true)
    fun markAllNotificationsRead() = mutate({ repo.markAllNotificationsRead() })
    fun deleteNotification(id: Int) = mutate({ repo.deleteNotification(id) }, silent = true)

    fun deleteAllNotifications() = mutate({ repo.deleteAllNotifications() })

    fun updateSettings(body: Map<String, String>) = mutate({ repo.updateSettings(body) })
    fun addCategory(name: String, type: String, color: String?, onDone: () -> Unit = {}) =
        mutate({ repo.addCategory(name, type, color) }, onDone)
    fun deleteCategory(id: Int) = mutate({ repo.deleteCategory(id) })

    fun addEvent(draft: EventDraft, onDone: () -> Unit = {}) = mutate({ repo.addEvent(draft) }, onDone)
    fun updateEvent(id: Int, draft: EventDraft, onDone: () -> Unit = {}) = mutate({ repo.updateEvent(id, draft) }, onDone)
    fun deleteEvent(id: Int, onDone: () -> Unit = {}) = mutate({ repo.deleteEvent(id) }, onDone)
    fun addEventMember(eventId: Int, name: String) = mutate({ repo.addEventMember(eventId, name) })
    fun removeEventMember(eventId: Int, memberId: Int) = mutate({ repo.removeEventMember(eventId, memberId) })
    fun addEventCategory(eventId: Int, name: String, color: String?) =
        mutate({ repo.addEventCategory(eventId, name, color) })
    fun addEventExpense(eventId: Int, draft: EventExpenseDraft, onDone: () -> Unit = {}) =
        mutate({ repo.addEventExpense(eventId, draft) }, onDone)
    fun updateEventExpense(eventId: Int, expenseId: Int, draft: EventExpenseDraft, onDone: () -> Unit = {}) =
        mutate({ repo.updateEventExpense(eventId, expenseId, draft) }, onDone)
    fun deleteEventExpense(eventId: Int, expenseId: Int) = mutate({ repo.deleteEventExpense(eventId, expenseId) })
    fun settleEvent(eventId: Int, transfer: EventTransfer) = mutate({ repo.settleEvent(eventId, transfer) })

    /** Loads members/categories/expenses/settlements for one event. */
    fun loadEventDetail(eventId: Int) {
        viewModelScope.launch {
            runCatching { serverRepo().eventDetail(eventId) }
                .onSuccess { detail ->
                    _state.value = _state.value.copy(
                        data = _state.value.data.copy(
                            events = _state.value.data.events.filter { it.id != eventId } + detail,
                        ),
                    )
                }
                .onFailure { failure ->
                    if (failure is ApiException && failure.isAuthError) endSession()
                    else _messages.emit(failure.message ?: "Could not load the event")
                }
        }
    }

    fun calculateSettlements(eventId: Int) {
        viewModelScope.launch {
            runCatching {
                serverRepo().calculateSettlements(eventId)
                serverRepo().eventDetail(eventId)
            }.onSuccess { detail ->
                _state.value = _state.value.copy(
                    data = _state.value.data.copy(
                        events = _state.value.data.events.filter { it.id != eventId } + detail,
                    ),
                )
            }.onFailure { _messages.emit(it.message ?: "Could not calculate") }
        }
    }

    fun completeSettlement(eventId: Int, settlementId: Int) {
        viewModelScope.launch {
            runCatching {
                serverRepo().completeSettlement(eventId, settlementId)
                serverRepo().eventDetail(eventId)
            }.onSuccess { detail ->
                _state.value = _state.value.copy(
                    data = _state.value.data.copy(
                        events = _state.value.data.events.filter { it.id != eventId } + detail,
                    ),
                )
            }.onFailure { _messages.emit(it.message ?: "Could not settle") }
        }
    }

    fun createJoinCode(eventId: Int, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { serverRepo().createJoinCode(eventId) }
            result.exceptionOrNull()?.let { _messages.emit(it.message ?: "Could not create a code") }
            onResult(result)
        }
    }

    fun previewJoinCode(code: String, onResult: (Result<JoinPreview>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { serverRepo().previewJoinCode(code) }
            result.exceptionOrNull()?.let { _messages.emit(it.message ?: "Could not check the code") }
            onResult(result)
        }
    }

    fun joinByCode(code: String, memberId: Int? = null, onResult: (Result<AppEvent>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val joined = serverRepo().joinByCode(code.trim().uppercase(), memberId)
                // Refresh *before* navigating so the list is already up to date.
                refreshNow()
                joined
            }
            result.exceptionOrNull()?.let {
                val message = if (it is ApiException && it.code == "INVALID_CODE") {
                    "That code is invalid, expired, or has already been used."
                } else {
                    it.message ?: "Could not join"
                }
                _messages.emit(message)
            }
            onResult(result)
        }
    }

    /** Suspending refresh used when a caller must wait for the new state. */
    private suspend fun refreshNow() {
        val data = fetchAll()
        _state.value = _state.value.copy(
            data = data,
            error = null,
            offline = false,
            lastSynced = System.currentTimeMillis(),
        )
        persist(data)
    }

    private fun serverRepo(): ServerRepository = repo as ServerRepository

    fun setTheme(theme: String) = session.setTheme(theme)

    // ---------- admin ----------

    fun probeAdminAccess() {
        if (adminProbed) return
        adminProbed = true
        viewModelScope.launch {
            runCatching { admin.dashboard() }
                .onSuccess { dash ->
                    session.setRole("admin")
                    _admin.value = _admin.value.copy(dashboard = dash)
                }
                .onFailure { failure ->
                    if (failure is ApiException && failure.status == 403) session.setRole("user")
                }
        }
    }

    fun loadAdminDashboard() {
        adminProbed = true
        viewModelScope.launch {
            _admin.value = _admin.value.copy(loading = true, error = null)
            runCatching { admin.dashboard() }
                .onSuccess { dash ->
                    session.setRole("admin")
                    _admin.value = _admin.value.copy(dashboard = dash, loading = false)
                }
                .onFailure { failure ->
                    if (failure is ApiException && failure.status == 403) session.setRole("user")
                    _admin.value = _admin.value.copy(loading = false, error = failure.message)
                }
        }
    }

    fun loadAdminUsers(search: String? = null, status: String? = null) {
        viewModelScope.launch {
            _admin.value = _admin.value.copy(
                loading = true,
                error = null,
                search = search ?: _admin.value.search,
                statusFilter = status,
            )
            runCatching { admin.users(1, 50, search ?: _admin.value.search, status) }
                .onSuccess { (rows, pagination) ->
                    _admin.value = _admin.value.copy(
                        users = rows,
                        totalUsers = pagination?.total ?: rows.size,
                        loading = false,
                    )
                }
                .onFailure { failure ->
                    _admin.value = _admin.value.copy(loading = false, error = failure.message)
                }
        }
    }

    fun loadAdminUser(userId: String) {
        viewModelScope.launch {
            _admin.value = _admin.value.copy(loading = true, error = null)
            runCatching { admin.userDetail(userId) }
                .onSuccess { detail -> _admin.value = _admin.value.copy(detail = detail, loading = false) }
                .onFailure { failure ->
                    _admin.value = _admin.value.copy(loading = false, error = failure.message)
                }
        }
    }

    fun loadAdminLogs() {
        viewModelScope.launch {
            _admin.value = _admin.value.copy(loading = true, error = null)
            runCatching { admin.auditLogs(1, 50) }
                .onSuccess { (rows, _) -> _admin.value = _admin.value.copy(logs = rows, loading = false) }
                .onFailure { failure ->
                    _admin.value = _admin.value.copy(loading = false, error = failure.message)
                }
        }
    }

    fun adminSetActive(user: com.financetrack.data.AdminUser, active: Boolean) =
        adminMutate({ admin.setActive(user, active) }, user.id)

    fun adminSetRole(user: com.financetrack.data.AdminUser, newRole: String) =
        adminMutate({ admin.setRole(user, newRole) }, user.id)

    fun adminDeleteUser(
        user: com.financetrack.data.AdminUser,
        password: String,
        onDone: () -> Unit = {},
    ) = adminMutate({ admin.deleteUser(user, password); onDone() }, null)

    private fun adminMutate(block: suspend () -> Unit, reloadUserId: String?) {
        viewModelScope.launch {
            _admin.value = _admin.value.copy(busy = true)
            try {
                block()
                _messages.emit("Done")
                loadAdminUsers(status = _admin.value.statusFilter)
                reloadUserId?.let { loadAdminUser(it) }
                loadAdminLogs()
            } catch (e: ApiException) {
                if (e.isAuthError) endSession() else _messages.emit(e.message)
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Action failed")
            } finally {
                _admin.value = _admin.value.copy(busy = false)
            }
        }
    }

    /** Downloads a server-generated report (pdf/csv) as raw bytes. */
    fun downloadReport(kind: String, from: String, to: String, onResult: (Result<ByteArray>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                if (kind == "pdf") {
                    api.download("reports/export-pdf", mapOf("date_from" to from, "date_to" to to))
                } else {
                    api.download("reports/export", mapOf("period" to "monthly", "format" to "csv"))
                }
            }
            result.exceptionOrNull()?.let { failure ->
                if (failure is ApiException && failure.isAuthError) endSession()
            }
            onResult(result)
        }
    }

    /** Runs a write, then refreshes so the screen reflects server truth. */
    private fun mutate(block: suspend () -> Unit, onDone: () -> Unit = { }, silent: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            try {
                block()
                val data = fetchAll()
                _state.value = _state.value.copy(data = data, error = null, offline = false, lastSynced = System.currentTimeMillis())
                persist(data)
                onDone()
            } catch (e: ApiException) {
                if (e.isAuthError) {
                    endSession()
                    return@launch
                }
                if (!silent) _messages.emit(e.message)
            } catch (e: Exception) {
                if (!silent) _messages.emit(e.message ?: "Something went wrong")
            } finally {
                _state.value = _state.value.copy(busy = false)
            }
        }
    }
}
