package com.dokanerhisab.app.data.api

import com.dokanerhisab.app.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.util.concurrent.TimeUnit

/** Error thrown for any non-2xx API response. Mirrors { error: { code, message, details } }. */
class ApiException(
    val status: Int,
    val code: String,
    message: String,
    val details: String? = null
) : Exception(message)

/**
 * Adds the persisted session/csrf cookies + CSRF header to every request and captures
 * rotated cookies from every response. The Dokaner Hisab API is fully cookie-based
 * (dh_session httpOnly + dh_csrf), so we echo the two cookies manually instead of a
 * general cookie jar — the app talks to exactly one server.
 */
class AuthInterceptor(private val prefs: Prefs) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val builder = req.newBuilder()
        val method = req.method.uppercase()

        val cookieParts = ArrayList<String>(2)
        prefs.sessionNow()?.let { cookieParts.add("dh_session=$it") }
        prefs.csrfNow()?.let { cookieParts.add("dh_csrf=$it") }
        if (cookieParts.isNotEmpty()) builder.header("Cookie", cookieParts.joinToString("; "))

        if (method != "GET" && method != "HEAD") {
            builder.header("Content-Type", "application/json")
            prefs.csrfNow()?.let { builder.header("x-csrf-token", it) }
        }

        val response = chain.proceed(builder.build())

        for (line in response.headers.values("Set-Cookie")) {
            val name = line.substringBefore('=', "").trim()
            val value = line.substringAfter('=', "").substringBefore(';').trim()
            val cleared = value.isEmpty() || line.contains("Max-Age=0", ignoreCase = true)
            when (name) {
                "dh_session" -> prefs.setSession(if (cleared) null else value)
                "dh_csrf" -> prefs.setCsrf(if (cleared) null else value)
            }
        }
        return response
    }
}

class ApiClient(private val prefs: Prefs) {

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        encodeDefaults = true
        coerceInputValues = true
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(prefs))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /** Bare client (no cookie capture) used to probe a candidate server URL before saving it. */
    private val bareClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Returns true when baseUrl + /api/health/check responds 2xx. */
    suspend fun ping(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = baseUrl.trim().trimEnd('/') + "/api/health/check"
            bareClient.newCall(Request.Builder().url(url).get().build()).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    /** Set when the server returns 401 so the UI can force a re-login. */
    @Volatile
    var onUnauthorized: (() -> Unit)? = null

    private fun baseUrl(): String {
        val b = prefs.baseUrlNow()?.trim()?.trimEnd('/')
            ?: throw ApiException(0, "NO_SERVER", "সার্ভার ঠিকানা সেট করা নেই")
        return b
    }

    private fun urlFor(path: String, query: Map<String, String?>): String {
        val sb = StringBuilder(baseUrl()).append("/api").append(path)
        val qs = query.filterValues { it != null && it.isNotEmpty() }
        if (qs.isNotEmpty()) {
            sb.append('?')
            sb.append(qs.entries.joinToString("&") { (k, v) ->
                "${java.net.URLEncoder.encode(k, "UTF-8")}=${java.net.URLEncoder.encode(v!!, "UTF-8")}"
            })
        }
        return sb.toString()
    }

    /** Performs a request and returns the parsed JSON body. Throws ApiException on non-2xx. */
    suspend fun request(
        method: String,
        path: String,
        body: String? = null,
        query: Map<String, String?> = emptyMap()
    ): kotlinx.serialization.json.JsonElement = withContext(Dispatchers.IO) {
        val m = method.uppercase()
        val bodySpec: okhttp3.RequestBody? = when {
            m == "GET" || m == "HEAD" || m == "DELETE" -> null
            body != null -> body.toRequestBody("application/json".toMediaType())
            else -> "{}".toRequestBody("application/json".toMediaType())
        }
        val builder = Request.Builder().url(urlFor(path, query)).method(m, bodySpec)
        val response: Response = client.newCall(builder.build()).execute()
        response.use { res ->
            val text = res.body?.string() ?: ""
            if (res.code == 401) onUnauthorized?.invoke()
            if (!res.isSuccessful) {
                val err = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
                val e = err?.get("error") as? JsonObject
                throw ApiException(
                    status = res.code,
                    code = e?.get("code")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content } ?: "ERROR",
                    message = e?.get("message")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                        ?: (text.take(200).ifEmpty { "অনুরোধ ব্যর্থ হয়েছে" }),
                    details = e?.get("details")?.toString()
                )
            }
            if (text.isEmpty()) return@withContext JsonNull
            runCatching { json.parseToJsonElement(text) }.getOrDefault(JsonNull)
        }
    }

    suspend fun get(path: String, query: Map<String, String?> = emptyMap()) = request("GET", path, null, query)

    suspend fun post(path: String, body: String, query: Map<String, String?> = emptyMap()) =
        request("POST", path, body, query)

    suspend fun put(path: String, body: String) = request("PUT", path, body, emptyMap())

    suspend fun del(path: String, query: Map<String, String?> = emptyMap()) = request("DELETE", path, null, query)

    /** POST + read raw bytes + filename (used for backup download). */
    suspend fun download(path: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(urlFor(path, emptyMap()))
            .method("POST", "{}".toRequestBody("application/json".toMediaType()))
        val response = client.newCall(builder.build()).execute()
        response.use { res ->
            if (res.code == 401) onUnauthorized?.invoke()
            if (!res.isSuccessful) {
                val text = res.body?.string() ?: ""
                throw ApiException(res.code, "ERROR", text.take(200).ifEmpty { "ডাউনলোড ব্যর্থ" })
            }
            val disposition = res.header("Content-Disposition") ?: ""
            val match = Regex("filename=\"?([^\";]+)\"?").find(disposition)
            val filename = match?.groupValues?.get(1) ?: "dokaner-hisab-backup.json"
            val bytes = res.body?.bytes() ?: ByteArray(0)
            bytes to filename
        }
    }
}