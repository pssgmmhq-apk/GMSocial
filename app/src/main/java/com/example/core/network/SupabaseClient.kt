package com.example.core.network

import com.example.core.common.AppConfig
import com.example.core.common.AuthSession
import com.example.core.common.UserPreferences
import com.example.core.firebase.FirebaseTelemetryManager
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class ConfigurationRequired(val message: String) : NetworkResult<Nothing>
    data class Unauthorized(val message: String) : NetworkResult<Nothing>
    data class Error(val message: String, val code: Int? = null) : NetworkResult<Nothing>
}

@Serializable
data class OtpRequestBody(
    val email: String,
    val create_user: Boolean = true
)

@Serializable
data class VerifyOtpBody(
    val email: String,
    val token: String,
    val type: String = "email"
)

@Serializable
data class PasswordSignInBody(
    val email: String,
    val password: String
)

@Serializable
data class RefreshTokenBody(
    val refresh_token: String
)

@Serializable
data class MembershipSubmitPayload(
    val full_name: String,
    val email: String,
    val phone: String,
    val state_name: String,
    val district_name: String,
    val branch_name: String,
    val category_name: String,
    val consent_accepted: Boolean,
    val terms_accepted: Boolean,
    val idempotency_key: String
)

@Serializable
data class SendMessagePayload(
    val client_message_id: String,
    val conversation_id: String,
    val body: String,
    val reply_to_preview: String? = null
)

@Serializable
data class EventRsvpPayload(
    val event_id: String,
    val idempotency_key: String
)

@Serializable
data class CreateOrderPayload(
    val items: List<OrderLinePayload>,
    val shipping_address: String,
    val idempotency_key: String
)

@Serializable
data class OrderLinePayload(
    val product_id: String,
    val size: String,
    val quantity: Int
)

@Serializable
data class StorageSignRequest(
    val expiresIn: Int = 300
)

@Serializable
data class FcmTokenRegisterPayload(
    val fcm_token: String,
    val previous_token: String? = null,
    val installation_id: String,
    val platform: String = "android",
    val package_name: String = "my.pssgmm.app",
    val app_nickname: String = "GMSocial",
    val fcm_project_id: String = "pssgmm"
)

@Serializable
data class FcmTokenDeletePayload(
    val fcm_token: String
)

@Serializable
data class NotificationPreferencesSyncPayload(
    val user_id: String,
    val calls_enabled: Boolean,
    val messages_enabled: Boolean,
    val membership_enabled: Boolean,
    val announcements_enabled: Boolean,
    val events_enabled: Boolean,
    val orders_payments_enabled: Boolean,
    val promotions_enabled: Boolean,
    val hide_lockscreen_preview: Boolean
)

data class IceServerDescriptor(
    val urls: List<String>,
    val username: String? = null,
    val credential: String? = null
)

data class TurnCredentialsResponse(
    val iceServers: List<IceServerDescriptor>,
    val relayAvailable: Boolean,
    val mode: String,
    val detail: String,
    val ttlSeconds: Int = 3600
)

/**
 * Genuine OkHttp client for Supabase Environment A (Member Backend).
 * Uses Supabase-first direct routing by default and optional Cloudflare API Gateway if configured.
 * Accepts an optional baseUrlOverride + anonKeyOverride for local HTTP delivery integration tests.
 */
