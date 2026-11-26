package com.financetrack.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** One shared JSON config for every server payload. */
object ApiJson {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }
}

/** Transport + protocol failure, already mapped to something the UI can show. */
class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
) : Exception(message) {

    /** True when the token is gone: the app must return to the login screen. */
    val isAuthError: Boolean
        get() = status == 401 || code == "TOKEN_EXPIRED" || code == "TOKEN_REVOKED" || code == "UNAUTHORIZED"
}

@Serializable
data class ApiErrorBody(
    val code: String = "",
    val message: String = "",
)

@Serializable
data class Pagination(
    val page: Int = 1,
    @SerialName("per_page") val perPage: Int = 20,
    val total: Int = 0,
    val pages: Int = 1,
)

/** Every JSON endpoint on the server uses this envelope. */
@Serializable
data class Envelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val message: String? = null,
    val error: ApiErrorBody? = null,
    val pagination: Pagination? = null,
)

/**
 * Thin HTTPS client for `https://fintrack.dpdns.org/api/v1`.
 *
 * Deliberately not Retrofit: the envelope carries `pagination` as a *sibling* of
 * `data`, and half the responses are bare arrays — decoding by hand keeps the
 * shape explicit and costs no extra dependency.
 */
class ServerApi(
    private val baseUrl: String = BuildConfigHolder.baseUrl,
    private val tokenProvider: () -> String?,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun url(path: String, params: Map<String, String?>): String {
        val full = baseUrl.trimEnd('/') + "/api/v1/" + path.trimStart('/')
        val parsed = full.toHttpUrlOrNull() ?: return full
        val builder = parsed.newBuilder()
        params.forEach { (k, v) -> if (!v.isNullOrEmpty()) builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    suspend fun raw(
        method: String,
        path: String,
        params: Map<String, String?> = emptyMap(),
        body: String? = null,
    ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path, params))
            .header("Accept", "application/json")

        tokenProvider()?.let { builder.header("Authorization", "Bearer $it") }

        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            else -> builder.method(method, (body ?: "{}").toRequestBody(jsonMedia))
        }

        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw ApiException(0, "NETWORK", "Can't reach the server. Check your connection.")
        }

        response.use { res ->
            val text = res.body?.string().orEmpty()
            if (res.isSuccessful) return@withContext text

            var code = "HTTP_${res.code}"
            var message = when (res.code) {
                401 -> "Your session has expired. Please sign in again."
                403 -> "You don't have permission to do that."
                404 -> "That item no longer exists."
                429 -> "Too many requests. Please wait a moment."
                in 500..599 -> "The server had a problem. Try again shortly."
                else -> "Request failed (${res.code})."
            }
            runCatching {
                val env = ApiJson.json.decodeFromString(ErrorOnly.serializer(), text)
                env.error?.let {
                    if (it.code.isNotBlank()) code = it.code
                    if (it.message.isNotBlank()) message = it.message
                }
            }
            throw ApiException(res.code, code, message)
        }
    }

    suspend fun get(path: String, params: Map<String, String?> = emptyMap()): String =
        raw("GET", path, params)

    /** Binary endpoints (report exports, bills) — returns raw bytes. */
    suspend fun download(path: String, params: Map<String, String?> = emptyMap()): ByteArray =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val builder = Request.Builder().url(url(path, params)).get()
            tokenProvider()?.let { builder.header("Authorization", "Bearer $it") }
            val response = try {
                client.newCall(builder.build()).execute()
            } catch (e: IOException) {
                throw ApiException(0, "NETWORK", "Can't reach the server. Check your connection.")
            }
            response.use { res ->
                if (!res.isSuccessful) {
                    throw ApiException(
                        res.code,
                        when (res.code) {
                            401 -> "UNAUTHORIZED"
                            429 -> "RATE_LIMIT_EXCEEDED"
                            else -> "HTTP_${res.code}"
                        },
                        when (res.code) {
                            401 -> "Your session has expired. Please sign in again."
                            429 -> "Too many requests. Please wait a moment."
                            else -> "Download failed (${res.code})."
                        },
                    )
                }
                res.body?.bytes() ?: throw ApiException(0, "EMPTY", "The server returned no file.")
            }
        }

    suspend fun post(path: String, body: String = "{}"): String = raw("POST", path, body = body)
    suspend fun put(path: String, body: String = "{}"): String = raw("PUT", path, body = body)
    suspend fun delete(path: String, params: Map<String, String?> = emptyMap()): String =
        raw("DELETE", path, params)

    @Serializable
    private data class ErrorOnly(val error: ApiErrorBody? = null)
}

/** Resolves the base URL from BuildConfig without leaking Android imports into tests. */
object BuildConfigHolder {
    /**
     * Single source: the Gradle `buildConfigField`. Read directly so R8 inlines
     * it — reflection on the field name breaks in minified release builds.
     */
    val baseUrl: String = com.financetrack.BuildConfig.API_BASE_URL
}

/** Decodes the envelope and returns `data`, or throws the server's error code. */
inline fun <reified T> decodeData(text: String): T {
    val env = ApiJson.json.decodeFromString(Envelope.serializer(serializer<T>()), text)
    if (!env.success) {
        throw ApiException(0, env.error?.code ?: "ERROR", env.error?.message ?: "Request failed")
    }
    return env.data ?: throw ApiException(0, "EMPTY", "The server returned no data.")
}

inline fun <reified T> decodeNullableData(text: String): T? {
    val env = ApiJson.json.decodeFromString(Envelope.serializer(serializer<T>()), text)
    if (!env.success) {
        throw ApiException(0, env.error?.code ?: "ERROR", env.error?.message ?: "Request failed")
    }
    return env.data
}

/** Paginated endpoints: returns rows plus the sibling `pagination` block. */
inline fun <reified T> decodePage(text: String): Pair<List<T>, Pagination?> {
    val env = ApiJson.json.decodeFromString(
        Envelope.serializer(kotlinx.serialization.builtins.ListSerializer(serializer<T>())),
        text,
    )
    if (!env.success) {
        throw ApiException(0, env.error?.code ?: "ERROR", env.error?.message ?: "Request failed")
    }
    return (env.data ?: emptyList()) to env.pagination
}

/** Non-generic variant used by the auth endpoints. */
inline fun <reified T> decodeAny(text: String): T =
    ApiJson.json.decodeFromString(Envelope.serializer(serializer<T>()), text).data
        ?: throw ApiException(0, "EMPTY", "The server returned no data.")

@Suppress("unused")
private fun keepSerializerImport(s: KSerializer<*>) = s
