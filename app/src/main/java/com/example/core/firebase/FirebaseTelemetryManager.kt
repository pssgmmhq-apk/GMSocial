package com.example.core.firebase

import android.content.Context
import android.os.Bundle
import com.example.BuildConfig
import com.example.core.common.AppConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.HttpMetric
import com.google.firebase.perf.metrics.Trace

/**
 * Privacy-conscious Firebase Analytics, Crashlytics, and Performance Monitoring manager.
 * - Never sends private message contents, passwords, JWTs, IC numbers, or Kitab notes.
 * - Enforces user analytics consent controls.
 * - Keeps Crashlytics & Performance Monitoring developer-facing only.
 */
class FirebaseTelemetryManager(private val context: Context) {

    private var startupTrace: Trace? = null

    private fun isFirebaseReady(): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun initialize(isDebugBuild: Boolean, analyticsConsentGranted: Boolean) {
        if (!isFirebaseReady()) return
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCrashlyticsCollectionEnabled(true)
            crashlytics.setCustomKey("app_nickname", AppConfig.appNickname)
            crashlytics.setCustomKey("package_name", AppConfig.packageName)
            crashlytics.setCustomKey("fcm_project_id", AppConfig.fcmProjectId)
            crashlytics.setCustomKey("build_env", if (isDebugBuild) "debug" else "release")
            crashlytics.setCustomKey("version_name", BuildConfig.VERSION_NAME)
            crashlytics.setCustomKey("mfa_disabled", AppConfig.IS_MFA_TEMPORARILY_DISABLED)
        }
        setAnalyticsConsent(analyticsConsentGranted)
        startAppStartupTrace()
    }

    fun setAnalyticsConsent(granted: Boolean) {
        if (!isFirebaseReady()) return
        runCatching {
            FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(granted)
        }
    }

    fun startAppStartupTrace() {
        if (!isFirebaseReady() || startupTrace != null) return
        runCatching {
            startupTrace = FirebasePerformance.getInstance().newTrace("gmsocial_app_startup").apply {
                putAttribute("build_type", BuildConfig.BUILD_TYPE)
                start()
            }
        }
    }

    fun stopAppStartupTrace() {
        runCatching {
            startupTrace?.stop()
            startupTrace = null
        }
    }

    fun startTrace(name: String, attributes: Map<String, String> = emptyMap()): Trace? {
        if (!isFirebaseReady()) return null
        return runCatching {
            FirebasePerformance.getInstance().newTrace(name).apply {
                attributes.forEach { (k, v) -> putAttribute(k.take(32), scrubSensitiveText(v).take(80)) }
                start()
            }
        }.getOrNull()
    }

    fun stopTrace(trace: Trace?) {
        runCatching { trace?.stop() }
    }

    fun startHttpMetric(url: String, method: String): HttpMetric? {
        if (!isFirebaseReady()) return null
        val sanitizedUrl = url.substringBefore("?")
        return runCatching {
            FirebasePerformance.getInstance().newHttpMetric(sanitizedUrl, method).apply { start() }
        }.getOrNull()
    }

    fun stopHttpMetric(metric: HttpMetric?, responseCode: Int?) {
        if (metric == null) return
        runCatching {
            if (responseCode != null) {
                metric.setHttpResponseCode(responseCode)
            }
            metric.stop()
        }
    }

    fun recordSafeNonFatal(tag: String, throwable: Throwable) {
        if (!isFirebaseReady()) return
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log("[$tag] ${scrubSensitiveText(throwable.message.orEmpty())}")
            crashlytics.recordException(
                IllegalStateException("${tag}: ${scrubSensitiveText(throwable.javaClass.simpleName)}")
            )
        }
    }

    // --- Operational Engagement Events (No PII, No Private Messages, No Tokens) ---

    fun logRegistrationCompleted(method: String) = logSafeEvent(
        FirebaseAnalytics.Event.SIGN_UP,
        mapOf(FirebaseAnalytics.Param.METHOD to method)
    )

    fun logMembershipApplicationSubmitted(category: String) = logSafeEvent(
        "membership_application_submitted",
        mapOf("membership_category" to category)
    )

    fun logLoginSuccessful(method: String) = logSafeEvent(
        FirebaseAnalytics.Event.LOGIN,
        mapOf(FirebaseAnalytics.Param.METHOD to method)
    )

    fun logKitabOpened(bookId: String, category: String) = logSafeEvent(
        "kitab_opened",
        mapOf("book_id" to bookId, "category" to category)
    )

    fun logChapterOpened(bookId: String, chapterNumber: Int) = logSafeEvent(
        "chapter_opened",
        mapOf("book_id" to bookId, "chapter_number" to chapterNumber.toString())
    )

    fun logAudiobookStarted(audiobookId: String) = logSafeEvent(
        "audiobook_started",
        mapOf("audiobook_id" to audiobookId)
    )

    fun logProductViewed(productId: String, category: String) = logSafeEvent(
        FirebaseAnalytics.Event.VIEW_ITEM,
        mapOf(
            FirebaseAnalytics.Param.ITEM_ID to productId,
            FirebaseAnalytics.Param.ITEM_CATEGORY to category
        )
    )

    fun logProductAddedToCart(productId: String, size: String) = logSafeEvent(
        FirebaseAnalytics.Event.ADD_TO_CART,
        mapOf(
            FirebaseAnalytics.Param.ITEM_ID to productId,
            FirebaseAnalytics.Param.ITEM_VARIANT to size
        )
    )

    fun logCheckoutStarted(itemCount: Int, totalMyr: Double) = logSafeEvent(
        FirebaseAnalytics.Event.BEGIN_CHECKOUT,
        mapOf(
            "item_count" to itemCount.toString(),
            FirebaseAnalytics.Param.VALUE to "%.2f".format(totalMyr),
            FirebaseAnalytics.Param.CURRENCY to "MYR"
        )
    )

    fun logPurchaseCompleted(orderRef: String, totalMyr: Double) = logSafeEvent(
        FirebaseAnalytics.Event.PURCHASE,
        mapOf(
            FirebaseAnalytics.Param.TRANSACTION_ID to orderRef,
            FirebaseAnalytics.Param.VALUE to "%.2f".format(totalMyr),
            FirebaseAnalytics.Param.CURRENCY to "MYR"
        )
    )

    fun logEventRegistration(eventId: String, status: String) = logSafeEvent(
        "event_registration",
        mapOf("event_id" to eventId, "rsvp_status" to status)
    )

    fun logAnnouncementOpened(announcementId: String) = logSafeEvent(
        "announcement_opened",
        mapOf("announcement_id" to announcementId)
    )

    fun logNotificationOpened(category: String) = logSafeEvent(
        "notification_opened",
        mapOf("notification_category" to category)
    )

    private fun logSafeEvent(name: String, params: Map<String, String>) {
        if (!isFirebaseReady()) return
        runCatching {
            val bundle = Bundle().apply {
                params.forEach { (k, v) ->
                    putString(k.take(40), scrubSensitiveText(v).take(100))
                }
            }
            FirebaseAnalytics.getInstance(context).logEvent(name, bundle)
        }
    }

    companion object {
        private val tokenPattern = Regex("(Bearer\\s+[A-Za-z0-9._\\-]+|eyJ[A-Za-z0-9._\\-]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})")

        fun scrubSensitiveText(raw: String): String {
            return raw.replace(tokenPattern, "[REDACTED]")
        }
    }
}
