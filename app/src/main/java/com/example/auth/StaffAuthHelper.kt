package com.example.auth

import android.util.Log
import com.example.data.model.UserIdMapper
import com.example.data.repository.SupabaseHttpException
import com.example.data.repository.SupabaseRestClient
import kotlinx.coroutines.CancellationException

object StaffAuthHelper {
    private const val TAG = "StaffAuth"
    const val MIN_PASSWORD_LENGTH = 8

    suspend fun signInWithUserId(
        rawUserId: String,
        password: String
    ): Result<String> {
        val email = try {
            UserIdMapper.toAuthEmail(rawUserId).lowercase()
        } catch (e: IllegalArgumentException) {
            return Result.failure(e)
        }

        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        val result = SupabaseRestClient.signInWithPassword(email, password)
        if (result.isSuccess) return result

        val err = result.exceptionOrNull()
        if (err is CancellationException) throw err

        val httpErr = err as? SupabaseHttpException
        val code = httpErr?.errorCode.orEmpty().lowercase()
        val msgLower = err?.message.orEmpty().lowercase()

        val friendly = when {
            code == "user_banned" || msgLower.contains("banned") || msgLower.contains("disabled") ->
                "Your staff account is disabled. Contact the development team."
            httpErr?.statusCode == 429 || code == "over_request_rate_limit" ->
                "Too many login attempts. Please wait a few minutes and try again."
            code == "invalid_credentials" || msgLower.contains("invalid login credentials") ->
                "Incorrect User ID or password."
            httpErr != null && httpErr.statusCode in 400..401 ->
                "Incorrect User ID or password."
            else ->
                err?.localizedMessage ?: "Sign in failed. Please try again."
        }
        Log.w(TAG, "Auth failure code=$code status=${httpErr?.statusCode}")
        return Result.failure(IllegalStateException(friendly, err))
    }

    suspend fun updateCurrentUserPassword(newPassword: String): Result<Unit> {
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return Result.failure(
                IllegalArgumentException("New password must be at least $MIN_PASSWORD_LENGTH characters.")
            )
        }
        if (SupabaseRestClient.currentSession == null) {
            return Result.failure(IllegalStateException("No active staff session. Please sign in again."))
        }
        val res = SupabaseRestClient.updatePassword(newPassword)
        if (res.isFailure) {
            val err = res.exceptionOrNull()
            if (err is CancellationException) throw err
            Log.w(TAG, "Password update failed: ${err?.javaClass?.simpleName}")
            return Result.failure(
                IllegalStateException(
                    err?.localizedMessage
                        ?: "Could not update password. Sign out, sign back in, and try again.",
                    err
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun forceRefreshCurrentUserToken(): Result<Unit> {
        if (SupabaseRestClient.currentSession == null) return Result.success(Unit)
        return SupabaseRestClient.refreshSession().onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    fun isTokenInvalidationError(error: Throwable): Boolean {
        val httpEx = generateSequence(error) { it.cause }
            .filterIsInstance<SupabaseHttpException>()
            .firstOrNull()
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return (httpEx != null && (httpEx.statusCode == 401 || httpEx.statusCode == 403)) ||
            msg.contains("invalid_grant") ||
            msg.contains("invalid_refresh_token") ||
            msg.contains("refresh_token_not_found") ||
            msg.contains("token_expired") ||
            msg.contains("jwt expired") ||
            msg.contains("user-disabled") ||
            msg.contains("user_banned") ||
            msg.contains("invalid-credential") ||
            msg.contains("user-token-expired")
    }

    fun signOut() {
        runCatching { SupabaseRestClient.signOut() }
    }
}
