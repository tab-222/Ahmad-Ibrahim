package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rescue_preferences")

data class UserPreferences(
    val activeAdminId: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val notifyNewReport: Boolean = true,
    val notifyFollowUp: Boolean = true,
    val notifyHighPriority: Boolean = true,
    val notifyReferralStatus: Boolean = true
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ACTIVE_ADMIN_ID = longPreferencesKey("active_admin_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_NEW_REPORT = booleanPreferencesKey("notify_new_report")
        val NOTIFY_FOLLOW_UP = booleanPreferencesKey("notify_follow_up")
        val NOTIFY_HIGH_PRIORITY = booleanPreferencesKey("notify_high_priority")
        val NOTIFY_REFERRAL_STATUS = booleanPreferencesKey("notify_referral_status")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val lang = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE_CODE] }
            ?: AppLanguage.ENGLISH
        UserPreferences(
            activeAdminId = prefs[Keys.ACTIVE_ADMIN_ID],
            themeMode = theme,
            language = lang,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyNewReport = prefs[Keys.NOTIFY_NEW_REPORT] ?: true,
            notifyFollowUp = prefs[Keys.NOTIFY_FOLLOW_UP] ?: true,
            notifyHighPriority = prefs[Keys.NOTIFY_HIGH_PRIORITY] ?: true,
            notifyReferralStatus = prefs[Keys.NOTIFY_REFERRAL_STATUS] ?: true
        )
    }

    suspend fun setActiveAdminId(adminId: Long?) {
        context.dataStore.edit { prefs ->
            if (adminId == null) prefs.remove(Keys.ACTIVE_ADMIN_ID)
            else prefs[Keys.ACTIVE_ADMIN_ID] = adminId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs -> prefs[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationChannelToggle(
        newReport: Boolean? = null,
        followUp: Boolean? = null,
        highPriority: Boolean? = null,
        referralStatus: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            newReport?.let { prefs[Keys.NOTIFY_NEW_REPORT] = it }
            followUp?.let { prefs[Keys.NOTIFY_FOLLOW_UP] = it }
            highPriority?.let { prefs[Keys.NOTIFY_HIGH_PRIORITY] = it }
            referralStatus?.let { prefs[Keys.NOTIFY_REFERRAL_STATUS] = it }
        }
    }
}