class SupabaseClient(
    private val baseUrlOverride: String? = null,
    private val anonKeyOverride: String? = null,
    private val appCheckTokenProvider: (suspend () -> String?)? = null,
    private val telemetryManager: FirebaseTelemetryManager? = null,
    private val callExecutor: ((Request) -> okhttp3.Response)? = null
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun getOkHttpClient(): OkHttpClient = okHttp

    private fun isConfigured(): Boolean {
        return !baseUrlOverride.isNullOrBlank() || AppConfig.getEnvironmentStatus().isSupabaseConfigured
    }

    private fun resolveBaseUrl(): String {
        return baseUrlOverride?.trimEnd('/') ?: AppConfig.resolveRestBaseUrl()
    }

    private fun resolveAuthUrl(): String {
        return baseUrlOverride?.trimEnd('/') ?: AppConfig.supabaseUrl
    }

    private fun resolveAnonKey(): String {
        return anonKeyOverride ?: AppConfig.supabaseAnonKey
    }

    suspend fun requestEmailOtp(email: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired(
                "Sambungan Supabase Persekitaran A belum dikonfigurasi. Tetapkan SUPABASE_URL dan SUPABASE_ANON_KEY dalam panel Secrets AI Studio."
            )
        }
        val payload = json.encodeToString(OtpRequestBody(email = email.trim()))
        executeRequest(
            url = "${resolveAuthUrl()}/auth/v1/otp",
            method = "POST",
            bodyJson = payload,
            bearerToken = null
        ).let { result ->
            when (result) {
                is NetworkResult.Success -> NetworkResult.Success(Unit)
                is NetworkResult.ConfigurationRequired -> result
                is NetworkResult.Unauthorized -> result
                is NetworkResult.Error -> NetworkResult.Error(
                    message = "Jika e-mel anda sah dan dibenarkan, kod OTP akan dihantar sebentar lagi.",
                    code = result.code
                )
            }
        }
    }

    suspend fun verifyEmailOtp(email: String, otpCode: String): NetworkResult<AuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Persekitaran Supabase A belum dikonfigurasi untuk pengesahan OTP."
                )
            }
            val payload = json.encodeToString(VerifyOtpBody(email = email.trim(), token = otpCode.trim()))
            when (val res = executeRequest("${resolveAuthUrl()}/auth/v1/verify", "POST", payload, null)) {
                is NetworkResult.Success -> parseAuthSession(res.data, email.trim())
                is NetworkResult.ConfigurationRequired -> res
                is NetworkResult.Unauthorized -> res
                is NetworkResult.Error -> NetworkResult.Error("Kod OTP tidak sah atau telah tamat tempoh.", res.code)
            }
        }

    suspend fun signInWithPassword(email: String, password: String): NetworkResult<AuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Persekitaran Supabase A belum dikonfigurasi. Sila isi Secrets sebelum log masuk."
                )
            }
            val payload = json.encodeToString(PasswordSignInBody(email.trim(), password))
            when (
                val res = executeRequest(
                    "${resolveAuthUrl()}/auth/v1/token?grant_type=password",
                    "POST",
                    payload,
                    null
                )
            ) {
                is NetworkResult.Success -> parseAuthSession(res.data, email.trim())
                is NetworkResult.ConfigurationRequired -> res
                is NetworkResult.Unauthorized -> res
                is NetworkResult.Error -> NetworkResult.Error(
                    "Log masuk gagal. Sila semak e-mel atau kata laluan anda.",
                    res.code
                )
            }
        }

    suspend fun refreshSession(refreshToken: String, fallbackEmail: String): NetworkResult<AuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired("Supabase tidak dikonfigurasi.")
            }
            val payload = json.encodeToString(RefreshTokenBody(refreshToken))
            when (
                val res = executeRequest(
                    "${resolveAuthUrl()}/auth/v1/token?grant_type=refresh_token",
                    "POST",
                    payload,
                    null
                )
            ) {
                is NetworkResult.Success -> parseAuthSession(res.data, fallbackEmail)
                is NetworkResult.ConfigurationRequired -> res
                is NetworkResult.Unauthorized -> res
                is NetworkResult.Error -> NetworkResult.Unauthorized("Sesi tamat tempoh. Sila log masuk semula.")
            }
        }

    suspend fun signOut(accessToken: String): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.Success(Unit)
        }
        when (val res = executeRequest("${resolveAuthUrl()}/auth/v1/logout", "POST", "{}", accessToken)) {
            is NetworkResult.Success -> NetworkResult.Success(Unit)
            is NetworkResult.ConfigurationRequired -> res
            is NetworkResult.Unauthorized -> NetworkResult.Success(Unit)
            is NetworkResult.Error -> res
        }
    }

    suspend fun submitMembershipApplication(
        accessToken: String,
        payload: MembershipSubmitPayload
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired(
                "Draf permohonan anda telah disimpan di peranti. Penghantaran rasmi memerlukan sambungan Supabase Persekitaran A."
            )
        }
        val body = json.encodeToString(payload)
        executeRequest(
            url = "${resolveBaseUrl()}/functions/v1/membership-submit",
            method = "POST",
            bodyJson = body,
            bearerToken = accessToken
        )
    }

    suspend fun verifyMembershipReference(opaqueRef: String): NetworkResult<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Pengesahan QR secara langsung memerlukan sambungan pelayan Supabase Persekitaran A."
                )
            }
            val safeRef = opaqueRef.trim()
            executeRequest(
                url = "${resolveBaseUrl()}/functions/v1/membership-verify?ref=$safeRef",
                method = "GET",
                bodyJson = null,
                bearerToken = null
            )
        }

    suspend fun sendMessage(accessToken: String, payload: SendMessagePayload): NetworkResult<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Mesej disimpan dalam giliran luar talian. Penghantaran masa nyata memerlukan Supabase Persekitaran A."
                )
            }
            executeRequest(
                url = "${resolveBaseUrl()}/rest/v1/messages",
                method = "POST",
                bodyJson = json.encodeToString(payload),
                bearerToken = accessToken
            )
        }

    suspend fun rsvpEvent(accessToken: String, payload: EventRsvpPayload): NetworkResult<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Pendaftaran acara memerlukan sambungan transaksi Supabase Persekitaran A."
                )
            }
            executeRequest(
                url = "${resolveBaseUrl()}/functions/v1/rsvp-event",
                method = "POST",
                bodyJson = json.encodeToString(payload),
                bearerToken = accessToken
            )
        }

    suspend fun createMerchOrder(accessToken: String, payload: CreateOrderPayload): NetworkResult<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired(
                    "Pengesahan harga dan stok pesanan memerlukan Edge Function Supabase Persekitaran A."
                )
            }
            executeRequest(
                url = "${resolveBaseUrl()}/functions/v1/create-order",
                method = "POST",
                bodyJson = json.encodeToString(payload),
                bearerToken = accessToken
            )
        }

    suspend fun createSignedStorageUrl(
        bucket: String,
        objectPath: String,
        accessToken: String,
        expiresInSeconds: Int = 300
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired(
                "Capaian media peribadi Supabase Storage memerlukan konfigurasi Persekitaran A."
            )
        }
        val cleanPath = objectPath.trimStart('/')
        val res = executeRequest(
            url = "${resolveBaseUrl()}/storage/v1/object/sign/$bucket/$cleanPath",
            method = "POST",
            bodyJson = json.encodeToString(StorageSignRequest(expiresIn = expiresInSeconds)),
            bearerToken = accessToken
        )
        when (res) {
            is NetworkResult.Success -> {
                val signedPath = runCatching {
                    json.parseToJsonElement(res.data).jsonObject["signedURL"]?.jsonPrimitive?.content.orEmpty()
                }.getOrDefault("")
                if (signedPath.isBlank()) {
                    NetworkResult.Error("Pelayan Storage tidak memulangkan pautan bertandatangan.")
                } else {
                    val fullUrl = if (signedPath.startsWith("https://")) {
                        signedPath
                    } else {
                        "${resolveAuthUrl()}/storage/v1$signedPath"
                    }
                    NetworkResult.Success(fullUrl)
                }
            }
            is NetworkResult.ConfigurationRequired -> res
            is NetworkResult.Unauthorized -> res
            is NetworkResult.Error -> res
        }
    }

    /**
     * Registers or rotates an FCM device token in Supabase `device_tokens` via Edge Function.
     */
    suspend fun registerFcmDeviceToken(
        accessToken: String,
        fcmToken: String,
        previousToken: String? = null,
        installationId: String = "android-default"
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired(
                "Pendaftaran token FCM memerlukan sambungan Supabase Persekitaran A."
            )
        }
        val payload = FcmTokenRegisterPayload(
            fcm_token = fcmToken,
            previous_token = previousToken?.takeIf { it.isNotBlank() && it != fcmToken },
            installation_id = installationId,
            platform = "android",
            package_name = AppConfig.packageName,
            app_nickname = AppConfig.appNickname,
            fcm_project_id = AppConfig.fcmProjectId
        )
        executeRequest(
            url = "${resolveBaseUrl()}/functions/v1/register-fcm-token",
            method = "POST",
            bodyJson = json.encodeToString(payload),
            bearerToken = accessToken
        )
    }

    suspend fun deactivateFcmDeviceToken(
        accessToken: String,
        fcmToken: String
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired("Supabase belum dikonfigurasi.")
        }
        executeRequest(
            url = "${resolveBaseUrl()}/functions/v1/register-fcm-token",
            method = "DELETE",
            bodyJson = json.encodeToString(FcmTokenDeletePayload(fcm_token = fcmToken)),
            bearerToken = accessToken
        )
    }

    suspend fun syncNotificationPreferences(
        userId: String,
        accessToken: String,
        prefs: UserPreferences
    ): NetworkResult<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext NetworkResult.ConfigurationRequired("Supabase belum dikonfigurasi.")
        }
        val payload = NotificationPreferencesSyncPayload(
            user_id = userId,
            calls_enabled = prefs.notifyCalls,
            messages_enabled = prefs.notifyMessages,
            membership_enabled = prefs.notifyMembership,
            announcements_enabled = prefs.notifyAnnouncements,
            events_enabled = prefs.notifyEvents,
            orders_payments_enabled = prefs.notifyOrdersAndPayments,
            promotions_enabled = prefs.notifyPromotions,
            hide_lockscreen_preview = prefs.hideNotificationPreviewsOnLockScreen
        )
        executeRequest(
            url = "${resolveBaseUrl()}/rest/v1/notification_preferences",
            method = "POST",
            bodyJson = json.encodeToString(payload),
            bearerToken = accessToken,
            extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates")
        )
    }

    suspend fun fetchNotificationHistory(accessToken: String): NetworkResult<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext NetworkResult.ConfigurationRequired("Supabase belum dikonfigurasi.")
            }
            executeRequest(
                url = "${resolveBaseUrl()}/rest/v1/notifications?order=created_at.desc&limit=50",
                method = "GET",
                bodyJson = null,
                bearerToken = accessToken
            )
        }

    suspend fun fetchTurnCredentials(accessToken: String): TurnCredentialsResponse =
        withContext(Dispatchers.IO) {
            val endpoint = AppConfig.turnApiBaseUrl.ifBlank {
                if (isConfigured()) {
                    "${resolveBaseUrl()}/functions/v1/turn-credentials"
                } else {
                    ""
                }
            }
            if (endpoint.isBlank()) {
                return@withContext stunOnlyFallback(
                    detail = "Pelayan Supabase & TURN Cloudflare belum dikonfigurasi. Menggunakan mod STUN langsung sahaja; geganti TURN tidak tersedia."
                )
            }
            when (val res = executeRequest(url = endpoint, method = "POST", bodyJson = "{}", bearerToken = accessToken)) {
                is NetworkResult.Success -> parseTurnResponse(res.data)
                is NetworkResult.ConfigurationRequired -> stunOnlyFallback(res.message)
                is NetworkResult.Unauthorized -> TurnCredentialsResponse(
                    iceServers = emptyList(),
                    relayAvailable = false,
                    mode = "unauthorized",
                    detail = res.message
                )
                is NetworkResult.Error -> {
                    val detail = if (res.code == 503 || res.code == 404) {
                        "Fungsi Edge TURN Cloudflare belum dikonfigurasi di pelayan (${res.code}). Sambungan geganti tidak tersedia — beralih kepada STUN langsung sahaja."
                    } else {
                        "Gagal menghubungi perkhidmatan TURN (${res.code ?: "rangkaian"}). Beralih kepada STUN langsung tanpa geganti."
                    }
                    stunOnlyFallback(detail)
                }
            }
        }

    internal fun parseTurnResponse(rawJson: String): TurnCredentialsResponse {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val servers = root["iceServers"]?.jsonArray?.mapNotNull { elem ->
                val obj = elem.jsonObject
                val urls = obj["urls"]?.jsonArray?.mapNotNull { it.jsonPrimitive.content } ?: emptyList()
                if (urls.isEmpty()) null else IceServerDescriptor(
                    urls = urls,
                    username = obj["username"]?.jsonPrimitive?.content,
                    credential = obj["credential"]?.jsonPrimitive?.content
                )
            }.orEmpty()
            val hasTurnUrl = servers.any { s -> s.urls.any { it.startsWith("turn:") || it.startsWith("turns:") } }
            val relayAvailable = root["relayAvailable"]?.jsonPrimitive?.booleanOrNull ?: hasTurnUrl
            val mode = root["mode"]?.jsonPrimitive?.content
                ?: if (relayAvailable) "cloudflare_turn" else "stun_fallback"
            val detail = root["detail"]?.jsonPrimitive?.content
                ?: if (relayAvailable) {
                    "Kelayakan sementara Cloudflare TURN berjaya diperoleh."
                } else {
                    "Geganti TURN Cloudflare belum dikonfigurasi. Mod STUN P2P langsung digunakan; sambungan di belakang NAT simetri mungkin gagal."
                }
            val ttl = root["ttlSeconds"]?.jsonPrimitive?.intOrNull ?: 3600
            TurnCredentialsResponse(
                iceServers = servers.ifEmpty { defaultStunServers() },
                relayAvailable = relayAvailable,
                mode = mode,
                detail = detail,
                ttlSeconds = ttl
            )
        }.getOrElse {
            stunOnlyFallback("Respons kelayakan TURN tidak dapat dihuraikan; beralih kepada STUN langsung sahaja.")
        }
    }

    private fun stunOnlyFallback(detail: String): TurnCredentialsResponse = TurnCredentialsResponse(
        iceServers = defaultStunServers(),
        relayAvailable = false,
        mode = "stun_fallback",
        detail = detail,
        ttlSeconds = 0
    )

    private fun defaultStunServers(): List<IceServerDescriptor> = listOf(
        IceServerDescriptor(urls = listOf("stun:stun.l.google.com:19302"))
    )

    private fun parseAuthSession(rawJson: String, fallbackEmail: String): NetworkResult<AuthSession> {
        return runCatching {
            val root: JsonObject = json.parseToJsonElement(rawJson).jsonObject
            val accessToken = root["access_token"]?.jsonPrimitive?.content.orEmpty()
            val refreshToken = root["refresh_token"]?.jsonPrimitive?.content.orEmpty()
            val expiresIn = root["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600L
            val userObj = root["user"]?.jsonObject
            val userId = userObj?.get("id")?.jsonPrimitive?.content.orEmpty()
            val email = userObj?.get("email")?.jsonPrimitive?.content ?: fallbackEmail
            val confirmed = userObj?.get("email_confirmed_at")?.jsonPrimitive?.content?.isNotBlank() == true
            if (accessToken.isBlank() || userId.isBlank()) {
                NetworkResult.Error("Respons sesi pengesahan tidak lengkap.")
            } else {
                NetworkResult.Success(
                    AuthSession(
                        userId = userId,
                        email = email,
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn,
                        isEmailVerified = confirmed
                    )
                )
            }
        }.getOrElse {
            NetworkResult.Error("Gagal memproses respons pengesahan pelayan.")
        }
    }

    private fun executeRequest(
        url: String,
        method: String,
        bodyJson: String?,
        bearerToken: String?,
        extraHeaders: Map<String, String> = emptyMap()
    ): NetworkResult<String> {
        val builder = Request.Builder()
            .url(url)
            .addHeader("apikey", resolveAnonKey())
            .addHeader("Accept", "application/json")
        if (!bearerToken.isNullOrBlank()) {
            builder.addHeader("Authorization", "Bearer $bearerToken")
        }
        val tokenProvider = appCheckTokenProvider
        if (tokenProvider != null && url.contains("/functions/v1/")) {
            val appCheckToken = runCatching { runBlocking { tokenProvider.invoke() } }.getOrNull()
            if (!appCheckToken.isNullOrBlank()) {
                builder.addHeader("X-Firebase-AppCheck", appCheckToken)
            }
        }
        extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((bodyJson ?: "{}").toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch((bodyJson ?: "{}").toRequestBody(jsonMediaType))
            "DELETE" -> builder.delete((bodyJson ?: "{}").toRequestBody(jsonMediaType))
        }
        val metric = telemetryManager?.startHttpMetric(url, method)
        return try {
            val builtRequest = builder.build()
            val response = callExecutor?.invoke(builtRequest) ?: okHttp.newCall(builtRequest).execute()
            response.use { res ->
                telemetryManager?.stopHttpMetric(metric, res.code)
                val text = res.body?.string().orEmpty()
                when {
                    res.isSuccessful -> NetworkResult.Success(text)
                    res.code == 401 || res.code == 403 ->
                        NetworkResult.Unauthorized("Sesi tidak sah atau kebenaran akses ditolak (${res.code}).")
                    else -> {
                        if (res.code >= 500) {
                            telemetryManager?.recordSafeNonFatal(
                                "SupabaseHttp5xx",
                                IllegalStateException("HTTP ${res.code} on ${url.substringBefore("?")}")
                            )
                        }
                        NetworkResult.Error("Ralat pelayan (${res.code}). Sila cuba sebentar lagi.", res.code)
                    }
                }
            }
        } catch (ioe: IOException) {
            telemetryManager?.stopHttpMetric(metric, null)
            telemetryManager?.recordSafeNonFatal("SupabaseNetworkIO", ioe)
            NetworkResult.Error("Sambungan rangkaian terputus. Sila semak capaian internet anda.")
        }
    }
}
