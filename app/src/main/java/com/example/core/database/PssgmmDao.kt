package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PssgmmDao {
    // Membership Drafts
    @Query("SELECT * FROM membership_drafts WHERE draftId = 'active_draft' LIMIT 1")
    fun observeActiveDraft(): Flow<MembershipDraftEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: MembershipDraftEntity)

    @Query("DELETE FROM membership_drafts WHERE draftId = 'active_draft'")
    suspend fun clearDraft()

    // Cached Digital Membership Card
    @Query("SELECT * FROM cached_cards LIMIT 1")
    fun observeCachedCard(): Flow<CachedCardEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedCard(card: CachedCardEntity)

    @Query("DELETE FROM cached_cards")
    suspend fun clearCachedCards()

    // Cached Announcements
    @Query("SELECT * FROM cached_announcements ORDER BY isPinned DESC, publishedAt DESC")
    fun observeAnnouncements(): Flow<List<CachedAnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(items: List<CachedAnnouncementEntity>)

    // Queued Outgoing Messages
    @Query("SELECT * FROM queued_messages WHERE conversationId = :conversationId ORDER BY createdAtEpochMs ASC")
    fun observeConversationQueue(conversationId: String): Flow<List<QueuedMessageEntity>>

    @Query("SELECT * FROM queued_messages WHERE syncStatus IN ('QUEUED', 'FAILED') ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingOutgoingMessages(): List<QueuedMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQueuedMessage(message: QueuedMessageEntity)

    @Query("UPDATE queued_messages SET syncStatus = :status, retryCount = :retryCount WHERE clientMessageId = :clientMessageId")
    suspend fun updateMessageSyncStatus(clientMessageId: String, status: String, retryCount: Int)

    @Query("DELETE FROM queued_messages")
    suspend fun clearQueuedMessages()

    // Library Reading Progress, Bookmarks & Notes
    @Query("SELECT * FROM reading_progress")
    fun observeAllReadingProgress(): Flow<List<ReadingProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReadingProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reader_bookmarks WHERE bookId = :bookId ORDER BY createdAtEpochMs DESC")
    fun observeBookmarks(bookId: String): Flow<List<ReaderBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: ReaderBookmarkEntity)

    @Query("DELETE FROM reader_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM reader_notes WHERE bookId = :bookId ORDER BY createdAtEpochMs DESC")
    fun observeNotes(bookId: String): Flow<List<ReaderNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: ReaderNoteEntity)

    // Audiobook Listening Progress
    @Query("SELECT * FROM listening_progress")
    fun observeListeningProgress(): Flow<List<ListeningProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveListeningProgress(progress: ListeningProgressEntity)

    // Merchandise Cart
    @Query("SELECT * FROM cart_items")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE itemKey = :itemKey")
    suspend fun removeCartItem(itemKey: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    // Notification Delivery History & Unread Badges
    @Query("SELECT * FROM notification_history ORDER BY receivedAtEpochMs DESC LIMIT 200")
    fun observeNotificationHistory(): Flow<List<NotificationHistoryEntity>>

    @Query("SELECT COUNT(*) FROM notification_history WHERE isRead = 0")
    fun observeUnreadNotificationCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationHistory(item: NotificationHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seedNotificationHistory(items: List<NotificationHistoryEntity>)

    @Query("UPDATE notification_history SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE notification_history SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notification_history")
    suspend fun clearNotificationHistory()
}
