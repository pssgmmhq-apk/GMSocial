package com.example.core.network

import android.content.Context
import com.example.core.common.AppConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

data class FirebaseInfraStatus(
    val isFirebaseConfigPresent: Boolean,
    val appCheckMode: String,
    val fcmStatusLabel: String,
    val remoteConfigStatusLabel: String,
    val crashlyticsStatusLabel: String,
    val analyticsStatusLabel: String = "Sedia (Mematuhi Persetujuan Pengguna)",
    val performanceStatusLabel: String = "Aktif (Startup, Rangkaian & Jejak Tersuai)"
)

/**
 * Non-duplicating Firebase Spark mobile infrastructure adapter for `GMSocial` (`my.pssgmm.app`).
 * Uses Play Integrity App Check in release builds and Debug provider in debug builds.
 * Never creates a duplicate Firebase Auth, Firestore, Realtime DB, or Storage backend.
 */
class FirebaseInfraAdapter(private val context: Context) {

    @Volatile
    private var appCheckProviderLabel: String = "Menunggu Permulaan"

    fun getStatus(): FirebaseInfraStatus {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        val configured = apps.isNotEmpty()
        return if (configured) {
            FirebaseInfraStatus(
                isFirebaseConfigPresent = true,
                appCheckMode = appCheckProviderLabel,
                fcmStatusLabel = "Aktif — Projek ${AppConfig.fcmProjectId} (${AppConfig.packageName})",
                remoteConfigStatusLabel = "Aktif dengan nilai lalai & cache selamat",
                crashlyticsStatusLabel = "Aktif (PII, kata laluan & token ditapis)",
                analyticsStatusLabel = "Aktif (Dikawal oleh tetapan persetujuan privasi)",
                performanceStatusLabel = "Aktif (Permulaan aplikasi, API, Kitab & Audio)"
            )
        } else {
            FirebaseInfraStatus(
                isFirebaseConfigPresent = false,
                appCheckMode = "Menunggu google-services.json (Firebase Spark)",
                fcmStatusLabel = "Menunggu google-services.json",
                remoteConfigStatusLabel = "Menggunakan nilai lalai tempatan yang selamat",
                crashlyticsStatusLabel = "Belum Dikonfigurasi — memerlukan google-services.json",
                analyticsStatusLabel = "Belum Dikonfigurasi",
                performanceStatusLabel = "Belum Dikonfigurasi"
            )
        }
    }

    fun configureAppCheckIfAvailable(isDebugBuild: Boolean) {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        if (apps.isEmpty()) return
        runCatching {
            val appCheck = FirebaseAppCheck.getInstance()
            if (isDebugBuild) {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                appCheckProviderLabel = "Debug Provider Aktif (Mod Pembangunan — Sideload APK disokong)"
            } else {
                appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
                appCheckProviderLabel = "Play Integrity Aktif (Pengedaran Google Play)"
            }
        }
    }

    suspend fun getAppCheckTokenOrNull(forceRefresh: Boolean = false): String? {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        if (apps.isEmpty()) return null
        return suspendCancellableCoroutine { cont ->
            runCatching {
                FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.token.takeIf { it.isNotBlank() })
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun fetchCurrentFcmToken(onToken: (String) -> Unit) {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        if (apps.isEmpty()) return
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    onToken(token)
                }
            }
        }
    }
}
