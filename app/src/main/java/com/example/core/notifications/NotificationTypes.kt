package com.example.core.notifications

import com.example.core.common.UserPreferences

object PssgmmNotificationChannels {
    const val CALLS = "pssgmm_calls"
    const val MESSAGES = "pssgmm_messages"
    const val MEMBERSHIP = "pssgmm_membership"
    const val ANNOUNCEMENTS = "pssgmm_announcements"
    const val EVENTS = "pssgmm_events"
    const val ORDERS = "pssgmm_orders"
    const val PROMOTIONS = "pssgmm_promotions"
}

enum class PssgmmNotificationCategory(
    val wireKey: String,
    val channelId: String,
    val labelBm: String,
    val isHighPriority: Boolean
) {
    INCOMING_VOICE_CALL("incoming_voice_call", PssgmmNotificationChannels.CALLS, "Panggilan Suara Masuk", true),
    INCOMING_VIDEO_CALL("incoming_video_call", PssgmmNotificationChannels.CALLS, "Panggilan Video Masuk", true),
    MISSED_CALL("missed_call", PssgmmNotificationChannels.CALLS, "Panggilan Terlepas", false),
    PRIVATE_MESSAGE("private_message", PssgmmNotificationChannels.MESSAGES, "Mesej Peribadi", true),
    GROUP_MESSAGE("group_message", PssgmmNotificationChannels.MESSAGES, "Mesej Kumpulan", true),
    MEMBERSHIP_APPROVAL("membership_approval", PssgmmNotificationChannels.MEMBERSHIP, "Kelulusan Keahlian", true),
    MEMBERSHIP_REJECTION("membership_rejection", PssgmmNotificationChannels.MEMBERSHIP, "Penolakan Keahlian", true),
    MEMBERSHIP_RENEWAL("membership_renewal", PssgmmNotificationChannels.MEMBERSHIP, "Peringatan Pembaharuan", false),
    OFFICIAL_ANNOUNCEMENT("official_announcement", PssgmmNotificationChannels.ANNOUNCEMENTS, "Pengumuman Rasmi", false),
    COMMUNITY_UPDATE("community_update", PssgmmNotificationChannels.ANNOUNCEMENTS, "Kemas Kini Komuniti", false),
    UPCOMING_ACTIVITY("upcoming_activity", PssgmmNotificationChannels.EVENTS, "Aktiviti Akan Datang", false),
    EVENT_REGISTRATION("event_registration", PssgmmNotificationChannels.EVENTS, "Pendaftaran Acara", false),
    KITAB_PUBLICATION("kitab_publication", PssgmmNotificationChannels.ANNOUNCEMENTS, "Kemas Kini Kitab", false),
    AUDIOBOOK_RELEASE("audiobook_release", PssgmmNotificationChannels.ANNOUNCEMENTS, "Terbitan Buku Audio", false),
    MERCH_PROMOTION("merch_promotion", PssgmmNotificationChannels.PROMOTIONS, "Promosi Barangan", false),
    ORDER_STATUS("order_status", PssgmmNotificationChannels.ORDERS, "Status Pesanan", false),
    PAYMENT_VERIFICATION("payment_verification", PssgmmNotificationChannels.ORDERS, "Pengesahan Bayaran", false),
    SHIPPING_UPDATE("shipping_update", PssgmmNotificationChannels.ORDERS, "Kemas Kini Penghantaran", false),
    REFUND_UPDATE("refund_update", PssgmmNotificationChannels.ORDERS, "Kemas Kini Bayaran Balik", false);

    companion object {
        fun fromWire(raw: String?): PssgmmNotificationCategory {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return when (normalized) {
                "incoming_voice_call", "voice_call" -> INCOMING_VOICE_CALL
                "incoming_video_call", "video_call" -> INCOMING_VIDEO_CALL
                "missed_call" -> MISSED_CALL
                "private_message", "message" -> PRIVATE_MESSAGE
                "group_message" -> GROUP_MESSAGE
                "membership_approval", "membership" -> MEMBERSHIP_APPROVAL
                "membership_rejection" -> MEMBERSHIP_REJECTION
                "membership_renewal" -> MEMBERSHIP_RENEWAL
                "official_announcement", "announcement" -> OFFICIAL_ANNOUNCEMENT
                "community_update" -> COMMUNITY_UPDATE
                "upcoming_activity", "activity_event", "event" -> UPCOMING_ACTIVITY
                "event_registration" -> EVENT_REGISTRATION
                "kitab_publication" -> KITAB_PUBLICATION
                "audiobook_release" -> AUDIOBOOK_RELEASE
                "merch_promotion", "promotion" -> MERCH_PROMOTION
                "order_status", "order" -> ORDER_STATUS
                "payment_verification" -> PAYMENT_VERIFICATION
                "shipping_update" -> SHIPPING_UPDATE
                "refund_update" -> REFUND_UPDATE
                else -> OFFICIAL_ANNOUNCEMENT
            }
        }
    }
}

data class ResolvedNotificationPayload(
    val id: String,
    val category: PssgmmNotificationCategory,
    val channelId: String,
    val title: String,
    val fullBody: String,
    val lockScreenSafeBody: String,
    val deepLinkUri: String,
    val shouldDisplaySystemAlert: Boolean,
    val isPrivateSensitive: Boolean,
    val callerName: String? = null,
    val conversationId: String? = null
)

