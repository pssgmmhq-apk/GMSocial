package com.example.features.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PssgmmApplication
import com.example.core.common.AppLanguage
import com.example.core.common.BookChapter
import com.example.core.common.CartItem
import com.example.core.common.ChatMessage
import com.example.core.common.ReadingTheme
import com.example.core.common.UserPreferences
import com.example.core.data.PssgmmCatalogData
import com.example.core.database.MembershipDraftEntity
import com.example.core.designsystem.ThemeMode
import com.example.core.network.NetworkResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val otpCode: String = "",
    val isOtpSent: Boolean = false,
    val otpCooldownSeconds: Int = 0,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val isError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PssgmmApplication).container
    val repository = container.repository
    val playbackManager = container.audiobookPlaybackManager
    val webRtcManager = container.webRtcSignalingManager
    val realtimeClient = container.realtimeClient

    val authSession = repository.authSession
    val memberProfile = repository.memberProfile
    val cachedCard = repository.cachedDigitalCard.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val activeDraft = repository.activeMembershipDraft.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val cartItems = repository.cartItems.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val readingProgress = repository.readingProgressMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val preferences = repository.userPreferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())
    val notificationHistory = repository.notificationHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val unreadNotificationCount = repository.unreadNotificationCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val remoteUiConfig = repository.remoteUiConfig
    val blockedAuthorIds = repository.blockedAuthorIds

    private val _authUi = MutableStateFlow(AuthUiState())
    val authUi: StateFlow<AuthUiState> = _authUi.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _bookmarkedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val bookmarkedPostIds: StateFlow<Set<String>> = _bookmarkedPostIds.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _qrVerifyResult = MutableStateFlow<String?>(null)
    val qrVerifyResult: StateFlow<String?> = _qrVerifyResult.asStateFlow()

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            repository.foregroundNotifications.collect { incoming ->
                _actionBanner.value = "${incoming.title}: ${incoming.summary}"
            }
        }
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun showBanner(message: String) {
        _actionBanner.value = message
    }

    fun updateAuthEmail(email: String) {
        _authUi.update { it.copy(email = email, feedbackMessage = null, isError = false) }
    }

    fun updateAuthPassword(password: String) {
        _authUi.update { it.copy(password = password, feedbackMessage = null, isError = false) }
    }

    fun updateAuthOtp(otp: String) {
        _authUi.update { it.copy(otpCode = otp, feedbackMessage = null, isError = false) }
    }

    fun sendOtp() {
        val email = _authUi.value.email.trim()
        if (!email.contains("@") || !email.contains(".")) {
            _authUi.update { it.copy(feedbackMessage = "Sila masukkan alamat e-mel yang sah.", isError = true) }
            return
        }
        if (_authUi.value.otpCooldownSeconds > 0) return

        viewModelScope.launch {
            _authUi.update { it.copy(isBusy = true, feedbackMessage = null) }
            when (val res = repository.requestOtp(email)) {
                is NetworkResult.Success -> {
                    _authUi.update {
                        it.copy(
                            isBusy = false,
                            isOtpSent = true,
                            feedbackMessage = "Kod OTP telah dihantar sekiranya alamat e-mel didaftarkan.",
                            isError = false
                        )
                    }
                    startOtpCooldown()
                }
                is NetworkResult.ConfigurationRequired -> {
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                }
                is NetworkResult.Unauthorized -> {
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                }
                is NetworkResult.Error -> {
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = false) }
                    startOtpCooldown()
                }
            }
        }
    }

    fun verifyOtp() {
        val email = _authUi.value.email.trim()
        val code = _authUi.value.otpCode.trim()
        if (code.length < 6) {
            _authUi.update { it.copy(feedbackMessage = "Sila lengkapkan 6 digit kod OTP.", isError = true) }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isBusy = true, feedbackMessage = null) }
            when (val res = repository.verifyOtp(email, code)) {
                is NetworkResult.Success -> {
                    _authUi.update {
                        it.copy(
                            isBusy = false,
                            otpCode = "",
                            feedbackMessage = "Log masuk berjaya disahkan.",
                            isError = false
                        )
                    }
                }
                is NetworkResult.ConfigurationRequired ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                is NetworkResult.Unauthorized ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                is NetworkResult.Error ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
            }
        }
    }

    fun signInWithPassword() {
        val email = _authUi.value.email.trim()
        val password = _authUi.value.password
        if (email.isBlank() || password.length < 6) {
            _authUi.update {
                it.copy(feedbackMessage = "Sila masukkan e-mel dan kata laluan minimum 6 aksara.", isError = true)
            }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isBusy = true, feedbackMessage = null) }
            when (val res = repository.signInWithPassword(email, password)) {
                is NetworkResult.Success -> {
                    _authUi.update {
                        it.copy(isBusy = false, password = "", feedbackMessage = "Log masuk berjaya.", isError = false)
                    }
                }
                is NetworkResult.ConfigurationRequired ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                is NetworkResult.Unauthorized ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
                is NetworkResult.Error ->
                    _authUi.update { it.copy(isBusy = false, feedbackMessage = res.message, isError = true) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _actionBanner.value = "Sesi anda telah ditamatkan, token peranti dinyahaktif, dan cache peribadi dibersihkan."
        }
    }

    private fun startOtpCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _authUi.update { it.copy(otpCooldownSeconds = sec) }
                if (sec > 0) delay(1000L)
            }
        }
    }

    fun saveMembershipDraft(draft: MembershipDraftEntity) {
        viewModelScope.launch {
            repository.saveMembershipDraft(draft)
            _actionBanner.value = "Draf permohonan keahlian disimpan secara tempatan."
        }
    }

    fun submitMembershipApplication(draft: MembershipDraftEntity) {
        viewModelScope.launch {
            when (val res = repository.submitMembershipApplication(draft)) {
                is NetworkResult.Success ->
                    _actionBanner.value = "Permohonan keahlian berjaya dihantar untuk semakan sekretariat."
                is NetworkResult.ConfigurationRequired ->
                    _actionBanner.value = res.message
                is NetworkResult.Unauthorized ->
                    _actionBanner.value = res.message
                is NetworkResult.Error ->
                    _actionBanner.value = res.message
            }
        }
    }

    fun verifyScannedQr(rawQr: String) {
        viewModelScope.launch {
            _qrVerifyResult.value = "Menyemak rujukan kriptografi..."
            when (val res = repository.verifyQrReference(rawQr)) {
                is NetworkResult.Success -> _qrVerifyResult.value = "Disahkan: ${res.data}"
                is NetworkResult.ConfigurationRequired -> _qrVerifyResult.value = res.message
                is NetworkResult.Unauthorized -> _qrVerifyResult.value = res.message
                is NetworkResult.Error -> _qrVerifyResult.value = res.message
            }
        }
    }

    fun clearQrResult() {
        _qrVerifyResult.value = null
    }

    fun togglePostLike(postId: String) {
        _likedPostIds.update { set -> if (postId in set) set - postId else set + postId }
    }

    fun togglePostBookmark(postId: String) {
        _bookmarkedPostIds.update { set -> if (postId in set) set - postId else set + postId }
    }

    fun blockAuthor(authorId: String) {
        repository.blockAuthor(authorId)
        _actionBanner.value = "Pengguna telah disekat daripada suapan anda."
    }

    fun sendChatMessage(conversationId: String, text: String, replyPreview: String? = null) {
        viewModelScope.launch {
            val res = repository.sendChatMessage(conversationId, text, replyPreview)
            if (res is NetworkResult.ConfigurationRequired || res is NetworkResult.Unauthorized) {
                _actionBanner.value = when (res) {
                    is NetworkResult.ConfigurationRequired -> res.message
                    is NetworkResult.Unauthorized -> res.message
                    else -> ""
                }
            }
        }
    }

    fun retryChatMessage(message: ChatMessage) {
        viewModelScope.launch { repository.retryQueuedMessage(message) }
    }

    fun saveReadingProgress(bookId: String, chapterIndex: Int) {
        viewModelScope.launch { repository.saveReadingProgress(bookId, chapterIndex) }
    }

    fun addBookmark(bookId: String, chapter: BookChapter) {
        viewModelScope.launch {
            repository.addBookmark(bookId, chapter)
            _actionBanner.value = "Penanda buku disimpan: ${chapter.title}"
        }
    }

    fun addReaderNote(bookId: String, chapterId: String, text: String) {
        viewModelScope.launch {
            repository.addReaderNote(bookId, chapterId, text)
            _actionBanner.value = "Nota peribadi kitab berjaya disimpan."
        }
    }

    fun playAudiobook(audiobookId: String, trackIndex: Int = 0) {
        val audiobook = PssgmmCatalogData.sampleAudiobooks.firstOrNull { it.id == audiobookId } ?: return
        val tracks = PssgmmCatalogData.sampleTracks.filter { it.audiobookId == audiobookId }
        val track = tracks.getOrNull(trackIndex) ?: return
        repository.logAudiobookStarted(audiobookId)
        playbackManager.playTrack(audiobook, track)
    }

    fun onAppFirstFrameRendered() {
        repository.stopAppStartupTrace()
    }

    fun onKitabOpened(bookId: String) {
        val cat = PssgmmCatalogData.sampleBooks.firstOrNull { it.id == bookId }?.category ?: "Kitab"
        repository.logKitabOpened(bookId, cat)
    }

    fun onChapterOpened(bookId: String, chapterNumber: Int) {
        repository.logChapterOpened(bookId, chapterNumber)
    }

    fun onProductViewed(productId: String, category: String) {
        repository.logProductViewed(productId, category)
    }

    fun onAnnouncementOpened(announcementId: String) {
        repository.logAnnouncementOpened(announcementId)
    }

    fun onNotificationOpened(category: String) {
        repository.logNotificationOpened(category)
    }

    fun rsvpEvent(eventId: String) {
        viewModelScope.launch {
            when (val res = repository.rsvpEvent(eventId)) {
                is NetworkResult.Success -> _actionBanner.value = "Pendaftaran acara disahkan oleh pelayan."
                is NetworkResult.ConfigurationRequired -> _actionBanner.value = res.message
                is NetworkResult.Unauthorized -> _actionBanner.value = res.message
                is NetworkResult.Error -> _actionBanner.value = res.message
            }
        }
    }

    fun addToCart(productId: String, name: String, size: String, priceMyr: Double) {
        viewModelScope.launch {
            repository.addToCart(productId, name, size, priceMyr)
            _actionBanner.value = "Ditambah ke troli: $name ($size)"
        }
    }

    fun removeFromCart(productId: String, size: String) {
        viewModelScope.launch { repository.removeFromCart(productId, size) }
    }

    fun submitOrder(items: List<CartItem>, shippingAddress: String) {
        viewModelScope.launch {
            when (val res = repository.submitOrder(items, shippingAddress)) {
                is NetworkResult.Success -> _actionBanner.value = "Pesanan rasmi berjaya direkodkan. Sila ikut arahan pembayaran."
                is NetworkResult.ConfigurationRequired -> _actionBanner.value = res.message
                is NetworkResult.Unauthorized -> _actionBanner.value = res.message
                is NetworkResult.Error -> _actionBanner.value = res.message
            }
        }
    }

    fun startWebRtcCall(peerUserId: String, peerName: String, isVideo: Boolean) {
        viewModelScope.launch {
            webRtcManager.startCall(
                peerUserId = peerUserId,
                peerName = peerName,
                isVideo = isVideo,
                accessToken = authSession.value?.accessToken
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun syncFcmTokenNow() {
        repository.syncFcmDeviceTokenNow()
        _actionBanner.value = "Penyelarasan token peranti FCM dicetuskan."
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(lang) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setBiometricUnlock(enabled: Boolean) {
        viewModelScope.launch { repository.setBiometricUnlock(enabled) }
    }

    fun setHideLockscreenPreview(hide: Boolean) {
        viewModelScope.launch { repository.setHideLockscreenPreview(hide) }
    }

    fun setNotifyCalls(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyCalls(enabled) }
    }

    fun setNotifyMessages(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyMessages(enabled) }
    }

    fun setNotifyMembership(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyMembership(enabled) }
    }

    fun setNotifyAnnouncements(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyAnnouncements(enabled) }
    }

    fun setNotifyEvents(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyEvents(enabled) }
    }

    fun setNotifyOrdersAndPayments(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyOrdersAndPayments(enabled) }
    }

    fun setNotifyPromotions(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyPromotions(enabled) }
    }

    fun setKitabFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.setKitabFontSize(sizeSp) }
    }

    fun setKitabTheme(theme: ReadingTheme) {
        viewModelScope.launch { repository.setKitabReadingTheme(theme) }
    }

    fun setAnalyticsConsent(granted: Boolean) {
        viewModelScope.launch { repository.setAnalyticsConsent(granted) }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            repository.clearLocalCache()
            _actionBanner.value = "Cache tempatan berjaya dikosongkan."
        }
    }
}
