package com.financetrack.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/**
 * Local cache of the last server payload. **Never authoritative** — it exists so
 * a cold start or a dropped connection can still render something, and it is
 * wiped on logout or when the token dies.
 */
@Serializable
data class Snapshot(
    val format: String = FORMAT,
    val version: Int = 3,
    val user_id: String = "",
    val synced_at: Long = 0L,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val income: List<Income> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val pots: List<SavingsPot> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val events: List<AppEvent> = emptyList(),
) {
    companion object {
        const val FORMAT = "financetrack-cache"
    }
}

class CacheStore(context: Context) {

    private val file = java.io.File(context.filesDir, "cache.json")

    /** Returns null when the cache belongs to a different account. */
    fun load(userId: String): Snapshot? {
        val text = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull() ?: return null
        val snapshot = runCatching {
            ApiJson.json.decodeFromString(Snapshot.serializer(), text)
        }.getOrNull() ?: return null
        return snapshot.takeIf { it.user_id == userId }
    }

    fun save(snapshot: Snapshot) {
        runCatching {
            val temp = java.io.File(file.parentFile, "cache.tmp")
            temp.writeText(ApiJson.json.encodeToString(Snapshot.serializer(), snapshot))
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
        }
    }

    fun clear() {
        runCatching { file.delete() }
    }
}
