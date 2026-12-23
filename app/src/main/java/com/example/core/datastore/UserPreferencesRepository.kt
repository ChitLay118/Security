package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.models.AppLanguage
import com.example.domain.models.ScheduledScanFrequency
import com.example.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novanexDataStore: DataStore<Preferences> by preferencesDataStore(name = "novanex_preferences")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val largeFileThresholdMb: Int = 50,
    val includeThumbnails: Boolean = true,
    val includeEmptyFolders: Boolean = true,
    val includeApks: Boolean = true,
    val scheduledScanFrequency: ScheduledScanFrequency = ScheduledScanFrequency.MANUAL,
    val notificationsEnabled: Boolean = false,
    val storageWarningEnabled: Boolean = true,
    val scanCompleteNotifyEnabled: Boolean = true,
    val tempWarningEnabled: Boolean = true,
    val tempWarningThresholdC: Float = 42.0f,
    val usageTrackingEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val LARGE_FILE_THRESHOLD_MB = intPreferencesKey("large_file_threshold_mb")
        val INCLUDE_THUMBNAILS = booleanPreferencesKey("include_thumbnails")
        val INCLUDE_EMPTY_FOLDERS = booleanPreferencesKey("include_empty_folders")
        val INCLUDE_APKS = booleanPreferencesKey("include_apks")
        val SCHEDULED_FREQ = stringPreferencesKey("scheduled_scan_freq")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val STORAGE_WARNING_ENABLED = booleanPreferencesKey("storage_warning_enabled")
        val SCAN_COMPLETE_NOTIFY = booleanPreferencesKey("scan_complete_notify")
        val TEMP_WARNING_ENABLED = booleanPreferencesKey("temp_warning_enabled")
        val TEMP_THRESHOLD_C = floatPreferencesKey("temp_threshold_c")
        val USAGE_TRACKING_ENABLED = booleanPreferencesKey("usage_tracking_enabled")
    }

    val preferences: Flow<UserPreferences> = context.novanexDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            largeFileThresholdMb = prefs[Keys.LARGE_FILE_THRESHOLD_MB] ?: 50,
            includeThumbnails = prefs[Keys.INCLUDE_THUMBNAILS] ?: true,
            includeEmptyFolders = prefs[Keys.INCLUDE_EMPTY_FOLDERS] ?: true,
            includeApks = prefs[Keys.INCLUDE_APKS] ?: true,
            scheduledScanFrequency = prefs[Keys.SCHEDULED_FREQ]?.let {
                runCatching { ScheduledScanFrequency.valueOf(it) }.getOrNull()
            } ?: ScheduledScanFrequency.MANUAL,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            storageWarningEnabled = prefs[Keys.STORAGE_WARNING_ENABLED] ?: true,
            scanCompleteNotifyEnabled = prefs[Keys.SCAN_COMPLETE_NOTIFY] ?: true,
            tempWarningEnabled = prefs[Keys.TEMP_WARNING_ENABLED] ?: true,
            tempWarningThresholdC = prefs[Keys.TEMP_THRESHOLD_C] ?: 42.0f,
            usageTrackingEnabled = prefs[Keys.USAGE_TRACKING_ENABLED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.novanexDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.novanexDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setLargeFileThresholdMb(mb: Int) {
        context.novanexDataStore.edit { it[Keys.LARGE_FILE_THRESHOLD_MB] = mb }
    }

    suspend fun setIncludeThumbnails(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.INCLUDE_THUMBNAILS] = enabled }
    }

    suspend fun setIncludeEmptyFolders(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.INCLUDE_EMPTY_FOLDERS] = enabled }
    }

    suspend fun setIncludeApks(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.INCLUDE_APKS] = enabled }
    }

    suspend fun setScheduledScanFrequency(freq: ScheduledScanFrequency) {
        context.novanexDataStore.edit { it[Keys.SCHEDULED_FREQ] = freq.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setStorageWarningEnabled(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.STORAGE_WARNING_ENABLED] = enabled }
    }

    suspend fun setScanCompleteNotifyEnabled(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.SCAN_COMPLETE_NOTIFY] = enabled }
    }

    suspend fun setTempWarningEnabled(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.TEMP_WARNING_ENABLED] = enabled }
    }

    suspend fun setTempWarningThresholdC(celsius: Float) {
        context.novanexDataStore.edit { it[Keys.TEMP_THRESHOLD_C] = celsius }
    }

    suspend fun setUsageTrackingEnabled(enabled: Boolean) {
        context.novanexDataStore.edit { it[Keys.USAGE_TRACKING_ENABLED] = enabled }
    }
}
