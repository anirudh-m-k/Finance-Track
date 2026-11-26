package com.financetrack.data

import android.content.Context
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the JWT (via [TokenStore]) and the small amount of UI state that must
 * survive process death. There is exactly one way to lose a session: the token
 * expires, is revoked, or the user logs out.
 */
class AuthSession(context: Context) {

    val tokens = TokenStore(context)

    private val prefs = context.applicationContext.getSharedPreferences("ft_prefs", Context.MODE_PRIVATE)

    private val _signedIn = MutableStateFlow(tokens.isUsable())
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _email = MutableStateFlow(tokens.email())
    val email: StateFlow<String?> = _email.asStateFlow()

    private val _role = MutableStateFlow(prefs.getString(KEY_ROLE, "user") ?: "user")
    val role: StateFlow<String> = _role.asStateFlow()

    private val _theme = MutableStateFlow(prefs.getString(KEY_THEME, "dark") ?: "dark")
    val theme: StateFlow<String> = _theme.asStateFlow()

    /** Emitted once when the server rejects the token; the UI navigates to login. */
    private val _sessionExpired = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    val userId: String? get() = tokens.userId()

    fun onLoggedIn(result: AuthResult) {
        tokens.save(result.token, result.user.id, result.user.email)
        setRole(result.user.role)
        _email.value = result.user.email
        _signedIn.value = true
    }

    /**
     * Called on logout *and* on any 401. Idempotent, and guards against a retry
     * storm by only emitting once while a session is considered active.
     */
    fun endSession() {
        val wasSignedIn = _signedIn.value
        tokens.clear()
        _email.value = null
        _signedIn.value = false
        if (wasSignedIn) _sessionExpired.tryEmit(Unit)
    }

    /** Kept in sync with the server: re-checked when the admin probe runs. */
    fun setRole(role: String) {
        if (role == _role.value) return
        _role.value = role
        prefs.edit().putString(KEY_ROLE, role).apply()
    }

    fun setTheme(theme: String) {
        _theme.value = theme
        prefs.edit().putString(KEY_THEME, theme).apply()
    }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_ROLE = "role"
    }
}
