package com.financetrack.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class AdminDashboard(
    val total_users: Int = 0,
    val active_users_today: Int = 0,
    val new_users_this_week: Int = 0,
)

@Serializable
data class AdminUser(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "user",
    val is_active: Boolean = true,
    val is_verified: Boolean = false,
    val last_login: String? = null,
    val created_at: String? = null,
)

@Serializable
data class AdminCounts(
    val accounts: Int = 0,
    val goals: Int = 0,
)

@Serializable
data class AdminAuditLog(
    val id: Int = 0,
    val action: String = "",
    val details: String? = null,
    val ip_address: String? = null,
    val created_at: String? = null,
)

@Serializable
data class AdminUserDetail(
    val user: AdminUser = AdminUser(),
    val counts: AdminCounts = AdminCounts(),
    val recent_activity: List<AdminAuditLog> = emptyList(),
)

/**
 * Admin surface. Authorisation is enforced by the server (`@admin_required`);
 * the server also refuses self-role-change, self-deactivation and self-delete.
 */
class AdminRepository(private val api: ServerApi) {

    suspend fun dashboard(): AdminDashboard =
        decodeData(api.get("admin/dashboard"))

    suspend fun users(
        page: Int = 1,
        perPage: Int = 50,
        search: String? = null,
        status: String? = null,
    ): Pair<List<AdminUser>, Pagination?> {
        val text = api.get(
            "admin/users",
            mapOf(
                "page" to "$page",
                "per_page" to "$perPage",
                "search" to search,
                "status" to status,
            ),
        )
        return decodePage(text)
    }

    suspend fun userDetail(userId: String): AdminUserDetail =
        decodeData(api.get("admin/users/$userId"))

    suspend fun auditLogs(
        page: Int = 1,
        perPage: Int = 50,
        userId: String? = null,
        action: String? = null,
    ): Pair<List<AdminAuditLog>, Pagination?> {
        val text = api.get(
            "admin/audit-logs",
            mapOf(
                "page" to "$page",
                "per_page" to "$perPage",
                "user_id" to userId,
                "action" to action,
            ),
        )
        return decodePage(text)
    }

    // ---- mutations ----

    suspend fun setActive(user: AdminUser, active: Boolean) {
        api.put("admin/users/${user.id}/status", """{"is_active":$active}""")
    }

    suspend fun setRole(user: AdminUser, role: String) {
        api.put(
            "admin/users/${user.id}/role",
            buildJsonObject {
                put("role", role)
            }.toString(),
        )
    }

    suspend fun deleteUser(user: AdminUser, adminPassword: String) {
        api.raw(
            "DELETE",
            "admin/users/${user.id}",
            body = buildJsonObject {
                put("password", adminPassword)
            }.toString(),
        )
    }
}
