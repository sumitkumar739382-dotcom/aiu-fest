package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.festDataStore: DataStore<Preferences> by preferencesDataStore(name = "aiu_youth_fest_prefs")

data class LocalUserPrefs(
    val savedEventIds: Set<String> = emptySet(),
    val readNoticeIds: Set<String> = emptySet(),
    val languageCode: String = "en",
    val themeMode: String = "system",
    val myContingentId: String? = null,
    val staffLastActiveMillis: Long = 0L,
    val failedLoginAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SAVED_EVENT_IDS = stringSetPreferencesKey("saved_event_ids")
        val READ_NOTICE_IDS = stringSetPreferencesKey("read_notice_ids")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MY_CONTINGENT_ID = stringPreferencesKey("my_contingent_id")
        val STAFF_LAST_ACTIVE = longPreferencesKey("staff_last_active_millis")
        val FAILED_LOGIN_ATTEMPTS = intPreferencesKey("failed_login_attempts")
        val LOCKOUT_UNTIL_MILLIS = longPreferencesKey("lockout_until_millis")
    }

    val preferences: Flow<LocalUserPrefs> = context.festDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            LocalUserPrefs(
                savedEventIds = prefs[Keys.SAVED_EVENT_IDS] ?: emptySet(),
                readNoticeIds = prefs[Keys.READ_NOTICE_IDS] ?: emptySet(),
                languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
                themeMode = prefs[Keys.THEME_MODE] ?: "system",
                myContingentId = prefs[Keys.MY_CONTINGENT_ID]?.takeIf { it.isNotBlank() },
                staffLastActiveMillis = prefs[Keys.STAFF_LAST_ACTIVE] ?: 0L,
                failedLoginAttempts = prefs[Keys.FAILED_LOGIN_ATTEMPTS] ?: 0,
                lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL_MILLIS] ?: 0L
            )
        }

    suspend fun toggleSavedEvent(eventId: String): Boolean {
        var isNowSaved = false
        context.festDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_EVENT_IDS] ?: emptySet()
            if (current.contains(eventId)) {
                prefs[Keys.SAVED_EVENT_IDS] = current - eventId
                isNowSaved = false
            } else {
                prefs[Keys.SAVED_EVENT_IDS] = current + eventId
                isNowSaved = true
            }
        }
        return isNowSaved
    }

    suspend fun markNoticeRead(noticeId: String) {
        context.festDataStore.edit { prefs ->
            val current = prefs[Keys.READ_NOTICE_IDS] ?: emptySet()
            prefs[Keys.READ_NOTICE_IDS] = current + noticeId
        }
    }

    suspend fun markAllNoticesRead(noticeIds: List<String>) {
        context.festDataStore.edit { prefs ->
            val current = prefs[Keys.READ_NOTICE_IDS] ?: emptySet()
            prefs[Keys.READ_NOTICE_IDS] = current + noticeIds
        }
    }

    suspend fun setLanguage(languageCode: String) {
        context.festDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = if (languageCode == "hi") "hi" else "en"
        }
    }

    suspend fun setThemeMode(themeMode: String) {
        context.festDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = when (themeMode) {
                "light", "dark", "system" -> themeMode
                else -> "system"
            }
        }
    }

    suspend fun setMyContingent(contingentId: String?) {
        context.festDataStore.edit { prefs ->
            if (contingentId.isNullOrBlank()) {
                prefs.remove(Keys.MY_CONTINGENT_ID)
            } else {
                prefs[Keys.MY_CONTINGENT_ID] = contingentId
            }
        }
    }

    suspend fun recordStaffActivity(nowMillis: Long = System.currentTimeMillis()) {
        context.festDataStore.edit { prefs ->
            prefs[Keys.STAFF_LAST_ACTIVE] = nowMillis
        }
    }

    suspend fun clearStaffSession() {
        context.festDataStore.edit { prefs ->
            prefs.remove(Keys.STAFF_LAST_ACTIVE)
        }
    }

    suspend fun recordFailedStaffAttempt(nowMillis: Long = System.currentTimeMillis()) {
        context.festDataStore.edit { prefs ->
            val currentAttempts = (prefs[Keys.FAILED_LOGIN_ATTEMPTS] ?: 0) + 1
            if (currentAttempts >= MAX_FAILED_ATTEMPTS) {
                prefs[Keys.FAILED_LOGIN_ATTEMPTS] = 0
                prefs[Keys.LOCKOUT_UNTIL_MILLIS] = nowMillis + LOCKOUT_DURATION_MS
            } else {
                prefs[Keys.FAILED_LOGIN_ATTEMPTS] = currentAttempts
            }
        }
    }

    suspend fun resetFailedAttempts() {
        context.festDataStore.edit { prefs ->
            prefs[Keys.FAILED_LOGIN_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 15L * 60L * 1000L // 15 minutes
        const val INACTIVITY_TIMEOUT_MS = 12L * 60L * 60L * 1000L // 12 hours
    }
}
