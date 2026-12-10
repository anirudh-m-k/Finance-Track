package com.financetrack.data

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong

@Serializable
data class AppEvent(
    val id: Int = 0,
    val user_id: String = "",
    val name: String = "",
    val description: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val budget: Double? = null,
    val status: String = "planning", // planning | active | completed | archived
    val members: List<EventMember> = emptyList(),
    val categories: List<EventCategory> = emptyList(),
    val expenses: List<EventExpense> = emptyList(),
    val settled: List<EventSettlement> = emptyList(),
    // Server-provided summary fields (present on list responses)
    val member_count: Int = 0,
    val expense_count: Int = 0,
    val total_spent: Double = 0.0,
    val join_code: String? = null,
    val can_update_status: Boolean = false,
) {
    /**
     * Server aggregate when present (list responses and detail), otherwise the
     * sum of the loaded expenses. The server value is authoritative.
     */
    val totalSpent: Double
        get() = if (total_spent != 0.0) total_spent else expenses.sumOf { it.amount }

    /** Server member count on list responses; loaded members take precedence. */
    val memberCount: Int
        get() = if (members.isNotEmpty()) members.size else member_count
    val budgetRemaining: Double? get() = budget?.let { it - totalSpent }
    val budgetUsedPercent: Double?
        get() = budget?.takeIf { it > 0 }?.let { totalSpent / it * 100 }
}

@Serializable
data class EventMember(
    val id: Int = 0,
    val name: String = "",
    val nickname: String? = null,
    val color: String = "#6366F1",
    val is_organizer: Boolean = false,
    val linked_user_id: String? = null,
)

@Serializable
data class EventCategory(
    val id: Int = 0,
    val name: String = "",
    val color: String = "#94A3B8",
)

@Serializable
data class EventExpense(
    val id: Int = 0,
    val amount: Double = 0.0,
    val category_id: Int? = null,
    val paid_by_member_id: Int = 0,
    val date: String = "",
    val note: String? = null,
    val merchant: String? = null,
    val split_type: String = "equal",
    val splits: List<EventSplit> = emptyList(),
)

@Serializable
data class EventSplit(
    val member_id: Int = 0,
    val amount: Double = 0.0,
    val percentage: Double? = null,
    val is_settled: Boolean = false,
)

@Serializable
data class EventSettlement(
    val id: Int = 0,
    val event_id: Int = 0,
    val from_member_id: Int = 0,
    val from_member_name: String? = null,
    val to_member_id: Int = 0,
    val to_member_name: String? = null,
    val amount: Double = 0.0,
    val is_completed: Boolean = false,
    val completed_at: String? = null,
)

@Serializable
data class EventDashboard(
    val summary: EventDashboardSummary = EventDashboardSummary(),
    val budget: EventBudget? = null,
    val category_breakdown: List<EventCategoryBreakdown> = emptyList(),
    val member_spending: List<EventMemberSpending> = emptyList(),
    val daily_spending: List<EventDailySpending> = emptyList(),
    val recent_expenses: List<EventExpense> = emptyList(),
)

