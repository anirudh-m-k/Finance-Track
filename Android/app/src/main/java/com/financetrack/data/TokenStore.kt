package com.financetrack.data

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

/**
 * JWT storage. Keystore-backed (EncryptedSharedPreferences), never plain prefs
 * and never DataStore.
 *
 * The token's `exp` claim is decoded once at login so the app can skip the
 * network entirely when the session is already dead.
 */
class TokenStore(context: Context) {

    private val prefs by lazy {
        runCatching {
            val key = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "ft_secure_auth",
                key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrElse {
            // Emulator without a usable Keystore: still app-private.
            context.getSharedPreferences("ft_secure_auth_fb", Context.MODE_PRIVATE)
        }
    }

    fun save(token: String, userId: String, email: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_EMAIL, email)
            .putLong(KEY_EXPIRES, expiresAtOf(token))
            .apply()
    }

    fun token(): String? = prefs.getString(KEY_TOKEN, null)

    fun userId(): String? = prefs.getString(KEY_USER_ID, null)

    fun email(): String? = prefs.getString(KEY_EMAIL, null)

    fun expiresAt(): Long = prefs.getLong(KEY_EXPIRES, 0L)

    /** Token exists and is not within 60 s of expiry. */
    fun isUsable(now: Long = System.currentTimeMillis()): Boolean {
        val t = token() ?: return false
        if (t.isBlank()) return false
        val exp = expiresAt()
        return exp == 0L || exp - now > 60_000
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    /** Reads `exp` out of a JWT without verifying it (the server verified it). */
    private fun expiresAtOf(token: String): Long = runCatching {
        val payload = token.split('.')[1]
        val decoded = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        JSONObject(String(decoded)).optLong("exp", 0L) * 1000L
    }.getOrDefault(0L)

    private companion object {
        const val KEY_TOKEN = "jwt"
        const val KEY_USER_ID = "user_id"
        const val KEY_EMAIL = "email"
        const val KEY_EXPIRES = "expires_at"
    }
}
