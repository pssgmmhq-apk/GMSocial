package com.example.core.data

import android.content.Context
import com.example.core.common.Announcement
import com.example.core.common.AppConfig
import com.example.core.common.AppLanguage
import com.example.core.common.AppNotification
import com.example.core.common.AuthSession
import com.example.core.common.BookChapter
import com.example.core.common.CartItem
import com.example.core.common.ChatMessage
import com.example.core.common.DigitalMembershipCard
import com.example.core.common.MemberProfile
import com.example.core.common.MembershipStatus
import com.example.core.common.MessageSyncStatus
import com.example.core.common.OrderRecord
import com.example.core.common.ReadingTheme
import com.example.core.common.UserPreferences
import com.example.core.common.UserPreferencesStore
import com.example.core.database.CartItemEntity
import com.example.core.database.ListeningProgressEntity
import com.example.core.database.MembershipDraftEntity
import com.example.core.database.NotificationHistoryEntity
import com.example.core.database.PssgmmDao
import com.example.core.database.QueuedMessageEntity
import com.example.core.database.ReaderBookmarkEntity
import com.example.core.database.ReaderNoteEntity
import com.example.core.database.ReadingProgressEntity
import com.example.core.designsystem.ThemeMode
import com.example.core.firebase.FirebaseRemoteConfigManager
import com.example.core.firebase.FirebaseTelemetryManager
import com.example.core.network.CreateOrderPayload
import com.example.core.network.EventRsvpPayload
import com.example.core.network.FirebaseInfraAdapter
import com.example.core.network.FirebaseInfraStatus
import com.example.core.network.MembershipSubmitPayload
import com.example.core.network.NetworkResult
import com.example.core.network.OrderLinePayload
import com.example.core.network.SendMessagePayload
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseRealtimeClient
import com.example.core.notifications.PssgmmNotificationCategory
import com.example.core.security.KeystoreSessionVault
import com.example.core.sync.OfflineSyncWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class PssgmmRepository(
    private val context: Context,
    private val dao: PssgmmDao,
    private val sessionVault: KeystoreSessionVault,
    private val prefsStore: UserPreferencesStore,
    private val supabaseClient: SupabaseClient,
    private val realtimeClient: SupabaseRealtimeClient,
    private val firebaseInfra: FirebaseInfraAdapter,
    private val telemetryManager: FirebaseTelemetryManager,
    private val remoteConfigManager: FirebaseRemoteConfigManager,
    val foregroundNotifications: SharedFlow<AppNotification>
) {
    private val repoScope = CoroutineScope(Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    val remoteUiConfig = remoteConfigManager.uiConfig

    private val _authSession = MutableStateFlow(sessionVault.loadSession())
    val authSession: StateFlow<AuthSession?> = _authSession.asStateFlow()

    private val _memberProfile = MutableStateFlow(
        MemberProfile(
            userId = _authSession.value?.userId ?: "guest-local",
            fullName = "Pelawat / Ahli Belum Log Masuk",
            email = _authSession.value?.email ?: "Belum disahkan",
            phone = "",
            stateName = "Selangor",
            districtName = "Hulu Langat",
            branchName = "Gelanggang Utama Bangi",
            membershipCategory = "Ahli Biasa (Dewasa)",
            membershipStatus = MembershipStatus.UNREGISTERED,
            membershipNumber = null,
            validUntil = null
        )
    )
    val memberProfile: StateFlow<MemberProfile> = _memberProfile.asStateFlow()

    private val _orders = MutableStateFlow<List<OrderRecord>>(emptyList())
    val orders: StateFlow<List<OrderRecord>> = _orders.asStateFlow()

    private val _blockedAuthorIds = MutableStateFlow<Set<String>>(emptySet())
    val blockedAuthorIds: StateFlow<Set<String>> = _blockedAuthorIds.asStateFlow()

    val userPreferences: Flow<UserPreferences> = prefsStore.preferences

    val activeMembershipDraft: Flow<MembershipDraftEntity?> = dao.observeActiveDraft()

    val cachedDigitalCard: Flow<DigitalMembershipCard?> = dao.observeCachedCard().map { entity ->
        entity?.let {
            DigitalMembershipCard(
                cardId = it.cardId,
                memberName = it.memberName,
                membershipNumber = it.membershipNumber,
                branchName = it.branchName,
                stateName = it.stateName,
                categoryName = it.categoryName,
                status = runCatching { MembershipStatus.valueOf(it.statusName) }
                    .getOrDefault(MembershipStatus.UNREGISTERED),
                issuedAt = it.issuedAt,
                validUntil = it.validUntil,
                opaqueVerificationToken = it.opaqueVerificationToken,
                lastVerifiedEpochMs = it.lastVerifiedEpochMs
            )
        }
    }

    val cartItems: Flow<List<CartItem>> = dao.observeCartItems().map { list ->
        list.map {
            CartItem(
                productId = it.productId,
                productName = it.productName,
                selectedSize = it.selectedSize,
                unitPriceMyr = it.unitPriceMyr,
                quantity = it.quantity
            )
        }
    }

    val readingProgressMap: Flow<Map<String, Int>> = dao.observeAllReadingProgress().map { list ->
        list.associate { it.bookId to it.lastChapterIndex }
    }

    val notificationHistory: Flow<List<AppNotification>> = dao.observeNotificationHistory().map { list ->
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        list.map { item ->
            AppNotification(
                id = item.id,
                category = item.category,
                title = item.title,
                summary = item.body,
                createdAt = fmt.format(Date(item.receivedAtEpochMs)),
                isRead = item.isRead,
                deepLinkRoute = item.deepLink
            )
        }
    }

    val unreadNotificationCount: Flow<Int> = dao.observeUnreadNotificationCount()

    init {
        repoScope.launch {
            seedInitialNotificationHistoryIfNeeded()
            _authSession.value?.let { syncFcmAndNotificationInbox(it) }
        }
    }

    private suspend fun seedInitialNotificationHistoryIfNeeded() {
        val current = dao.observeNotificationHistory().first()
        if (current.isEmpty()) {
            val baseTime = System.currentTimeMillis()
            val seeds = PssgmmCatalogData.sampleNotifications.mapIndexed { idx, sample ->
                val mapped = PssgmmNotificationCategory.fromWire(sample.category)
                NotificationHistoryEntity(
                    id = sample.id,
                    category = sample.category,
                    channelId = mapped.channelId,
                    title = sample.title,
                    body = sample.summary,
                    deepLink = sample.deepLinkRoute ?: "pssgmm://announcements?id=${sample.id}",
                    fcmMessageId = null,
                    deliverySource = "Rujukan Tempatan",
                    isRead = sample.isRead,
                    receivedAtEpochMs = baseTime - ((idx + 1) * 3_600_000L)
                )
            }
            dao.seedNotificationHistory(seeds)
        }
    }

    fun observeBookmarks(bookId: String): Flow<List<ReaderBookmarkEntity>> = dao.observeBookmarks(bookId)
    fun observeNotes(bookId: String): Flow<List<ReaderNoteEntity>> = dao.observeNotes(bookId)
    fun observeListeningProgress(): Flow<List<ListeningProgressEntity>> = dao.observeListeningProgress()

    fun observeConversationMessages(conversationId: String): Flow<List<ChatMessage>> {
        val seeded = PssgmmCatalogData.sampleInitialMessages[conversationId].orEmpty()
        return dao.observeConversationQueue(conversationId).map { queued ->
            val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            val queuedMapped = queued.map { entity ->
                ChatMessage(
                    id = entity.clientMessageId,
                    clientMessageId = entity.clientMessageId,
                    conversationId = entity.conversationId,
                    senderId = entity.senderId,
                    senderName = entity.senderName,
                    body = entity.body,
                    timestampLabel = timeFmt.format(Date(entity.createdAtEpochMs)),
                    isFromMe = true,
                    syncStatus = runCatching { MessageSyncStatus.valueOf(entity.syncStatus) }
                        .getOrDefault(MessageSyncStatus.QUEUED),
                    replyToPreview = entity.replyToPreview,
                    attachmentType = entity.attachmentType
                )
            }
            seeded + queuedMapped
        }
    }

    fun getEnvironmentStatus() = AppConfig.getEnvironmentStatus()
    fun getFirebaseInfraStatus(): FirebaseInfraStatus = firebaseInfra.getStatus()

    suspend fun requestOtp(email: String): NetworkResult<Unit> = supabaseClient.requestEmailOtp(email)

    suspend fun verifyOtp(email: String, code: String): NetworkResult<AuthSession> {
        val result = supabaseClient.verifyEmailOtp(email, code)
        if (result is NetworkResult.Success) {
            onAuthenticated(result.data)
            telemetryManager.logLoginSuccessful("email_otp")
        }
        return result
    }

    suspend fun signInWithPassword(email: String, password: String): NetworkResult<AuthSession> {
        val result = supabaseClient.signInWithPassword(email, password)
        if (result is NetworkResult.Success) {
            onAuthenticated(result.data)
            telemetryManager.logLoginSuccessful("password")
        }
        return result
    }

    private fun onAuthenticated(session: AuthSession) {
        sessionVault.saveSession(session)
        _authSession.value = session
        _memberProfile.update {
            it.copy(
                userId = session.userId,
                email = session.email,
                fullName = session.email.substringBefore("@").replaceFirstChar { ch -> ch.uppercase() }
            )
        }
        realtimeClient.connect(session.accessToken)
        repoScope.launch {
            syncFcmAndNotificationInbox(session)
        }
    }

    fun syncFcmDeviceTokenNow() {
        val session = _authSession.value ?: return
        repoScope.launch {
            syncFcmAndNotificationInbox(session)
        }
    }

    private suspend fun syncFcmAndNotificationInbox(session: AuthSession) {
        val prefs = prefsStore.preferences.first()
        val installationId = prefsStore.getOrCreateInstallationId()
        firebaseInfra.fetchCurrentFcmToken { token ->
            repoScope.launch {
                val previous = prefs.lastSyncedFcmToken
                val regRes = supabaseClient.registerFcmDeviceToken(
                    accessToken = session.accessToken,
                    fcmToken = token,
                    previousToken = previous,
                    installationId = installationId
                )
                if (regRes is NetworkResult.Success) {
                    prefsStore.recordSyncedFcmToken(token)
                }
                supabaseClient.syncNotificationPreferences(session.userId, session.accessToken, prefs)
            }
        }
        val historyRes = supabaseClient.fetchNotificationHistory(session.accessToken)
        if (historyRes is NetworkResult.Success) {
            runCatching {
                val arr = json.parseToJsonElement(historyRes.data).jsonArray
                arr.forEach { elem ->
                    val obj = elem.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@forEach
                    val catWire = obj["category"]?.jsonPrimitive?.content
                    val cat = PssgmmNotificationCategory.fromWire(catWire)
                    dao.upsertNotificationHistory(
                        NotificationHistoryEntity(
                            id = id,
                            category = cat.labelBm,
                            channelId = cat.channelId,
                            title = obj["title"]?.jsonPrimitive?.content ?: cat.labelBm,
                            body = obj["body"]?.jsonPrimitive?.content.orEmpty(),
                            deepLink = obj["deep_link"]?.jsonPrimitive?.content,
                            fcmMessageId = obj["fcm_message_id"]?.jsonPrimitive?.content,
                            deliverySource = "Supabase + FCM",
                            isRead = obj["is_read"]?.jsonPrimitive?.booleanOrNull ?: false,
                            receivedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    suspend fun signOut() {
        val token = _authSession.value?.accessToken
        val fcmToken = prefsStore.preferences.first().lastSyncedFcmToken
        if (!token.isNullOrBlank()) {
            if (!fcmToken.isNullOrBlank()) {
                supabaseClient.deactivateFcmDeviceToken(token, fcmToken)
            }
            supabaseClient.signOut(token)
        }
        prefsStore.clearSyncedFcmToken()
        realtimeClient.disconnect()
        sessionVault.clearSession()
        dao.clearCachedCards()
        dao.clearQueuedMessages()
        _authSession.value = null
        _memberProfile.update {
            it.copy(
                userId = "guest-local",
                fullName = "Pelawat / Ahli Belum Log Masuk",
                email = "Belum disahkan",
                membershipStatus = MembershipStatus.UNREGISTERED,
                membershipNumber = null,
                validUntil = null
            )
        }
    }

    suspend fun markNotificationRead(id: String) {
        dao.markNotificationRead(id)
    }

    suspend fun markAllNotificationsRead() {
        dao.markAllNotificationsRead()
    }

    suspend fun saveMembershipDraft(draft: MembershipDraftEntity) {
        dao.saveDraft(draft)
    }

    suspend fun submitMembershipApplication(draft: MembershipDraftEntity): NetworkResult<String> {
        dao.saveDraft(draft)
        val session = _authSession.value
            ?: return NetworkResult.Unauthorized("Sila log masuk dengan akaun Supabase Environment A yang disahkan sebelum menghantar permohonan keahlian.")
        val result = supabaseClient.submitMembershipApplication(
            accessToken = session.accessToken,
            payload = MembershipSubmitPayload(
                full_name = draft.fullName,
                email = draft.email,
                phone = draft.phone,
                state_name = draft.stateName,
                district_name = draft.districtName,
                branch_name = draft.branchName,
                category_name = draft.categoryName,
                consent_accepted = draft.consentAccepted,
                terms_accepted = draft.termsAccepted,
                idempotency_key = UUID.randomUUID().toString()
            )
        )
        if (result is NetworkResult.Success) {
            dao.clearDraft()
            telemetryManager.logMembershipApplicationSubmitted(draft.categoryName)
            telemetryManager.logRegistrationCompleted("membership_application")
            _memberProfile.update {
                it.copy(
                    fullName = draft.fullName,
                    phone = draft.phone,
                    stateName = draft.stateName,
                    districtName = draft.districtName,
                    branchName = draft.branchName,
                    membershipCategory = draft.categoryName,
                    membershipStatus = MembershipStatus.PENDING
                )
            }
        }
        return result
    }

    suspend fun verifyQrReference(rawQr: String): NetworkResult<String> {
        val ref = rawQr.substringAfter("ref=", rawQr).trim()
        return supabaseClient.verifyMembershipReference(ref)
    }

    suspend fun sendChatMessage(
        conversationId: String,
        text: String,
        replyPreview: String? = null
    ): NetworkResult<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return NetworkResult.Error("Mesej tidak boleh kosong.")
        val clientMsgId = UUID.randomUUID().toString()
        val session = _authSession.value
        val entity = QueuedMessageEntity(
            clientMessageId = clientMsgId,
            conversationId = conversationId,
            senderId = session?.userId ?: "local-user",
            senderName = _memberProfile.value.fullName,
            body = trimmed,
            replyToPreview = replyPreview,
            attachmentType = null,
            syncStatus = MessageSyncStatus.QUEUED.name,
            createdAtEpochMs = System.currentTimeMillis()
        )
        dao.upsertQueuedMessage(entity)

        if (session == null) {
            dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.FAILED.name, 1)
            return NetworkResult.Unauthorized("Mesej disimpan setempat. Sila log masuk untuk menghantar melalui Supabase Realtime.")
        }

        dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.SENDING.name, 0)
        return when (
            val res = supabaseClient.sendMessage(
                accessToken = session.accessToken,
                payload = SendMessagePayload(
                    client_message_id = clientMsgId,
                    conversation_id = conversationId,
                    body = trimmed,
                    reply_to_preview = replyPreview
                )
            )
        ) {
            is NetworkResult.Success -> {
                dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.SENT.name, 0)
                NetworkResult.Success(Unit)
            }
            is NetworkResult.ConfigurationRequired -> {
                dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.QUEUED.name, 1)
                res
            }
            is NetworkResult.Unauthorized -> {
                dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.FAILED.name, 1)
                res
            }
            is NetworkResult.Error -> {
                dao.updateMessageSyncStatus(clientMsgId, MessageSyncStatus.QUEUED.name, 1)
                OfflineSyncWorker.enqueue(context)
                res
            }
        }
    }

    suspend fun retryQueuedMessage(message: ChatMessage) {
        val session = _authSession.value ?: return
        dao.updateMessageSyncStatus(message.clientMessageId, MessageSyncStatus.SENDING.name, 1)
        val res = supabaseClient.sendMessage(
            accessToken = session.accessToken,
            payload = SendMessagePayload(
                client_message_id = message.clientMessageId,
                conversation_id = message.conversationId,
                body = message.body,
                reply_to_preview = message.replyToPreview
            )
        )
        when (res) {
            is NetworkResult.Success -> dao.updateMessageSyncStatus(message.clientMessageId, MessageSyncStatus.SENT.name, 1)
            else -> dao.updateMessageSyncStatus(message.clientMessageId, MessageSyncStatus.FAILED.name, 2)
        }
    }

    suspend fun saveReadingProgress(bookId: String, chapterIndex: Int) {
        dao.saveReadingProgress(
            ReadingProgressEntity(
                bookId = bookId,
                lastChapterIndex = chapterIndex,
                scrollOffsetRatio = 0f,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addBookmark(bookId: String, chapter: BookChapter) {
        dao.insertBookmark(
            ReaderBookmarkEntity(
                id = "${bookId}_${chapter.id}",
                bookId = bookId,
                chapterId = chapter.id,
                chapterTitle = chapter.title,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addReaderNote(bookId: String, chapterId: String, noteText: String) {
        if (noteText.isBlank()) return
        dao.insertNote(
            ReaderNoteEntity(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                chapterId = chapterId,
                noteText = noteText.trim(),
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addToCart(productId: String, productName: String, size: String, unitPriceMyr: Double) {
        val key = "${productId}__$size"
        dao.upsertCartItem(
            CartItemEntity(
                itemKey = key,
                productId = productId,
                productName = productName,
                selectedSize = size,
                unitPriceMyr = unitPriceMyr,
                quantity = 1
            )
        )
        telemetryManager.logProductAddedToCart(productId, size)
    }

    suspend fun removeFromCart(productId: String, size: String) {
        dao.removeCartItem("${productId}__$size")
    }

    suspend fun submitOrder(items: List<CartItem>, shippingAddress: String): NetworkResult<String> {
        if (items.isEmpty()) return NetworkResult.Error("Troli anda kosong.")
        val totalMyr = items.sumOf { it.unitPriceMyr * it.quantity }
        telemetryManager.logCheckoutStarted(items.sumOf { it.quantity }, totalMyr)
        val session = _authSession.value
            ?: return NetworkResult.Unauthorized("Sila log masuk untuk mengesahkan pesanan dan inventori di pelayan.")
        val idempotencyKey = UUID.randomUUID().toString()
        val payload = CreateOrderPayload(
            items = items.map { OrderLinePayload(it.productId, it.selectedSize, it.quantity) },
            shipping_address = shippingAddress.trim(),
            idempotency_key = idempotencyKey
        )
        val res = supabaseClient.createMerchOrder(session.accessToken, payload)
        if (res is NetworkResult.Success) {
            dao.clearCart()
            telemetryManager.logPurchaseCompleted(idempotencyKey.take(12), totalMyr)
        }
        return res
    }

    suspend fun rsvpEvent(eventId: String): NetworkResult<String> {
        val session = _authSession.value
            ?: return NetworkResult.Unauthorized("Sila log masuk untuk mendaftar penyertaan acara secara rasmi.")
        val res = supabaseClient.rsvpEvent(
            accessToken = session.accessToken,
            payload = EventRsvpPayload(event_id = eventId, idempotency_key = UUID.randomUUID().toString())
        )
        if (res is NetworkResult.Success) {
            telemetryManager.logEventRegistration(eventId, "confirmed")
        }
        return res
    }

    fun blockAuthor(authorId: String) {
        _blockedAuthorIds.update { it + authorId }
    }

    suspend fun setLanguage(language: AppLanguage) = prefsStore.setLanguage(language)
    suspend fun setThemeMode(themeMode: ThemeMode) = prefsStore.setThemeMode(themeMode)
    suspend fun setBiometricUnlock(enabled: Boolean) = prefsStore.setBiometricUnlock(enabled)

    suspend fun setHideLockscreenPreview(hide: Boolean) {
        prefsStore.setHideLockscreenPreview(hide)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyCalls(enabled: Boolean) {
        prefsStore.setNotifyCalls(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyMessages(enabled: Boolean) {
        prefsStore.setNotifyMessages(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyMembership(enabled: Boolean) {
        prefsStore.setNotifyMembership(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyAnnouncements(enabled: Boolean) {
        prefsStore.setNotifyAnnouncements(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyEvents(enabled: Boolean) {
        prefsStore.setNotifyEvents(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyOrdersAndPayments(enabled: Boolean) {
        prefsStore.setNotifyOrdersAndPayments(enabled)
        syncPrefsIfLoggedIn()
    }

    suspend fun setNotifyPromotions(enabled: Boolean) {
        prefsStore.setNotifyPromotions(enabled)
        syncPrefsIfLoggedIn()
    }

    private suspend fun syncPrefsIfLoggedIn() {
        val session = _authSession.value ?: return
        val latest = prefsStore.preferences.first()
        supabaseClient.syncNotificationPreferences(session.userId, session.accessToken, latest)
    }

    suspend fun setKitabFontSize(sizeSp: Float) = prefsStore.setKitabFontSize(sizeSp)
    suspend fun setKitabReadingTheme(theme: ReadingTheme) = prefsStore.setKitabReadingTheme(theme)

    suspend fun setAnalyticsConsent(granted: Boolean) {
        prefsStore.setAnalyticsConsent(granted)
        telemetryManager.setAnalyticsConsent(granted)
    }

    fun stopAppStartupTrace() = telemetryManager.stopAppStartupTrace()

    fun logKitabOpened(bookId: String, category: String) {
        val trace = telemetryManager.startTrace("kitab_load_trace", mapOf("book_id" to bookId))
        telemetryManager.logKitabOpened(bookId, category)
        telemetryManager.stopTrace(trace)
    }

    fun logChapterOpened(bookId: String, chapterNumber: Int) {
        telemetryManager.logChapterOpened(bookId, chapterNumber)
    }

    fun logAudiobookStarted(audiobookId: String) {
        val trace = telemetryManager.startTrace("media_load_trace", mapOf("audiobook_id" to audiobookId))
        telemetryManager.logAudiobookStarted(audiobookId)
        telemetryManager.stopTrace(trace)
    }

    fun logProductViewed(productId: String, category: String) {
        val trace = telemetryManager.startTrace("catalog_load_trace", mapOf("product_id" to productId))
        telemetryManager.logProductViewed(productId, category)
        telemetryManager.stopTrace(trace)
    }

    fun logAnnouncementOpened(announcementId: String) {
        telemetryManager.logAnnouncementOpened(announcementId)
    }

    fun logNotificationOpened(category: String) {
        telemetryManager.logNotificationOpened(category)
    }

    suspend fun clearLocalCache() {
        dao.clearCachedCards()
        dao.clearQueuedMessages()
        dao.clearCart()
        dao.clearNotificationHistory()
    }
}
