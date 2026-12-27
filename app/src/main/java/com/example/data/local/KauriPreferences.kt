package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kauriDataStore by preferencesDataStore(name = "kauri_settings")

data class UserPreferences(
    val currencyCode: String = "XOF",
    val discreetMode: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 30,
    val budgetAlertsEnabled: Boolean = true,
    val themeMode: String = "LIGHT", // LIGHT (default), SYSTEM, DARK
    val reduceTransparency: Boolean = false,
    val preferAiVoice: Boolean = true
)

class KauriPreferences(private val context: Context) {
    private object Keys {
        val CURRENCY = stringPreferencesKey("currency_code")
        val DISCREET = booleanPreferencesKey("discreet_mode")
        val BIOMETRIC = booleanPreferencesKey("biometric_lock")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val BUDGET_ALERTS = booleanPreferencesKey("budget_alerts_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode_v2")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val PREFER_AI_VOICE = booleanPreferencesKey("prefer_ai_voice")
    }

    val preferencesFlow: Flow<UserPreferences> = context.kauriDataStore.data.map { prefs ->
        UserPreferences(
            currencyCode = prefs[Keys.CURRENCY] ?: "XOF",
            discreetMode = prefs[Keys.DISCREET] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            dailyReminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            dailyReminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 30,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS] ?: true,
            themeMode = prefs[Keys.THEME_MODE] ?: "LIGHT",
            reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
            preferAiVoice = prefs[Keys.PREFER_AI_VOICE] ?: true
        )
    }

    suspend fun setCurrency(code: String) {
        context.kauriDataStore.edit { it[Keys.CURRENCY] = code }
    }

    suspend fun setDiscreetMode(enabled: Boolean) {
        context.kauriDataStore.edit { it[Keys.DISCREET] = enabled }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.kauriDataStore.edit { it[Keys.BIOMETRIC] = enabled }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int? = null, minute: Int? = null) {
        context.kauriDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER] = enabled
            if (hour != null) prefs[Keys.REMINDER_HOUR] = hour
            if (minute != null) prefs[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setBudgetAlerts(enabled: Boolean) {
        context.kauriDataStore.edit { it[Keys.BUDGET_ALERTS] = enabled }
    }

    suspend fun setThemeMode(mode: String) {
        context.kauriDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setReduceTransparency(reduce: Boolean) {
        context.kauriDataStore.edit { it[Keys.REDUCE_TRANSPARENCY] = reduce }
    }

    suspend fun setPreferAiVoice(prefer: Boolean) {
        context.kauriDataStore.edit { it[Keys.PREFER_AI_VOICE] = prefer }
    }
}
