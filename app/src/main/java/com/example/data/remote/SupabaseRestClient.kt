package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseConfig(
    val url: String = "",
    val anonKey: String = ""
) {
    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.length > 20
}

data class SupabaseAuthResponse(
    val accessToken: String?,
    val userId: String?,
    val email: String?,
    val errorMessage: String? = null
)

/**
 * Lightweight Supabase GoTrue + PostgREST client using OkHttp.
 * Never embeds or requests service_role keys; only uses public anon key + user JWT.
 */
class SupabaseRestClient(private var config: SupabaseConfig = SupabaseConfig()) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun updateConfig(newConfig: SupabaseConfig) {
        config = newConfig
    }

    fun isConfigured(): Boolean = config.isConfigured

    suspend fun signInWithPassword(email: String, password: String): SupabaseAuthResponse =
        withContext(Dispatchers.IO) {
            if (!config.isConfigured) {
                return@withContext SupabaseAuthResponse(null, null, null, "Supabase not configured")
            }
            val bodyJson = JSONObject().apply {
                put("email", email)
                put("password", password)
            }
            val req = Request.Builder()
                .url("${config.url.trimEnd('/')}/auth/v1/token?grant_type=password")
                .addHeader("apikey", config.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()
            try {
                http.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val json = if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
                    if (res.isSuccessful) {
                        val user = json.optJSONObject("user")
                        SupabaseAuthResponse(
                            accessToken = json.optString("access_token"),
                            userId = user?.optString("id"),
                            email = user?.optString("email")
                        )
                    } else {
                        SupabaseAuthResponse(
                            null, null, null,
                            json.optString("error_description").ifBlank { json.optString("msg", "Auth failed") }
                        )
                    }
                }
            } catch (e: Exception) {
                SupabaseAuthResponse(null, null, null, e.message ?: "Network error")
            }
        }

    suspend fun signUp(email: String, password: String, fullName: String, phone: String): SupabaseAuthResponse =
        withContext(Dispatchers.IO) {
            if (!config.isConfigured) {
                return@withContext SupabaseAuthResponse(null, null, null, "Supabase not configured")
            }
            val meta = JSONObject().apply {
                put("full_name", fullName)
                put("phone", phone)
            }
            val bodyJson = JSONObject().apply {
                put("email", email)
                put("password", password)
                put("data", meta)
            }
            val req = Request.Builder()
                .url("${config.url.trimEnd('/')}/auth/v1/signup")
                .addHeader("apikey", config.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()
            try {
                http.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val json = if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
                    if (res.isSuccessful) {
                        val user = json.optJSONObject("user")
                        SupabaseAuthResponse(
                            accessToken = json.optString("access_token").ifBlank { null },
                            userId = user?.optString("id"),
                            email = user?.optString("email")
                        )
                    } else {
                        SupabaseAuthResponse(
                            null, null, null,
                            json.optString("msg").ifBlank { "Sign up failed" }
                        )
                    }
                }
            } catch (e: Exception) {
                SupabaseAuthResponse(null, null, null, e.message ?: "Network error")
            }
        }

    suspend fun postRow(table: String, payload: JSONObject, userJwt: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (!config.isConfigured) return@withContext false
            val authToken = userJwt?.takeIf { it.isNotBlank() } ?: config.anonKey
            val req = Request.Builder()
                .url("${config.url.trimEnd('/')}/rest/v1/$table")
                .addHeader("apikey", config.anonKey)
                .addHeader("Authorization", "Bearer $authToken")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            try {
                http.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }
}
