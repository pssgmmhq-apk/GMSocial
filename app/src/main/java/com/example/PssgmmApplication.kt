package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ApplicationInfo
import android.os.Build
import com.example.core.common.AppContainer
import com.example.core.notifications.PssgmmNotificationChannels

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PssgmmApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        container.firebaseInfraAdapter.configureAppCheckIfAvailable(isDebuggable)
        container.telemetryManager.initialize(isDebugBuild = isDebuggable, analyticsConsentGranted = false)
        container.remoteConfigManager.initializeAndFetch(isDebugBuild = isDebuggable)
        appInitScope.launch {
            val consent = container.userPreferencesStore.preferences.first().analyticsConsentGranted
            container.telemetryManager.setAnalyticsConsent(consent)
        }
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channels = listOf(
                NotificationChannel(
                    PssgmmNotificationChannels.CALLS,
                    "Panggilan Suara & Video",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Panggilan suara, video dan amaran panggilan terlepas WebRTC."
                    setShowBadge(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.MESSAGES,
                    "Mesej Peribadi & Kumpulan",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Mesej peribadi dan perbualan kumpulan gelanggang."
                    setShowBadge(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.MEMBERSHIP,
                    "Status & Pembaharuan Keahlian",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Kelulusan, penolakan dan peringatan pembaharuan keahlian PSSGMM."
                    setShowBadge(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.ANNOUNCEMENTS,
                    "Pengumuman Rasmi PSSGMM",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pekeliling dan pengumuman rasmi Majlis PSSGMM."
                    setShowBadge(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.EVENTS,
                    "Aktiviti & Acara Gelanggang",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Hebahan aktiviti, latihan pusat dan peringatan kehadiran."
                    setShowBadge(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.ORDERS,
                    "Pengesahan Bayaran & Status Pesanan",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pengesahan resit bayaran dan kemas kini penghantaran kedai rasmi."
                    setShowBadge(true)
                },
                NotificationChannel(
                    PssgmmNotificationChannels.PROMOTIONS,
                    "Promosi Barangan Rasmi",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Tawaran dan keluaran terhad pakaian serta kelengkapan rasmi."
                    setShowBadge(true)
                }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }
}
