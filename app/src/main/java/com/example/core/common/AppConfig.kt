package com.example.core.common

import com.example.BuildConfig

data class EnvironmentStatus(
    val isSupabaseConfigured: Boolean,
    val isCloudflareGatewayConfigured: Boolean,
    val isTurnServerConfigured: Boolean,
    val isMfaTemporarilyDisabled: Boolean,
    val supabaseHost: String,
    val architectureMode: String,
    val fcmProjectId: String = AppConfig.fcmProjectId,
    val fcmProjectNumber: String = AppConfig.fcmProjectNumber,
    val appNickname: String = AppConfig.appNickname,
    val packageName: String = AppConfig.packageName
)

object AppConfig {
    private const val PLACEHOLDER_URL = "https://your-project-ref.supabase.co"
    private const val PLACEHOLDER_KEY = "YOUR_SUPABASE_ANON_KEY"

    /**
     * TOTP MFA is temporarily disabled until the official authenticator app workflow is ready.
     */
    const val IS_MFA_TEMPORARILY_DISABLED: Boolean = true

    val fcmProjectId: String
        get() = BuildConfig.FCM_PROJECT_ID

    val fcmProjectNumber: String
        get() = BuildConfig.FCM_PROJECT_NUMBER

    val appNickname: String
        get() = BuildConfig.APP_NICKNAME

    val packageName: String
        get() = BuildConfig.APPLICATION_ID

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    /**
     * Optional Cloudflare API Gateway URL. Null/empty during Supabase-first development.
     */
    val cloudflareGatewayUrl: String
        get() = BuildConfig.CF_API_GATEWAY_URL.trim().trimEnd('/')
            .takeUnless { it.isBlank() || it.equals("UNCONFIGURED", ignoreCase = true) }
            .orEmpty()

    /**
     * Optional TURN endpoint override. Defaults to Supabase Edge Function `/functions/v1/turn-credentials`
     * when Supabase Environment A is configured.
     */
    val turnApiBaseUrl: String
        get() = BuildConfig.TURN_API_BASE_URL.trim().trimEnd('/')
            .takeUnless { it.isBlank() || it.equals("UNCONFIGURED", ignoreCase = true) }
            .orEmpty()

    fun resolveRestBaseUrl(): String {
        return if (cloudflareGatewayUrl.startsWith("https://")) {
            cloudflareGatewayUrl
        } else {
            supabaseUrl
        }
    }

    fun getEnvironmentStatus(): EnvironmentStatus {
        val urlValid = supabaseUrl.startsWith("https://") &&
            supabaseUrl != PLACEHOLDER_URL &&
            !supabaseUrl.contains("your-project-ref", ignoreCase = true)
        val keyValid = supabaseAnonKey.isNotBlank() &&
            supabaseAnonKey != PLACEHOLDER_KEY &&
            supabaseAnonKey.length > 20
        val host = supabaseUrl.removePrefix("https://").substringBefore("/")
        val supabaseReady = urlValid && keyValid
        return EnvironmentStatus(
            isSupabaseConfigured = supabaseReady,
            isCloudflareGatewayConfigured = cloudflareGatewayUrl.startsWith("https://"),
            isTurnServerConfigured = turnApiBaseUrl.startsWith("https://") || supabaseReady,
            isMfaTemporarilyDisabled = IS_MFA_TEMPORARILY_DISABLED,
            supabaseHost = if (urlValid) host else "Belum Dikonfigurasi",
            architectureMode = if (cloudflareGatewayUrl.startsWith("https://")) {
                "Supabase-First + Gerbang Cloudflare"
            } else {
                "Supabase-First Langsung (Gerbang Cloudflare Pilihan)"
            }
        )
    }
}