@Serializable
data class EventDashboardSummary(
    val total_spent: Double = 0.0,
    val budget: Double? = null,
    val remaining: Double? = null,
    val percent_used: Double? = null,
    val member_count: Int = 0,
    val avg_per_member: Double = 0.0,
    val expense_count: Int = 0,
    val pending_settlements: Int = 0,
    val daily_burn_rate: Double = 0.0,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class EventBudget(
    val total: Double = 0.0,
    val spent: Double = 0.0,
    val remaining: Double? = null,
    val percent_used: Double? = null,
    val daily_burn: Double = 0.0,
    val projected_total: Double? = null,
    val days_elapsed: Int = 0,
    val days_remaining: Int? = null,
)

@Serializable
data class EventCategoryBreakdown(
    val category_id: Int = 0,
    val name: String = "Uncategorized",
    val color: String = "#6366F1",
    val total: Double = 0.0,
    val count: Int = 0,
)

@Serializable
data class EventMemberSpending(
    val member_id: Int = 0,
    val name: String = "",
    val color: String = "#6366F1",
    val paid: Double = 0.0,
    val owed: Double = 0.0,
    val net: Double = 0.0,
)

@Serializable
data class EventDailySpending(
    val date: String = "",
    val total: Double = 0.0,
    val count: Int = 0,
)

@Serializable
data class JoinPreview(
    val event: JoinPreviewEvent = JoinPreviewEvent(),
    val members: List<EventMember> = emptyList(),
    val already_joined: Boolean = false,
)

@Serializable
data class JoinPreviewEvent(
    val id: Int = 0,
    val name: String = "",
    val member_count: Int = 0,
)

data class EventDraft(
    val name: String,
    val description: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val budget: Double? = null,
    val status: String = "planning",
    val members: List<String> = emptyList(),
)

data class EventExpenseDraft(
    val amount: Double,
    val categoryId: Int?,
    val paidByMemberId: Int,
    val date: String,
    val note: String? = null,
    val merchant: String? = null,
    val participantIds: List<Int>,
    val splitType: String = "equal",
    val customAmounts: Map<Int, Double> = emptyMap(),
)

data class MemberBalance(
    val memberId: Int,
    val name: String,
    val color: String,
    val paid: Double,
    val share: Double,
    val net: Double,
)

data class EventTransfer(
    val fromMemberId: Int,
    val fromName: String,
    val toMemberId: Int,
    val toName: String,
    val amount: Double,
)

/** Mirrors the Flask SplitService / SettlementService behaviour. */
object EventMath {

    /** Equal split with penny distribution: 100 / 3 → 33.34, 33.33, 33.33. */
    fun equalSplits(total: Double, memberIds: List<Int>): Map<Int, Double> {
        if (memberIds.isEmpty()) return emptyMap()
        val cents = (total * 100).roundToLong()
        val base = cents / memberIds.size
        val remainder = (cents % memberIds.size).toInt()
        return memberIds.mapIndexed { index, id ->
            id to (base + if (index < remainder) 1 else 0) / 100.0
        }.toMap()
    }

    fun splitsFor(draft: EventExpenseDraft): List<EventSplit> {
        if (draft.participantIds.isEmpty()) return emptyList()
        return if (draft.splitType == "custom" && draft.customAmounts.isNotEmpty()) {
            draft.participantIds.mapNotNull { id ->
                draft.customAmounts[id]?.let { EventSplit(member_id = id, amount = it) }
            }
        } else {
            equalSplits(draft.amount, draft.participantIds).map { (id, amount) ->
                EventSplit(member_id = id, amount = amount)
            }
        }
    }

    fun balances(event: AppEvent): List<MemberBalance> = event.members.map { member ->
        val paid = event.expenses.filter { it.paid_by_member_id == member.id }.sumOf { it.amount }
        val share = event.expenses.sumOf { expense ->
            expense.splits.filter { it.member_id == member.id }.sumOf { it.amount }
        }
        MemberBalance(
            memberId = member.id,
            name = member.name,
            color = member.color,
            paid = paid,
            share = share,
            net = ((paid - share) * 100).roundToLong() / 100.0,
        )
    }.sortedByDescending { it.net }

    /** Greedy minimum-transaction suggestion, largest debtor → largest creditor. */
    fun settlements(event: AppEvent): List<EventTransfer> {
        val settledPairs = event.settled.filter { it.is_completed }
            .map { it.from_member_id to it.to_member_id }.toSet()

        val creditors = balances(event).filter { it.net > 0.005 }
            .map { it.memberId to it.net }.toMutableList()
        val debtors = balances(event).filter { it.net < -0.005 }
            .map { it.memberId to -it.net }.toMutableList()

        val names = event.members.associate { it.id to it.name }
        val out = mutableListOf<EventTransfer>()
        var ci = 0
        var di = 0
        while (ci < creditors.size && di < debtors.size) {
            val (creditor, credit) = creditors[ci]
            val (debtor, debt) = debtors[di]
            val amount = min(credit, debt)
            if (amount > 0.005 && (debtor to creditor) !in settledPairs) {
                out += EventTransfer(
                    fromMemberId = debtor,
                    fromName = names[debtor] ?: "Member",
                    toMemberId = creditor,
                    toName = names[creditor] ?: "Member",
                    amount = (amount * 100).roundToLong() / 100.0,
                )
            }
            creditors[ci] = creditor to ((credit - amount) * 100).roundToLong() / 100.0
            debtors[di] = debtor to ((debt - amount) * 100).roundToLong() / 100.0
            if (abs(creditors[ci].second) < 0.005) ci++
            if (abs(debtors[di].second) < 0.005) di++
        }
        return out
    }

    fun categoryBreakdown(event: AppEvent): List<Pair<String, Double>> {
        val total = event.totalSpent
        return event.expenses
            .groupBy { expense ->
                event.categories.firstOrNull { it.id == expense.category_id }?.name ?: "Uncategorized"
            }
            .map { (name, list) ->
                val sum = list.sumOf { it.amount }
                name to if (total > 0) sum else 0.0
            }
            .sortedByDescending { it.second }
    }

    fun defaultCategories(): List<EventCategory> = listOf(
        "Flights", "Stay", "Food", "Transport", "Activities", "Shopping", "Bills", "Other",
    ).mapIndexed { index, name ->
        EventCategory(
            id = index + 1,
            name = name,
            color = listOf(
                "#3B82F6", "#8B5CF6", "#EF4444", "#F59E0B",
                "#22C55E", "#EC4899", "#06B6D4", "#94A3B8",
            )[index],
        )
    }

    val memberColors = listOf(
        "#6366F1", "#22C55E", "#F59E0B", "#EC4899", "#06B6D4", "#8B5CF6", "#EF4444", "#14B8A6",
    )
}
