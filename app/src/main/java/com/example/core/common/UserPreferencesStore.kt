package com.example.core.common

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.designsystem.ThemeMode
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.pssgmmPrefsDataStore by preferencesDataStore(name = "pssgmm_user_preferences")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.MS,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val biometricUnlockEnabled: Boolean = false,
    val hideNotificationPreviewsOnLockScreen: Boolean = true,
    val kitabFontSizeSp: Float = 17f,
    val kitabReadingTheme: ReadingTheme = ReadingTheme.WARM_IVORY,
    val analyticsConsentGranted: Boolean = false,
    // Granular Notification Preferences
    val notifyCalls: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyMembership: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifyEvents: Boolean = true,
    val notifyOrdersAndPayments: Boolean = true,
    val notifyPromotions: Boolean = false,
    // FCM Token Rotation Metadata
    val lastSyncedFcmToken: String? = null,
    val lastFcmSyncEpochMs: Long = 0L
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock")
        val HIDE_LOCKSCREEN_PREVIEW = booleanPreferencesKey("hide_lockscreen_preview")
        val KITAB_FONT_SIZE = floatPreferencesKey("kitab_font_size")
        val KITAB_THEME = stringPreferencesKey("kitab_theme")
        val ANALYTICS_CONSENT = booleanPreferencesKey("analytics_consent")

        val NOTIFY_CALLS = booleanPreferencesKey("notify_calls")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_MEMBERSHIP = booleanPreferencesKey("notify_membership")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
        val NOTIFY_EVENTS = booleanPreferencesKey("notify_events")
        val NOTIFY_ORDERS_PAYMENTS = booleanPreferencesKey("notify_orders_payments")
        val NOTIFY_PROMOTIONS = booleanPreferencesKey("notify_promotions")

        val LAST_SYNCED_FCM_TOKEN = stringPreferencesKey("last_synced_fcm_token")
        val LAST_FCM_SYNC_EPOCH_MS = longPreferencesKey("last_fcm_sync_epoch_ms")
        val FCM_INSTALLATION_ID = stringPreferencesKey("fcm_installation_id")
    }

    val preferences: Flow<UserPreferences> = context.pssgmmPrefsDataStore.data.map { prefs ->
        UserPreferences(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.MS,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()
            } ?: ThemeMode.LIGHT,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK] ?: false,
            hideNotificationPreviewsOnLockScreen = prefs[Keys.HIDE_LOCKSCREEN_PREVIEW] ?: true,
            kitabFontSizeSp = prefs[Keys.KITAB_FONT_SIZE] ?: 17f,
            kitabReadingTheme = prefs[Keys.KITAB_THEME]?.let { name ->
                runCatching { ReadingTheme.valueOf(name) }.getOrNull()
            } ?: ReadingTheme.WARM_IVORY,
            analyticsConsentGranted = prefs[Keys.ANALYTICS_CONSENT] ?: false,
            notifyCalls = prefs[Keys.NOTIFY_CALLS] ?: true,
            notifyMessages = prefs[Keys.NOTIFY_MESSAGES] ?: true,
            notifyMembership = prefs[Keys.NOTIFY_MEMBERSHIP] ?: true,
            notifyAnnouncements = prefs[Keys.NOTIFY_ANNOUNCEMENTS] ?: true,
            notifyEvents = prefs[Keys.NOTIFY_EVENTS] ?: true,
            notifyOrdersAndPayments = prefs[Keys.NOTIFY_ORDERS_PAYMENTS] ?: true,
            notifyPromotions = prefs[Keys.NOTIFY_PROMOTIONS] ?: false,
            lastSyncedFcmToken = prefs[Keys.LAST_SYNCED_FCM_TOKEN],
            lastFcmSyncEpochMs = prefs[Keys.LAST_FCM_SYNC_EPOCH_MS] ?: 0L
        )
    }

    suspend fun getOrCreateInstallationId(): String {
        val existing = context.pssgmmPrefsDataStore.data.first()[Keys.FCM_INSTALLATION_ID]
        if (!existing.isNullOrBlank()) return existing
        val created = "inst_${UUID.randomUUID()}"
        context.pssgmmPrefsDataStore.edit { it[Keys.FCM_INSTALLATION_ID] = created }
        return created
    }

    suspend fun recordSyncedFcmToken(token: String) {
        context.pssgmmPrefsDataStore.edit {
            it[Keys.LAST_SYNCED_FCM_TOKEN] = token
            it[Keys.LAST_FCM_SYNC_EPOCH_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clearSyncedFcmToken() {
        context.pssgmmPrefsDataStore.edit {
            it.remove(Keys.LAST_SYNCED_FCM_TOKEN)
            it[Keys.LAST_FCM_SYNC_EPOCH_MS] = 0L
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.pssgmmPrefsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.pssgmmPrefsDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setBiometricUnlock(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.BIOMETRIC_UNLOCK] = enabled }
    }

    suspend fun setHideLockscreenPreview(hide: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.HIDE_LOCKSCREEN_PREVIEW] = hide }
    }

    suspend fun setNotifyCalls(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_CALLS] = enabled }
    }

    suspend fun setNotifyMessages(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_MESSAGES] = enabled }
    }

    suspend fun setNotifyMembership(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_MEMBERSHIP] = enabled }
    }

    suspend fun setNotifyAnnouncements(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_ANNOUNCEMENTS] = enabled }
    }

    suspend fun setNotifyEvents(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_EVENTS] = enabled }
    }

    suspend fun setNotifyOrdersAndPayments(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_ORDERS_PAYMENTS] = enabled }
    }

    suspend fun setNotifyPromotions(enabled: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.NOTIFY_PROMOTIONS] = enabled }
    }

    suspend fun setKitabFontSize(sizeSp: Float) {
        context.pssgmmPrefsDataStore.edit { it[Keys.KITAB_FONT_SIZE] = sizeSp.coerceIn(14f, 26f) }
    }

    suspend fun setKitabReadingTheme(theme: ReadingTheme) {
        context.pssgmmPrefsDataStore.edit { it[Keys.KITAB_THEME] = theme.name }
    }

    suspend fun setAnalyticsConsent(granted: Boolean) {
        context.pssgmmPrefsDataStore.edit { it[Keys.ANALYTICS_CONSENT] = granted }
    }
}
