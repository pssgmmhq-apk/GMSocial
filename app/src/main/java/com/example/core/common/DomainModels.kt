package com.example.core.common

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val displayLabel: String) {
    MS("ms", "Bahasa Melayu (Malaysia)"),
    EN("en", "English")
}

enum class MembershipStatus {
    UNREGISTERED,
    PENDING,
    CORRECTION_REQUIRED,
    APPROVED,
    REJECTED,
    SUSPENDED,
    EXPIRED
}

enum class VisibilityScope(val labelBm: String) {
    PUBLIC("Umum"),
    AUTHENTICATED("Ahli Berdaftar"),
    APPROVED_ONLY("Ahli Sah PSSGMM"),
    BRANCH_ONLY("Gelanggang"),
    ADMIN_ANNOUNCEMENT("Pengumuman Rasmi")
}

enum class MessageSyncStatus {
    QUEUED,
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}

enum class ReadingTheme(val labelBm: String) {
    WARM_IVORY("Gading Hangat"),
    CLASSIC_PAPER("Kertas Klasik"),
    CALM_NIGHT("Malam Tenang")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : UiState<T>
    data class Empty(val title: String, val description: String) : UiState<Nothing>
    data class Offline(val message: String) : UiState<Nothing>
    data class Unauthorized(val message: String) : UiState<Nothing>
    data class Error(val message: String, val correlationId: String? = null) : UiState<Nothing>
}

@Immutable
data class AuthSession(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val isEmailVerified: Boolean,
    val mfaEnabled: Boolean = false
)

@Immutable
data class MemberProfile(
    val userId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val stateName: String,
    val districtName: String,
    val branchName: String,
    val membershipCategory: String,
    val membershipStatus: MembershipStatus,
    val membershipNumber: String?,
    val validUntil: String?,
    val avatarUrl: String? = null
)

@Immutable
data class DigitalMembershipCard(
    val cardId: String,
    val memberName: String,
    val membershipNumber: String,
    val branchName: String,
    val stateName: String,
    val categoryName: String,
    val status: MembershipStatus,
    val issuedAt: String,
    val validUntil: String,
    val opaqueVerificationToken: String,
    val lastVerifiedEpochMs: Long
)

@Immutable
data class Announcement(
    val id: String,
    val title: String,
    val summary: String,
    val body: String,
    val category: String,
    val publishedAt: String,
    val isPinned: Boolean,
    val scope: VisibilityScope
)

@Immutable
data class CommunityPost(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorRole: String,
    val branchName: String,
    val title: String,
    val content: String,
    val createdAt: String,
    val scope: VisibilityScope,
    val isPinned: Boolean = false,
    val reactionCount: Int = 0,
    val commentCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isBookmarked: Boolean = false,
    val attachmentUri: String? = null
)

@Immutable
data class CommunityGroup(
    val id: String,
    val name: String,
    val branchOrScope: String,
    val memberCount: Int,
    val description: String,
    val isJoined: Boolean
)

@Immutable
data class DirectoryMember(
    val id: String,
    val fullName: String,
    val rankOrRole: String,
    val branchName: String,
    val stateName: String,
    val status: MembershipStatus
)

@Immutable
data class BookItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val author: String,
    val category: String,
    val languageTags: List<String>,
    val totalChapters: Int,
    val lastReadChapterIndex: Int = 0,
    val isOfflineAvailable: Boolean = true,
    val isAuthoritativeReference: Boolean = true
)

@Immutable
data class BookChapter(
    val id: String,
    val bookId: String,
    val chapterNumber: Int,
    val title: String,
    val arabicOrJawiHeading: String? = null,
    val arabicOrJawiExcerpt: String? = null,
    val malayText: String,
    val sourceCitation: String
)

@Immutable
data class AudiobookItem(
    val id: String,
    val title: String,
    val narrator: String,
    val category: String,
    val totalDurationLabel: String,
    val trackCount: Int,
    val isDownloadedOffline: Boolean = false
)

@Immutable
data class AudiobookTrack(
    val id: String,
    val audiobookId: String,
    val trackNumber: Int,
    val title: String,
    val durationSeconds: Int,
    val streamUrl: String
)

@Immutable
data class EventItem(
    val id: String,
    val title: String,
    val category: String,
    val dateLabel: String,
    val timeLabel: String,
    val venue: String,
    val branchName: String,
    val capacity: Int,
    val registeredCount: Int,
    val isRegistered: Boolean = false,
    val isWaitlisted: Boolean = false,
    val attendanceQrRef: String
)

@Immutable
data class ProductItem(
    val id: String,
    val name: String,
    val category: String,
    val priceMyr: Double,
    val stockCount: Int,
    val sizes: List<String>,
    val description: String,
    val isOfficialMerch: Boolean = true
)

@Immutable
data class CartItem(
    val productId: String,
    val productName: String,
    val selectedSize: String,
    val unitPriceMyr: Double,
    val quantity: Int
)

@Immutable
data class OrderRecord(
    val id: String,
    val orderNumber: String,
    val totalMyr: Double,
    val statusLabel: String,
    val paymentInstructionRef: String,
    val createdAt: String
)

@Immutable
data class ConversationSummary(
    val id: String,
    val title: String,
    val isGroup: Boolean,
    val lastMessagePreview: String,
    val lastTimestamp: String,
    val unreadCount: Int,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isOnline: Boolean = false,
    val peerUserId: String
)

@Immutable
data class ChatMessage(
    val id: String,
    val clientMessageId: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val timestampLabel: String,
    val isFromMe: Boolean,
    val syncStatus: MessageSyncStatus,
    val replyToPreview: String? = null,
    val reactionEmoji: String? = null,
    val attachmentType: String? = null
)

@Immutable
data class AppNotification(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val createdAt: String,
    val isRead: Boolean,
    val deepLinkRoute: String? = null
)

@Immutable
data class FreeTierQuotaMetric(
    val provider: String,
    val resourceName: String,
    val currentUsageLabel: String,
    val quotaLimitLabel: String,
    val usageRatio: Float,
    val isEstimated: Boolean
)
