package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "membership_drafts")
data class MembershipDraftEntity(
    @PrimaryKey val draftId: String = "active_draft",
    val fullName: String,
    val email: String,
    val phone: String,
    val stateName: String,
    val districtName: String,
    val branchName: String,
    val categoryName: String,
    val avatarUri: String?,
    val supportingDocUri: String?,
    val consentAccepted: Boolean,
    val termsAccepted: Boolean,
    val currentStep: Int,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "cached_cards")
data class CachedCardEntity(
    @PrimaryKey val cardId: String,
    val memberName: String,
    val membershipNumber: String,
    val branchName: String,
    val stateName: String,
    val categoryName: String,
    val statusName: String,
    val issuedAt: String,
    val validUntil: String,
    val opaqueVerificationToken: String,
    val lastVerifiedEpochMs: Long
)

@Entity(tableName = "cached_announcements")
data class CachedAnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val body: String,
    val category: String,
    val publishedAt: String,
    val isPinned: Boolean,
    val scopeName: String
)

@Entity(tableName = "queued_messages")
data class QueuedMessageEntity(
    @PrimaryKey val clientMessageId: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val replyToPreview: String?,
    val attachmentType: String?,
    val syncStatus: String,
    val createdAtEpochMs: Long,
    val retryCount: Int = 0
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val bookId: String,
    val lastChapterIndex: Int,
    val scrollOffsetRatio: Float,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "reader_bookmarks")
data class ReaderBookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterId: String,
    val chapterTitle: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "reader_notes")
data class ReaderNoteEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterId: String,
    val noteText: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "listening_progress")
data class ListeningProgressEntity(
    @PrimaryKey val audiobookId: String,
    val trackId: String,
    val positionMs: Long,
    val playbackSpeed: Float,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val itemKey: String,
    val productId: String,
    val productName: String,
    val selectedSize: String,
    val unitPriceMyr: Double,
    val quantity: Int
)

@Entity(tableName = "notification_history")
data class NotificationHistoryEntity(
    @PrimaryKey val id: String,
    val category: String,
    val channelId: String,
    val title: String,
    val body: String,
    val deepLink: String?,
    val fcmMessageId: String?,
    val deliverySource: String,
    val isRead: Boolean,
    val receivedAtEpochMs: Long
)