object NotificationPayloadMapper {
    fun resolve(
        data: Map<String, String>,
        fallbackTitle: String?,
        fallbackBody: String?,
        prefs: UserPreferences,
        messageId: String? = null
    ): ResolvedNotificationPayload {
        val category = PssgmmNotificationCategory.fromWire(data["category"])
        val shouldDisplay = when (category) {
            PssgmmNotificationCategory.INCOMING_VOICE_CALL,
            PssgmmNotificationCategory.INCOMING_VIDEO_CALL,
            PssgmmNotificationCategory.MISSED_CALL -> prefs.notifyCalls
            PssgmmNotificationCategory.PRIVATE_MESSAGE,
            PssgmmNotificationCategory.GROUP_MESSAGE -> prefs.notifyMessages
            PssgmmNotificationCategory.MEMBERSHIP_APPROVAL,
            PssgmmNotificationCategory.MEMBERSHIP_REJECTION,
            PssgmmNotificationCategory.MEMBERSHIP_RENEWAL -> prefs.notifyMembership
            PssgmmNotificationCategory.OFFICIAL_ANNOUNCEMENT,
            PssgmmNotificationCategory.COMMUNITY_UPDATE,
            PssgmmNotificationCategory.KITAB_PUBLICATION,
            PssgmmNotificationCategory.AUDIOBOOK_RELEASE -> prefs.notifyAnnouncements
            PssgmmNotificationCategory.UPCOMING_ACTIVITY,
            PssgmmNotificationCategory.EVENT_REGISTRATION -> prefs.notifyEvents
            PssgmmNotificationCategory.PAYMENT_VERIFICATION,
            PssgmmNotificationCategory.ORDER_STATUS,
            PssgmmNotificationCategory.SHIPPING_UPDATE,
            PssgmmNotificationCategory.REFUND_UPDATE -> prefs.notifyOrdersAndPayments
            PssgmmNotificationCategory.MERCH_PROMOTION -> prefs.notifyPromotions
        }

        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: fallbackTitle?.takeIf { it.isNotBlank() }
            ?: category.labelBm
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: fallbackBody?.takeIf { it.isNotBlank() }
            ?: "Terdapat kemas kini baharu daripada PSSGMM."

        val isPrivateSensitive = category in setOf(
            PssgmmNotificationCategory.INCOMING_VOICE_CALL,
            PssgmmNotificationCategory.INCOMING_VIDEO_CALL,
            PssgmmNotificationCategory.MISSED_CALL,
            PssgmmNotificationCategory.PRIVATE_MESSAGE,
            PssgmmNotificationCategory.GROUP_MESSAGE,
            PssgmmNotificationCategory.MEMBERSHIP_APPROVAL,
            PssgmmNotificationCategory.MEMBERSHIP_REJECTION,
            PssgmmNotificationCategory.PAYMENT_VERIFICATION,
            PssgmmNotificationCategory.REFUND_UPDATE
        )

        val safeBody = if (prefs.hideNotificationPreviewsOnLockScreen && isPrivateSensitive) {
            "Kandungan tersembunyi atas tetapan privasi skrin kunci."
        } else {
            body
        }

        val targetId = data["target_id"]?.takeIf { it.isNotBlank() } ?: "latest"
        val cid = data["conversation_id"]?.takeIf { it.isNotBlank() } ?: targetId
        val explicitDeepLink = data["deep_link"]?.takeIf { it.startsWith("pssgmm://") || it.startsWith("https://") }
        val deepLink = explicitDeepLink ?: when (category) {
            PssgmmNotificationCategory.INCOMING_VOICE_CALL -> "pssgmm://call?cid=$cid&video=false"
            PssgmmNotificationCategory.INCOMING_VIDEO_CALL -> "pssgmm://call?cid=$cid&video=true"
            PssgmmNotificationCategory.MISSED_CALL,
            PssgmmNotificationCategory.PRIVATE_MESSAGE,
            PssgmmNotificationCategory.GROUP_MESSAGE -> "pssgmm://chat?cid=$cid"
            PssgmmNotificationCategory.MEMBERSHIP_APPROVAL,
            PssgmmNotificationCategory.MEMBERSHIP_RENEWAL -> "pssgmm://membership?tab=card"
            PssgmmNotificationCategory.MEMBERSHIP_REJECTION -> "pssgmm://membership?tab=register"
            PssgmmNotificationCategory.OFFICIAL_ANNOUNCEMENT,
            PssgmmNotificationCategory.COMMUNITY_UPDATE,
            PssgmmNotificationCategory.KITAB_PUBLICATION,
            PssgmmNotificationCategory.AUDIOBOOK_RELEASE -> "pssgmm://announcements?id=$targetId"
            PssgmmNotificationCategory.UPCOMING_ACTIVITY,
            PssgmmNotificationCategory.EVENT_REGISTRATION -> "pssgmm://event?id=$targetId"
            PssgmmNotificationCategory.PAYMENT_VERIFICATION,
            PssgmmNotificationCategory.ORDER_STATUS,
            PssgmmNotificationCategory.SHIPPING_UPDATE,
            PssgmmNotificationCategory.REFUND_UPDATE -> "pssgmm://orders?id=$targetId"
            PssgmmNotificationCategory.MERCH_PROMOTION -> "pssgmm://shop?id=$targetId"
        }

        val resolvedId = data["notification_id"]?.takeIf { it.isNotBlank() }
            ?: messageId?.takeIf { it.isNotBlank() }
            ?: "fcm_${System.currentTimeMillis()}"

        return ResolvedNotificationPayload(
            id = resolvedId,
            category = category,
            channelId = category.channelId,
            title = title,
            fullBody = body,
            lockScreenSafeBody = safeBody,
            deepLinkUri = deepLink,
            shouldDisplaySystemAlert = shouldDisplay,
            isPrivateSensitive = isPrivateSensitive,
            callerName = data["caller_name"]?.takeIf { it.isNotBlank() } ?: title,
            conversationId = cid
        )
    }
}
