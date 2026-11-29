package com.example.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface PssgmmRoute {
    // Five Primary Bottom Navigation Destinations
    @Serializable data object Utama : PssgmmRoute
    @Serializable data object Komuniti : PssgmmRoute
    @Serializable data object Pustaka : PssgmmRoute
    @Serializable data object Aktiviti : PssgmmRoute
    @Serializable data object Profil : PssgmmRoute

    // Contextual / Secondary Institutional Destinations
    @Serializable data object Auth : PssgmmRoute
    @Serializable data object MembershipRegistration : PssgmmRoute
    @Serializable data object DigitalMembershipCard : PssgmmRoute
    @Serializable data object QrVerificationScanner : PssgmmRoute
    @Serializable data class KitabReader(val bookId: String) : PssgmmRoute
    @Serializable data class AudiobookPlayer(val audiobookId: String) : PssgmmRoute
    @Serializable data object Conversations : PssgmmRoute
    @Serializable data class ChatThread(val conversationId: String, val title: String) : PssgmmRoute
    @Serializable data class VoiceVideoCall(val peerUserId: String, val peerName: String, val isVideo: Boolean) : PssgmmRoute
    @Serializable data object Notifications : PssgmmRoute
    @Serializable data object Settings : PssgmmRoute
    @Serializable data object InfrastructureDiagnostics : PssgmmRoute
}
