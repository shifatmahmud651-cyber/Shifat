package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.DateMoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.billCollectDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bill_collect_settings"
)

data class AppPreferences(
    val isAppLockEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val isPasswordMode: Boolean = false,
    val autoLockMinutes: Int = 5,
    val lastActiveMillis: Long = 0L,
    val operatorName: String = "অ্যাডমিন",
    val notifyDayBefore: Boolean = true,
    val notifyDayBeforeHour: Int = 9,
    val notifyDayBeforeMinute: Int = 0,
    val notifyOnDueDay: Boolean = true,
    val notifyOnDueDayHour: Int = 10,
    val notifyOnDueDayMinute: Int = 0,
    val notifyOverdueDaily: Boolean = true,
    val notifyOverdueHour: Int = 18,
    val notifyOverdueMinute: Int = 0
)

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val IS_PASSWORD_MODE = booleanPreferencesKey("is_password_mode")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val LAST_ACTIVE_MILLIS = longPreferencesKey("last_active_millis")
        val OPERATOR_NAME = stringPreferencesKey("operator_name")
        val NOTIFY_DAY_BEFORE = booleanPreferencesKey("notify_day_before")
        val NOTIFY_DAY_BEFORE_HOUR = intPreferencesKey("notify_day_before_hour")
        val NOTIFY_DAY_BEFORE_MINUTE = intPreferencesKey("notify_day_before_minute")
        val NOTIFY_ON_DUE_DAY = booleanPreferencesKey("notify_on_due_day")
        val NOTIFY_ON_DUE_DAY_HOUR = intPreferencesKey("notify_on_due_day_hour")
        val NOTIFY_ON_DUE_DAY_MINUTE = intPreferencesKey("notify_on_due_day_minute")
        val NOTIFY_OVERDUE_DAILY = booleanPreferencesKey("notify_overdue_daily")
        val NOTIFY_OVERDUE_HOUR = intPreferencesKey("notify_overdue_hour")
        val NOTIFY_OVERDUE_MINUTE = intPreferencesKey("notify_overdue_minute")
    }

    val preferencesFlow: Flow<AppPreferences> = context.billCollectDataStore.data.map { prefs ->
        AppPreferences(
            isAppLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            hasPinConfigured = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            isPasswordMode = prefs[Keys.IS_PASSWORD_MODE] ?: false,
            autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 5,
            lastActiveMillis = prefs[Keys.LAST_ACTIVE_MILLIS] ?: 0L,
            operatorName = prefs[Keys.OPERATOR_NAME]?.takeIf { it.isNotBlank() } ?: "অ্যাডমিন",
            notifyDayBefore = prefs[Keys.NOTIFY_DAY_BEFORE] ?: true,
            notifyDayBeforeHour = prefs[Keys.NOTIFY_DAY_BEFORE_HOUR] ?: 9,
            notifyDayBeforeMinute = prefs[Keys.NOTIFY_DAY_BEFORE_MINUTE] ?: 0,
            notifyOnDueDay = prefs[Keys.NOTIFY_ON_DUE_DAY] ?: true,
            notifyOnDueDayHour = prefs[Keys.NOTIFY_ON_DUE_DAY_HOUR] ?: 10,
            notifyOnDueDayMinute = prefs[Keys.NOTIFY_ON_DUE_DAY_MINUTE] ?: 0,
            notifyOverdueDaily = prefs[Keys.NOTIFY_OVERDUE_DAILY] ?: true,
            notifyOverdueHour = prefs[Keys.NOTIFY_OVERDUE_HOUR] ?: 18,
            notifyOverdueMinute = prefs[Keys.NOTIFY_OVERDUE_MINUTE] ?: 0
        )
    }

    suspend fun getPreferencesOnce(): AppPreferences = preferencesFlow.first()

    suspend fun setPin(secret: String, isPasswordMode: Boolean) {
        val salt = DateMoneyUtils.generateSalt()
        val hash = DateMoneyUtils.hashSecret(secret, salt)
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.IS_PASSWORD_MODE] = isPasswordMode
            prefs[Keys.APP_LOCK_ENABLED] = true
        }
    }

    suspend fun verifyPin(input: String): Boolean {
        val prefs = context.billCollectDataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val savedHash = prefs[Keys.PIN_HASH] ?: return false
        return DateMoneyUtils.hashSecret(input, salt) == savedHash
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_MINUTES] = minutes
        }
    }

    suspend fun updateLastActive(millis: Long = System.currentTimeMillis()) {
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_MILLIS] = millis
        }
    }

    suspend fun setOperatorName(name: String) {
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.OPERATOR_NAME] = name.trim().ifEmpty { "অ্যাডমিন" }
        }
    }

    suspend fun updateNotificationSettings(
        notifyDayBefore: Boolean,
        dayBeforeHour: Int,
        dayBeforeMinute: Int,
        notifyOnDueDay: Boolean,
        onDueDayHour: Int,
        onDueDayMinute: Int,
        notifyOverdueDaily: Boolean,
        overdueHour: Int,
        overdueMinute: Int
    ) {
        context.billCollectDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_DAY_BEFORE] = notifyDayBefore
            prefs[Keys.NOTIFY_DAY_BEFORE_HOUR] = dayBeforeHour
            prefs[Keys.NOTIFY_DAY_BEFORE_MINUTE] = dayBeforeMinute
            prefs[Keys.NOTIFY_ON_DUE_DAY] = notifyOnDueDay
            prefs[Keys.NOTIFY_ON_DUE_DAY_HOUR] = onDueDayHour
            prefs[Keys.NOTIFY_ON_DUE_DAY_MINUTE] = onDueDayMinute
            prefs[Keys.NOTIFY_OVERDUE_DAILY] = notifyOverdueDaily
            prefs[Keys.NOTIFY_OVERDUE_HOUR] = overdueHour
            prefs[Keys.NOTIFY_OVERDUE_MINUTE] = overdueMinute
        }
    }
}
