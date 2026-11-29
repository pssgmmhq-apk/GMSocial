package com.example.core.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import com.example.MainActivity
import com.example.PssgmmApplication
import com.example.R
import org.json.JSONObject

/**
 * Handles Android-native incoming call notification Answer / Decline actions cleanly.
 */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val conversationId = intent.getStringExtra(EXTRA_CONVERSATION_ID).orEmpty()
        if (notificationId != 0) {
            runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
        }
        if (intent.action == ACTION_DECLINE_CALL && conversationId.isNotBlank()) {
            val app = context.applicationContext as? PssgmmApplication
            app?.container?.realtimeClient?.sendCallSignal(
                callTopic = "realtime:call:$conversationId",
                signalType = "call_hangup",
                data = JSONObject().apply { put("reason", "declined_by_callee") }
            )
        }
    }

    companion object {
        const val ACTION_DECLINE_CALL = "my.pssgmm.app.ACTION_DECLINE_CALL"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    }
}

/**
 * Builds Android-native CallStyle notifications for incoming WebRTC voice & video calls.
 * FCM wakes the device and delivers the call invitation signal; actual audio/video media runs via WebRTC.
 */
object IncomingCallNotificationHelper {
    fun buildIncomingCallNotification(
        context: Context,
        notificationId: Int,
        resolved: ResolvedNotificationPayload,
        unreadBadgeCount: Int,
        visibility: Int
    ): Notification {
        val isVideo = resolved.category == PssgmmNotificationCategory.INCOMING_VIDEO_CALL
        val cid = resolved.conversationId ?: "conv-1"
        val callerPerson = Person.Builder()
            .setName(resolved.callerName ?: resolved.title)
            .setImportant(true)
            .build()

        val answerIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(resolved.deepLinkUri),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PssgmmFcmService.EXTRA_DEEP_LINK, resolved.deepLinkUri)
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DECLINE_CALL
            putExtra(CallActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(CallActionReceiver.EXTRA_CONVERSATION_ID, cid)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, PssgmmNotificationChannels.CALLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (isVideo) "Panggilan Video Masuk" else "Panggilan Suara Masuk")
            .setContentText(resolved.lockScreenSafeBody)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setAutoCancel(true)
            .setNumber(unreadBadgeCount.coerceAtLeast(1))
            .setVisibility(visibility)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    callerPerson,
                    declinePendingIntent,
                    answerPendingIntent
                ).setIsVideo(isVideo)
            )
            .setContentIntent(answerPendingIntent)
            .build()
    }
}
