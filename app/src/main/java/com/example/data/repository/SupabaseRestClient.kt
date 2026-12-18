package com.example.data.repository

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseRestClient {
    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    suspend fun fetchTable(table: String, orderBy: String? = null): List<Map<String, Any?>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext emptyList()
            val base = BuildConfig.SUPABASE_URL.trimEnd('/')
            val orderQuery = if (orderBy != null) "&order=$orderBy.asc" else ""
            val url = URL("$base/rest/v1/$table?select=*$orderQuery")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Authorization", "Bearer ${BuildConfig.SUPABASE_ANON_KEY}")
                setRequestProperty("Accept", "application/json")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        add(jsonObjectToMap(arr.getJSONObject(i)))
                    }
                }
            } finally {
                conn.disconnect()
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
                is JSONArray -> List(v.length()) { idx -> v.opt(idx) }
                else -> v
            }
        }
        return map
    }
}
