package com.example.core.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ValidatedRemoteUiConfig(
    val welcomeMessageMs: String = DEFAULT_WELCOME_MS,
    val welcomeMessageEn: String = DEFAULT_WELCOME_EN,
    val promoBannerVisible: Boolean = false,
    val promoBannerText: String = "",
    val announcementHighlightEnabled: Boolean = true,
    val appUpdateNotice: String = "",
    val minRecommendedVersionCode: Long = 1L,
    val sourceLabel: String = "Nilai Lalai Tempatan"
) {
    companion object {
        const val DEFAULT_WELCOME_MS = "Selamat Datang ke Portal Rasmi PSSGMM"
        const val DEFAULT_WELCOME_EN = "Welcome to the Official PSSGMM Portal"
    }
}

/**
 * Validated Firebase Remote Config adapter strictly limited to non-sensitive UI presentation.
 * NEVER used for membership entitlements, security permissions, prices, payments, or admin auth.
 */
class FirebaseRemoteConfigManager(private val context: Context) {

    private val _uiConfig = MutableStateFlow(ValidatedRemoteUiConfig())
    val uiConfig: StateFlow<ValidatedRemoteUiConfig> = _uiConfig.asStateFlow()

    fun initializeAndFetch(isDebugBuild: Boolean) {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        if (apps.isEmpty()) return

        runCatching {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            val settings = remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (isDebugBuild) 60L else 3600L
            }
            remoteConfig.setConfigSettingsAsync(settings)
            remoteConfig.setDefaultsAsync(
                mapOf(
                    "welcome_message_ms" to ValidatedRemoteUiConfig.DEFAULT_WELCOME_MS,
                    "welcome_message_en" to ValidatedRemoteUiConfig.DEFAULT_WELCOME_EN,
                    "promo_banner_visible" to false,
                    "promo_banner_text" to "",
                    "announcement_highlight_enabled" to true,
                    "app_update_notice" to "",
                    "min_recommended_version_code" to 1L
                )
            )
            applyValidatedConfig(remoteConfig, "Cache Tempatan")
            remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
                val label = if (task.isSuccessful) "Firebase Remote Config Aktif" else "Fallback Selamat (Luar Talian)"
                applyValidatedConfig(remoteConfig, label)
            }
        }
    }

    private fun applyValidatedConfig(rc: FirebaseRemoteConfig, sourceLabel: String) {
        _uiConfig.value = validateValues(
            welcomeMs = rc.getString("welcome_message_ms"),
            welcomeEn = rc.getString("welcome_message_en"),
            promoVisible = rc.getBoolean("promo_banner_visible"),
            promoText = rc.getString("promo_banner_text"),
            announcementHighlight = rc.getBoolean("announcement_highlight_enabled"),
            updateNotice = rc.getString("app_update_notice"),
            minVersionCode = rc.getLong("min_recommended_version_code"),
            sourceLabel = sourceLabel
        )
    }

    companion object {
        fun validateValues(
            welcomeMs: String,
            welcomeEn: String,
            promoVisible: Boolean,
            promoText: String,
            announcementHighlight: Boolean,
            updateNotice: String,
            minVersionCode: Long,
            sourceLabel: String
        ): ValidatedRemoteUiConfig {
            val cleanWelcomeMs = sanitizePresentationString(
                welcomeMs,
                ValidatedRemoteUiConfig.DEFAULT_WELCOME_MS,
                maxLen = 120
            )
            val cleanWelcomeEn = sanitizePresentationString(
                welcomeEn,
                ValidatedRemoteUiConfig.DEFAULT_WELCOME_EN,
                maxLen = 120
            )
            val cleanPromoText = sanitizePresentationString(promoText, "", maxLen = 160)
            val cleanUpdateNotice = sanitizePresentationString(updateNotice, "", maxLen = 180)
            return ValidatedRemoteUiConfig(
                welcomeMessageMs = cleanWelcomeMs,
                welcomeMessageEn = cleanWelcomeEn,
                promoBannerVisible = promoVisible && cleanPromoText.isNotBlank(),
                promoBannerText = cleanPromoText,
                announcementHighlightEnabled = announcementHighlight,
                appUpdateNotice = cleanUpdateNotice,
                minRecommendedVersionCode = minVersionCode.coerceIn(1L, 99999L),
                sourceLabel = sourceLabel
            )
        }

        private fun sanitizePresentationString(raw: String, fallback: String, maxLen: Int): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return fallback
            if (trimmed.contains("<script", ignoreCase = true) || trimmed.contains("javascript:", ignoreCase = true)) {
                return fallback
            }
            return trimmed.take(maxLen)
        }
    }
}
