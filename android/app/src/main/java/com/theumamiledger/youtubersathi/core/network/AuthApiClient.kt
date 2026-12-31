package com.theumamiledger.youtubersathi.core.network

import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class AuthResolveResult {
    data class Authorized(val member: TeamMember) : AuthResolveResult()
    data class Denied(val message: String) : AuthResolveResult()
    data class Unreachable(val message: String) : AuthResolveResult()
}

object AuthApiClient {
    suspend fun resolveMe(idToken: String): AuthResolveResult = withContext(Dispatchers.IO) {
        if (!AppConfig.isBackendConfigured) {
            return@withContext AuthResolveResult.Unreachable("Backend URL not configured")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = "${AppConfig.apiBaseUrl.trimEnd('/')}/api/v1/auth/me"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()

            if (code in 200..299 && json != null) {
                val m = json.optJSONObject("member")
                    ?: return@withContext AuthResolveResult.Denied("Invalid server response.")
                val role = UserRole.fromKey(m.optString("role"))
                    ?: return@withContext AuthResolveResult.Denied("Unsupported member role.")
                val active = m.optBoolean("active", false)
                if (!active) {
                    return@withContext AuthResolveResult.Denied("Your team access has been deactivated by the Owner.")
                }
                val member = TeamMember(
                    uid = m.optString("uid"),
                    email = m.optString("email"),
                    displayName = m.optString("displayName").ifBlank { "Member" },
                    photoUrl = m.optString("photoUrl"),
                    role = role,
                    active = true
                )
                return@withContext AuthResolveResult.Authorized(member)
            }

            val errMsg = json?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json?.optString("error")?.takeIf { it.isNotBlank() }
                ?: "Access denied (HTTP $code)."
            return@withContext AuthResolveResult.Denied(errMsg)
        } catch (e: Exception) {
            return@withContext AuthResolveResult.Unreachable(
                e.message ?: "Could not reach auth backend."
            )
        } finally {
            conn?.disconnect()
        }
    }
}
