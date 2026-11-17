package com.example.auth

import android.util.Log
import com.example.data.model.UserIdMapper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

object StaffAuthHelper {
    private const val TAG = "StaffAuth"
    const val MIN_PASSWORD_LENGTH = 8

    suspend fun signInWithUserId(
        rawUserId: String,
        password: String
    ): Result<String> {
        val email = try {
            UserIdMapper.toAuthEmail(rawUserId)
        } catch (e: IllegalArgumentException) {
            return Result.failure(e)
        }

        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        return try {
            val result = Firebase.auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid
                ?: return Result.failure(IllegalStateException("Authentication succeeded without a user session."))
            Result.success(uid)
        } catch (e: FirebaseAuthInvalidUserException) {
            val msg = if (e.errorCode == "ERROR_USER_DISABLED") {
                "Your staff account is disabled. Contact the development team."
            } else {
                "No staff account found for that User ID. Check your spelling or contact the dev team."
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(IllegalStateException("Incorrect User ID or password.", e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(IllegalStateException("No network connection. Connect to the internet and try again.", e))
        } catch (e: FirebaseAuthException) {
            val msg = when (e.errorCode) {
                "ERROR_USER_DISABLED" -> "Your staff account is disabled. Contact the development team."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many login attempts. Please wait a few minutes and try again."
                "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD" -> "Incorrect User ID or password."
                else -> "Sign in failed. Please verify your User ID and password."
            }
            Log.w(TAG, "Auth failure code=${e.errorCode}")
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            Log.w(TAG, "Sign in error: ${e.javaClass.simpleName}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign in failed. Please try again.", e))
        }
    }

    suspend fun updateCurrentUserPassword(newPassword: String): Result<Unit> {
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return Result.failure(
                IllegalArgumentException("New password must be at least $MIN_PASSWORD_LENGTH characters.")
            )
        }
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.failure(IllegalStateException("No active staff session. Please sign in again."))
        return try {
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: FirebaseNetworkException) {
            Result.failure(IllegalStateException("No network connection while updating password.", e))
        } catch (e: Exception) {
            Log.w(TAG, "Password update failed: ${e.javaClass.simpleName}")
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Could not update password. Sign out, sign back in, and try again.",
                    e
                )
            )
        }
    }

    suspend fun forceRefreshCurrentUserToken(): Result<Unit> {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.success(Unit)
        return runCatching {
            user.getIdToken(true).await()
            Unit
        }.onFailure { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
        }
    }

    fun isTokenInvalidationError(error: Throwable): Boolean {
        val authEx = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseAuthException>()
            .firstOrNull()
        val code = authEx?.errorCode.orEmpty().uppercase()
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return code in setOf(
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_USER_TOKEN_EXPIRED",
            "ERROR_INVALID_USER_TOKEN",
            "ERROR_USER_DISABLED"
        ) ||
            msg.contains("invalid-credential") ||
            msg.contains("user-token-expired") ||
            msg.contains("user-disabled") ||
            msg.contains("token_expired") ||
            msg.contains("invalid_refresh_token")
    }

    fun signOut() {
        runCatching { Firebase.auth.signOut() }
    }
}
