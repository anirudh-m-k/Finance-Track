package com.financetrack

import com.financetrack.data.ApiException
import com.financetrack.data.AuthResult
import com.financetrack.data.Envelope
import com.financetrack.data.Expense
import com.financetrack.data.User
import com.financetrack.data.decodeData
import com.financetrack.data.decodeNullableData
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Contract tests built from real server payloads (captured 2026-11-26).
 * They lock in the two things that are easiest to get wrong: the envelope shape
 * and the UUID typing.
 */
class ApiContractTest {

    @Test
    fun `base url comes from BuildConfig and is https`() {
        // Regression: reading the field by reflection passed debug but crashed
        // in the minified release build (NoSuchFieldException: API_BASE_URL).
        val base = com.financetrack.data.BuildConfigHolder.baseUrl
        assertTrue(base.startsWith("https://"))
        assertTrue(base.endsWith("/"))
    }

    @Test
    fun `login response decodes token and string user id`() {
        val json = """
        {"success":true,"data":{"token":"a.b.c","user":{
          "id":"8525e4ea-3165-4134-8b8f-094a2032868c","name":"Android",
          "email":"user@example.com","username":null,"role":"user",
          "is_verified":true,"is_active":true,"avatar_url":null,
          "last_login":"2026-11-26T09:14:22.113000",
          "created_at":"2026-07-13T12:41:00"}},"message":"Login successful"}
        """.trimIndent()

        val result: AuthResult = decodeData(json)
        assertEquals("a.b.c", result.token)
        assertEquals("8525e4ea-3165-4134-8b8f-094a2032868c", result.user.id)
        assertEquals("user", result.user.role)
    }

    @Test
    fun `expense row keeps uuid user id and float amount`() {
        val json = """
        {"success":true,"data":[{
          "id":349,"user_id":"8525e4ea-3165-4134-8b8f-094a2032868c","amount":200.0,
          "category_id":1,"category_name":"Food & Dining","subcategory_id":null,
          "date":"2026-11-26","time":null,"payment_method":"upi",
          "account_id":1,"account_name":"HDFC","merchant":"Hotel","notes":null,
          "is_recurring_generated":false,"recurring_id":null,
          "created_at":"2026-11-26T10:00:00","updated_at":"2026-11-26T10:00:00"}],
          "pagination":{"page":1,"per_page":5,"total":2,"pages":1}}
        """.trimIndent()

        val rows: List<Expense> = decodeNullableData(json)!!
        assertEquals(1, rows.size)
        assertEquals("8525e4ea-3165-4134-8b8f-094a2032868c", rows[0].user_id)
        assertEquals(0, BigDecimal(rows[0].amount.toString()).compareTo(BigDecimal("200.00")))
    }

    @Test
    fun `bare array responses decode without pagination`() {
        val json = """{"success":true,"data":[{"id":1,"user_id":"u","name":"HDFC","type":"bank","balance":108700.0,"currency":"INR","is_active":true,"is_hidden":false}]}"""
        val rows: List<com.financetrack.data.Account> = decodeNullableData(json)!!
        assertEquals(1, rows.size)
        assertEquals(108700.0, rows[0].balance, 0.001)
    }

    @Test
    fun `null data is tolerated`() {
        val json = """{"success":true,"data":null}"""
        val rows: List<Expense>? = decodeNullableData(json)
        assertNull(rows)
    }

    @Test
    fun `error envelope surfaces the server code`() {
        val json = """{"success":false,"error":{"code":"TOKEN_EXPIRED","message":"Token has expired"}}"""
        val failure = runCatching { decodeData<AuthResult>(json) }.exceptionOrNull()
        assertTrue(failure is ApiException)
        assertEquals("TOKEN_EXPIRED", (failure as ApiException).code)
        assertTrue(failure.isAuthError)
    }

    @Test
    fun `auth errors are classified, validation errors are not`() {
        assertTrue(ApiException(401, "UNAUTHORIZED", "").isAuthError)
        assertTrue(ApiException(0, "TOKEN_REVOKED", "").isAuthError)
        assertFalse(ApiException(429, "RATE_LIMIT_EXCEEDED", "").isAuthError)
        assertFalse(ApiException(400, "VALIDATION_ERROR", "").isAuthError)
    }

    @Test
    fun `unknown keys are ignored so new server fields never crash a release`() {
        val json = """{"success":true,"data":{"token":"t","user":{"id":"u","name":"n","email":"e","role":"user","brand_new_field":123}},"extra_top_level":true}"""
        val result: AuthResult = decodeData(json)
        assertEquals("u", result.user.id)
    }
}
