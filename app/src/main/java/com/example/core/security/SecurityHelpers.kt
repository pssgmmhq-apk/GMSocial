package com.example.core.security

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import java.io.File

object BiometricUnlockHelper {
    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun promptUnlock(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onCancelledOrError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onCancelledOrError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    onCancelledOrError("Pengesahan biometrik tidak sepadan.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.auth_biometric_title))
            .setSubtitle(activity.getString(R.string.auth_biometric_subtitle))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        prompt.authenticate(promptInfo)
    }
}

sealed interface DeepLinkTarget {
    data class VerifyMembership(val opaqueRef: String) : DeepLinkTarget
    data class EventDetail(val eventId: String) : DeepLinkTarget
    data class Conversation(val conversationId: String) : DeepLinkTarget
    data class IncomingCall(val peerId: String, val isVideo: Boolean) : DeepLinkTarget
    data class MembershipSection(val tab: String) : DeepLinkTarget
    data class AnnouncementDetail(val announcementId: String) : DeepLinkTarget
    data class OrderSection(val orderId: String) : DeepLinkTarget
    data class MerchandiseSection(val productId: String) : DeepLinkTarget
    data object NotificationsCenter : DeepLinkTarget
}

object DeepLinkValidator {
    private val allowedSchemes = setOf("pssgmm", "https")
    private val allowedHosts = setOf(
        "app.pssgmm.my",
        "verify.pssgmm.my",
        "verify",
        "event",
        "chat",
        "call",
        "membership",
        "announcements",
        "orders",
        "shop",
        "notifications"
    )
    private val safeTokenRegex = Regex("^[A-Za-z0-9_\\-]{2,128}$")

    fun parse(uri: Uri?): DeepLinkTarget? {
        if (uri == null) return null
        return parseParts(
            scheme = uri.scheme,
            host = uri.host,
            path = uri.path,
            refParam = uri.getQueryParameter("ref"),
            idParam = uri.getQueryParameter("id"),
            cidParam = uri.getQueryParameter("cid"),
            videoParam = uri.getQueryParameter("video"),
            tabParam = uri.getQueryParameter("tab")
        )
    }

    fun parseParts(
        scheme: String?,
        host: String?,
        path: String?,
        refParam: String?,
        idParam: String?,
        cidParam: String?,
        videoParam: String? = null,
        tabParam: String? = null
    ): DeepLinkTarget? {
        val normScheme = scheme?.lowercase() ?: return null
        if (normScheme !in allowedSchemes) return null
        val normHost = host?.lowercase() ?: return null
        if (normHost !in allowedHosts) return null

        if (normHost == "verify" || path?.startsWith("/verify") == true) {
            if (refParam != null && refParam.length >= 6 && safeTokenRegex.matches(refParam)) {
                return DeepLinkTarget.VerifyMembership(refParam)
            }
            return null
        }
        if (normHost == "event" || path?.startsWith("/event") == true) {
            if (idParam != null && safeTokenRegex.matches(idParam)) {
                return DeepLinkTarget.EventDetail(idParam)
            }
        }
        if (normHost == "chat" || path?.startsWith("/chat") == true) {
            if (cidParam != null && safeTokenRegex.matches(cidParam)) {
                return DeepLinkTarget.Conversation(cidParam)
            }
        }
        if (normHost == "call" || path?.startsWith("/call") == true) {
            if (cidParam != null && safeTokenRegex.matches(cidParam)) {
                return DeepLinkTarget.IncomingCall(cidParam, videoParam == "true")
            }
        }
        if (normHost == "membership" || path?.startsWith("/membership") == true) {
            val tab = if (tabParam != null && safeTokenRegex.matches(tabParam)) tabParam else "card"
            return DeepLinkTarget.MembershipSection(tab)
        }
        if (normHost == "announcements" || path?.startsWith("/announcements") == true) {
            val annId = if (idParam != null && safeTokenRegex.matches(idParam)) idParam else "latest"
            return DeepLinkTarget.AnnouncementDetail(annId)
        }
        if (normHost == "orders" || path?.startsWith("/orders") == true) {
            val ordId = if (idParam != null && safeTokenRegex.matches(idParam)) idParam else "latest"
            return DeepLinkTarget.OrderSection(ordId)
        }
        if (normHost == "shop" || path?.startsWith("/shop") == true) {
            val prodId = if (idParam != null && safeTokenRegex.matches(idParam)) idParam else "featured"
            return DeepLinkTarget.MerchandiseSection(prodId)
        }
        if (normHost == "notifications" || path?.startsWith("/notifications") == true) {
            return DeepLinkTarget.NotificationsCenter
        }
        return null
    }
}

data class DeviceRiskSignal(
    val isRootIndicatorPresent: Boolean,
    val isDebugBuild: Boolean,
    val summaryLabel: String
)

object DeviceIntegritySignal {
    fun evaluate(isDebuggable: Boolean): DeviceRiskSignal {
        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/app/Superuser.apk"
        )
        val hasSu = suPaths.any { runCatching { File(it).exists() }.getOrDefault(false) }
        val testKeys = Build.TAGS?.contains("test-keys") == true
        val flagged = hasSu || testKeys
        val label = when {
            flagged -> "Amaran Integriti Peranti (Isyarat Akses Root Dikesan)"
            isDebuggable -> "Mod Pembangunan / Ujian"
            else -> "Peranti Standard Disahkan"
        }
        return DeviceRiskSignal(
            isRootIndicatorPresent = flagged,
            isDebugBuild = isDebuggable,
            summaryLabel = label
        )
    }
}
