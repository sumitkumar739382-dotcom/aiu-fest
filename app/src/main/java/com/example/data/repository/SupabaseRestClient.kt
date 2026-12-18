package com.example.data.repository

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SupabaseSession(
    val uid: String,
    val accessToken: String,
    val refreshToken: String,
    val email: String
)

class SupabaseHttpException(
    val statusCode: Int,
    val errorCode: String,
    override val message: String
) : Exception(message)

object SupabaseRestClient {
    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim()
            .replace(Regex("/+rest/v1.*$"), "")
            .trimEnd('/')

    private val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    private val refreshMutex = Mutex()

    private val _sessionFlow = MutableStateFlow<SupabaseSession?>(null)
    val sessionFlow: StateFlow<SupabaseSession?> = _sessionFlow.asStateFlow()

    val currentSession: SupabaseSession?
        get() = _sessionFlow.value

    val currentUserId: String?
        get() = _sessionFlow.value?.uid

    private val _syncPulse = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val syncPulse = _syncPulse.asSharedFlow()

    fun notifyDataChanged() {
        _syncPulse.tryEmit(Unit)
    }

    fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    suspend fun signInWithPassword(email: String, password: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Supabase is not configured in this build.")
                )
            }
            val payload = JSONObject().apply {
                put("email", email.trim().lowercase())
                put("password", password)
            }
            try {
                val (code, body) = executeRaw(
                    method = "POST",
                    fullUrl = "$baseUrl/auth/v1/token?grant_type=password",
                    bearerToken = anonKey,
                    jsonBody = payload.toString()
                )
                if (code !in 200..299) {
                    return@withContext Result.failure(parseHttpError(code, body))
                }
                val json = JSONObject(body)
                val accessToken = json.optString("access_token", "")
                val refreshToken = json.optString("refresh_token", "")
                val userObj = json.optJSONObject("user")
                val uid = userObj?.optString("id", "").orEmpty()
                val resolvedEmail = userObj?.optString("email", email).orEmpty()
                if (accessToken.isBlank() || uid.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Authentication succeeded without a user session.")
                    )
                }
                _sessionFlow.value = SupabaseSession(
                    uid = uid,
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    email = resolvedEmail
                )
                Result.success(uid)
            } catch (e: IOException) {
                Result.failure(
                    IllegalStateException("No network connection. Connect to the internet and try again.", e)
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun refreshSession(): Result<Unit> = withContext(Dispatchers.IO) {
        val session = _sessionFlow.value ?: return@withContext Result.success(Unit)
        if (!isConfigured || session.refreshToken.isBlank()) {
            return@withContext Result.success(Unit)
        }
        refreshMutex.withLock {
            val latest = _sessionFlow.value ?: return@withContext Result.success(Unit)
            val payload = JSONObject().apply {
                put("refresh_token", latest.refreshToken)
            }
            try {
                val (code, body) = executeRaw(
                    method = "POST",
                    fullUrl = "$baseUrl/auth/v1/token?grant_type=refresh_token",
                    bearerToken = anonKey,
                    jsonBody = payload.toString()
                )
                if (code !in 200..299) {
                    val err = parseHttpError(code, body)
                    return@withContext Result.failure(err)
                }
                val json = JSONObject(body)
                val accessToken = json.optString("access_token", "")
                val refreshToken = json.optString("refresh_token", latest.refreshToken)
                val userObj = json.optJSONObject("user")
                val uid = userObj?.optString("id", latest.uid).orEmpty().ifBlank { latest.uid }
                val email = userObj?.optString("email", latest.email).orEmpty().ifBlank { latest.email }
                if (accessToken.isNotBlank()) {
                    _sessionFlow.value = SupabaseSession(
                        uid = uid,
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        email = email
                    )
                }
                Result.success(Unit)
            } catch (e: IOException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val session = _sessionFlow.value
            ?: return@withContext Result.failure(IllegalStateException("No active staff session. Please sign in again."))
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }
        val payload = JSONObject().apply {
            put("password", newPassword)
        }.toString()
        try {
            val (code, body) = executeWithAuthRetry(
                method = "PUT",
                fullUrl = "$baseUrl/auth/v1/user",
                jsonBody = payload,
                useSessionToken = true
            )
            if (code !in 200..299) {
                return@withContext Result.failure(parseHttpError(code, body))
            }
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(IllegalStateException("No network connection while updating password.", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        _sessionFlow.value = null
    }

    suspend fun fetchTable(table: String, orderBy: String? = null): List<Map<String, Any?>> =
        runCatching {
            fetchTableOrThrow(table = table, orderBy = orderBy)
        }.getOrDefault(emptyList())

    suspend fun fetchTableOrThrow(
        table: String,
        orderBy: String? = null,
        ascending: Boolean = true,
        filterQuery: String? = null,
        useAnonOnly: Boolean = false
    ): List<Map<String, Any?>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            throw IllegalStateException("Supabase is not configured.")
        }
        val params = buildList {
            add("select=*")
            if (!filterQuery.isNullOrBlank()) add(filterQuery)
            if (!orderBy.isNullOrBlank()) {
                val dir = if (ascending) "asc" else "desc"
                add("order=$orderBy.$dir")
            }
        }.joinToString("&")
        val fullUrl = "$baseUrl/rest/v1/$table?$params"
        val (code, body) = executeWithAuthRetry(
            method = "GET",
            fullUrl = fullUrl,
            jsonBody = null,
            useSessionToken = !useAnonOnly
        )
        if (code !in 200..299) {
            throw parseHttpError(code, body)
        }
        parseJsonArrayToMaps(body)
    }

    suspend fun fetchSingleOrThrow(
        table: String,
        filterColumn: String,
        filterValue: String,
        useAnonOnly: Boolean = false
    ): Map<String, Any?>? {
        val rows = fetchTableOrThrow(
            table = table,
            filterQuery = "$filterColumn=eq.${urlEncode(filterValue)}&limit=1",
            useAnonOnly = useAnonOnly
        )
        return rows.firstOrNull()
    }

    suspend fun upsertRow(
        table: String,
        body: JSONObject,
        onConflict: String? = null
    ): Map<String, Any?>? = withContext(Dispatchers.IO) {
        if (!isConfigured) throw IllegalStateException("Supabase is not configured.")
        val query = if (!onConflict.isNullOrBlank()) "?on_conflict=${urlEncode(onConflict)}" else ""
        val (code, respBody) = executeWithAuthRetry(
            method = "POST",
            fullUrl = "$baseUrl/rest/v1/$table$query",
            jsonBody = body.toString(),
            extraHeaders = mapOf("Prefer" to "return=representation,resolution=merge-duplicates"),
            useSessionToken = true
        )
        if (code !in 200..299) {
            throw parseHttpError(code, respBody)
        }
        notifyDataChanged()
        parseJsonArrayToMaps(respBody).firstOrNull()
    }

    suspend fun insertRow(
        table: String,
        body: JSONObject
    ): Map<String, Any?>? = withContext(Dispatchers.IO) {
        if (!isConfigured) throw IllegalStateException("Supabase is not configured.")
        val (code, respBody) = executeWithAuthRetry(
            method = "POST",
            fullUrl = "$baseUrl/rest/v1/$table",
            jsonBody = body.toString(),
            extraHeaders = mapOf("Prefer" to "return=representation"),
            useSessionToken = true
        )
        if (code !in 200..299) {
            throw parseHttpError(code, respBody)
        }
        notifyDataChanged()
        parseJsonArrayToMaps(respBody).firstOrNull()
    }

    suspend fun updateRows(
        table: String,
        filterColumn: String,
        filterValue: String,
        body: JSONObject
    ): List<Map<String, Any?>> = withContext(Dispatchers.IO) {
        if (!isConfigured) throw IllegalStateException("Supabase is not configured.")
        val (code, respBody) = executeWithAuthRetry(
            method = "PATCH",
            fullUrl = "$baseUrl/rest/v1/$table?$filterColumn=eq.${urlEncode(filterValue)}",
            jsonBody = body.toString(),
            extraHeaders = mapOf("Prefer" to "return=representation"),
            useSessionToken = true
        )
        if (code !in 200..299) {
            throw parseHttpError(code, respBody)
        }
        notifyDataChanged()
        parseJsonArrayToMaps(respBody)
    }

    suspend fun deleteRows(
        table: String,
        filterColumn: String,
        filterValue: String
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured) throw IllegalStateException("Supabase is not configured.")
        val (code, respBody) = executeWithAuthRetry(
            method = "DELETE",
            fullUrl = "$baseUrl/rest/v1/$table?$filterColumn=eq.${urlEncode(filterValue)}",
            jsonBody = null,
            useSessionToken = true
        )
        if (code !in 200..299) {
            throw parseHttpError(code, respBody)
        }
        notifyDataChanged()
    }

    suspend fun callRpc(fnName: String, body: JSONObject): String = withContext(Dispatchers.IO) {
        if (!isConfigured) throw IllegalStateException("Supabase is not configured.")
        val (code, respBody) = executeWithAuthRetry(
            method = "POST",
            fullUrl = "$baseUrl/rest/v1/rpc/$fnName",
            jsonBody = body.toString(),
            useSessionToken = true
        )
        if (code !in 200..299) {
            throw parseHttpError(code, respBody)
        }
        notifyDataChanged()
        respBody
    }

    private suspend fun executeWithAuthRetry(
        method: String,
        fullUrl: String,
        jsonBody: String?,
        extraHeaders: Map<String, String> = emptyMap(),
        useSessionToken: Boolean
    ): Pair<Int, String> {
        val token = if (useSessionToken) {
            _sessionFlow.value?.accessToken?.takeIf { it.isNotBlank() } ?: anonKey
        } else {
            anonKey
        }
        val first = executeRaw(method, fullUrl, token, jsonBody, extraHeaders)
        if (first.first == 401 && useSessionToken && _sessionFlow.value != null) {
            val refreshed = refreshSession()
            if (refreshed.isSuccess) {
                val updatedToken = _sessionFlow.value?.accessToken?.takeIf { it.isNotBlank() } ?: anonKey
                return executeRaw(method, fullUrl, updatedToken, jsonBody, extraHeaders)
            }
        }
        return first
    }

    private fun executeRaw(
        method: String,
        fullUrl: String,
        bearerToken: String,
        jsonBody: String?,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val url = URL(fullUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Accept", "application/json")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            connectTimeout = 12_000
            readTimeout = 15_000
            if (jsonBody != null) {
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                doOutput = true
            }
        }
        return try {
            if (jsonBody != null) {
                conn.outputStream.use { os ->
                    os.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            code to body
        } finally {
            conn.disconnect()
        }
    }

    private fun parseHttpError(statusCode: Int, rawBody: String): SupabaseHttpException {
        val json = runCatching { JSONObject(rawBody) }.getOrNull()
        val errorCode = json?.optString("error_code")
            ?.ifBlank { json.optString("code") }
            ?.ifBlank { json.optString("error") }
            .orEmpty()
        val message = listOfNotNull(
            json?.optString("msg")?.takeIf { it.isNotBlank() },
            json?.optString("error_description")?.takeIf { it.isNotBlank() },
            json?.optString("message")?.takeIf { it.isNotBlank() },
            json?.optString("hint")?.takeIf { it.isNotBlank() },
            rawBody.takeIf { it.isNotBlank() && it.length < 300 }
        ).firstOrNull() ?: "HTTP $statusCode"
        return SupabaseHttpException(statusCode = statusCode, errorCode = errorCode, message = message)
    }

    private fun parseJsonArrayToMaps(rawBody: String): List<Map<String, Any?>> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        return if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(jsonObjectToMap(it)) }
                }
            }
        } else if (trimmed.startsWith("{")) {
            listOf(jsonObjectToMap(JSONObject(trimmed)))
        } else {
            emptyList()
        }
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            map[k] = when (v) {
                JSONObject.NULL -> null
                is JSONArray -> jsonArrayToList(v)
                is JSONObject -> jsonObjectToMap(v)
                else -> v
            }
        }
        return map
    }

    private fun jsonArrayToList(arr: JSONArray): List<Any?> {
        return List(arr.length()) { idx ->
            when (val v = arr.opt(idx)) {
                JSONObject.NULL -> null
                is JSONObject -> jsonObjectToMap(v)
                is JSONArray -> jsonArrayToList(v)
                else -> v
            }
        }
    }
}
