package com.example.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PssgmmApplication
import com.example.R
import com.example.core.common.AppNotification
import com.example.core.database.NotificationHistoryEntity
import com.example.core.network.NetworkResult
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service for PSSGMM (`GMSocial`, `my.pssgmm.app`, project `pssgmm`).
 * Handles:
 * 1. Device token registration & rotation (`onNewToken` -> compares previous token & syncs to Supabase).
 * 2. Foreground & background notification delivery across 13 domain categories and 7 channels.
 * 3. Durable local delivery history persistence (`notification_history`) and unread badge counts.
 * 4. Lockscreen privacy masking and validated deep linking (`pssgmm://...`).
 */
class PssgmmFcmService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = applicationContext as? PssgmmApplication ?: return
        serviceScope.launch {
            val prefs = app.container.userPreferencesStore.preferences.first()
            val previousToken = prefs.lastSyncedFcmToken
            val installationId = app.container.userPreferencesStore.getOrCreateInstallationId()
            val session = app.container.sessionVault.loadSession()
            if (session != null) {
                val res = app.container.supabaseClient.registerFcmDeviceToken(
                    accessToken = session.accessToken,
                    fcmToken = token,
                    previousToken = previousToken,
                    installationId = installationId
                )
                if (res is NetworkResult.Success) {
                    app.container.userPreferencesStore.recordSyncedFcmToken(token)
                }
            } else {
                // Save rotated token locally so it syncs immediately upon next login
                app.container.userPreferencesStore.recordSyncedFcmToken(token)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val app = applicationContext as? PssgmmApplication ?: return
        serviceScope.launch {
            val prefs = app.container.userPreferencesStore.preferences.first()
            val resolved = NotificationPayloadMapper.resolve(
                data = message.data,
                fallbackTitle = message.notification?.title,
                fallbackBody = message.notification?.body,
                prefs = prefs,
                messageId = message.messageId
            )

            val now = System.currentTimeMillis()
            val dao = app.container.database.pssgmmDao()

            // Persist delivery history regardless of app foreground/background state
            dao.upsertNotificationHistory(
                NotificationHistoryEntity(
                    id = resolved.id,
                    category = resolved.category.labelBm,
                    channelId = resolved.channelId,
                    title = resolved.title,
                    body = resolved.fullBody,
                    deepLink = resolved.deepLinkUri,
                    fcmMessageId = message.messageId,
                    deliverySource = "FCM",
                    isRead = false,
                    receivedAtEpochMs = now
                )
            )

            val unreadCount = dao.observeUnreadNotificationCount().first()
            val timeFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

            // Emit to foreground notification bus for instant in-app banner & badge refresh
            app.container.emitForegroundNotification(
                AppNotification(
                    id = resolved.id,
                    category = resolved.category.labelBm,
                    title = resolved.title,
                    summary = resolved.fullBody,
                    createdAt = timeFmt.format(Date(now)),
                    isRead = false,
                    deepLinkRoute = resolved.deepLinkUri
                )
            )

            if (!resolved.shouldDisplaySystemAlert) return@launch

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    this@PssgmmFcmService,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return@launch
            }

            val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(resolved.deepLinkUri), this@PssgmmFcmService, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_DEEP_LINK, resolved.deepLinkUri)
            }
            val pendingIntent = PendingIntent.getActivity(
                this@PssgmmFcmService,
                resolved.id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val visibility = if (prefs.hideNotificationPreviewsOnLockScreen && resolved.isPrivateSensitive) {
                NotificationCompat.VISIBILITY_PRIVATE
            } else {
                NotificationCompat.VISIBILITY_PUBLIC
            }

            val androidCategory = when (resolved.category) {
                PssgmmNotificationCategory.INCOMING_VOICE_CALL,
                PssgmmNotificationCategory.INCOMING_VIDEO_CALL -> NotificationCompat.CATEGORY_CALL
                PssgmmNotificationCategory.PRIVATE_MESSAGE,
                PssgmmNotificationCategory.GROUP_MESSAGE -> NotificationCompat.CATEGORY_MESSAGE
                PssgmmNotificationCategory.UPCOMING_ACTIVITY,
                PssgmmNotificationCategory.EVENT_REGISTRATION -> NotificationCompat.CATEGORY_EVENT
                PssgmmNotificationCategory.MERCH_PROMOTION -> NotificationCompat.CATEGORY_PROMO
                else -> NotificationCompat.CATEGORY_STATUS
            }

            val notification = if (
                resolved.category == PssgmmNotificationCategory.INCOMING_VOICE_CALL ||
                resolved.category == PssgmmNotificationCategory.INCOMING_VIDEO_CALL
            ) {
                IncomingCallNotificationHelper.buildIncomingCallNotification(
                    context = this@PssgmmFcmService,
                    notificationId = resolved.id.hashCode(),
                    resolved = resolved,
                    unreadBadgeCount = unreadCount,
                    visibility = visibility
                )
            } else {
                NotificationCompat.Builder(this@PssgmmFcmService, resolved.channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(resolved.title)
                    .setContentText(resolved.lockScreenSafeBody)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(resolved.lockScreenSafeBody))
                    .setCategory(androidCategory)
                    .setPriority(
                        if (resolved.category.isHighPriority) {
                            NotificationCompat.PRIORITY_HIGH
                        } else {
                            NotificationCompat.PRIORITY_DEFAULT
                        }
                    )
                    .setNumber(unreadCount.coerceAtLeast(1))
                    .setVisibility(visibility)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()
            }

            runCatching {
                NotificationManagerCompat.from(this@PssgmmFcmService)
                    .notify(resolved.id.hashCode(), notification)
            }
        }
    }

    companion object {
        const val EXTRA_DEEP_LINK = "pssgmm_deep_link"
    }
}
