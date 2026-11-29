package com.example.core.rtc

import com.example.core.common.AppConfig
import com.example.core.network.IceServerDescriptor
import com.example.core.network.RealtimeConnectionState
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseRealtimeClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

enum class CallStage {
    IDLE,
    PREPARING_TURN,
    RINGING_OUTGOING,
    CONNECTED_ENCRYPTED,
    ENDED,
    INFRASTRUCTURE_UNAVAILABLE
}

data class ActiveCallState(
    val stage: CallStage = CallStage.IDLE,
    val peerName: String = "",
    val isVideoCall: Boolean = false,
    val isMicMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isCameraEnabled: Boolean = false,
    val relayAvailable: Boolean = false,
    val iceModeLabel: String = "Belum dimulakan",
    val iceServers: List<IceServerDescriptor> = emptyList(),
    val durationSeconds: Int = 0,
    val statusDetail: String = ""
)

/**
 * Coordinates 1-to-1 WebRTC signaling via private Supabase Realtime channels and temporary
 * Cloudflare TURN credentials fetched from the `turn-credentials` Edge Function.
 * When Cloudflare TURN is unconfigured during development, falls back gracefully to STUN-only P2P
 * discovery and explicitly reports relay unavailability without simulating fake connected calls.
 */
class WebRtcSignalingManager(
    private val supabaseClient: SupabaseClient,
    private val realtimeClient: SupabaseRealtimeClient
) {
    private val _callState = MutableStateFlow(ActiveCallState())
    val callState: StateFlow<ActiveCallState> = _callState.asStateFlow()
    private var activeTopic: String? = null

    suspend fun startCall(
        peerUserId: String,
        peerName: String,
        isVideo: Boolean,
        accessToken: String?
    ) {
        _callState.value = ActiveCallState(
            stage = CallStage.PREPARING_TURN,
            peerName = peerName,
            isVideoCall = isVideo,
            isCameraEnabled = isVideo,
            iceModeLabel = "Memeriksa ICE/TURN...",
            statusDetail = "Mendapatkan kelayakan TURN Cloudflare sementara & saluran isyarat Supabase Realtime..."
        )

        if (accessToken.isNullOrBlank() || !AppConfig.getEnvironmentStatus().isSupabaseConfigured) {
            _callState.update {
                it.copy(
                    stage = CallStage.INFRASTRUCTURE_UNAVAILABLE,
                    relayAvailable = false,
                    iceModeLabel = "Tiada Sesi Supabase",
                    statusDetail = "Panggilan WebRTC memerlukan sesi Supabase Persekitaran A yang disahkan untuk isyarat SDP/ICE. Tiada panggilan palsu dijalankan."
                )
            }
            return
        }

        val turnResponse = supabaseClient.fetchTurnCredentials(accessToken)
        if (turnResponse.mode == "unauthorized") {
            _callState.update {
                it.copy(
                    stage = CallStage.INFRASTRUCTURE_UNAVAILABLE,
                    relayAvailable = false,
                    iceModeLabel = "Sesi Ditolak",
                    statusDetail = turnResponse.detail
                )
            }
            return
        }

        val topic = "realtime:call:$peerUserId"
        activeTopic = topic

        if (realtimeClient.connectionState.value != RealtimeConnectionState.CONNECTED) {
            _callState.update {
                it.copy(
                    stage = CallStage.INFRASTRUCTURE_UNAVAILABLE,
                    relayAvailable = turnResponse.relayAvailable,
                    iceServers = turnResponse.iceServers,
                    iceModeLabel = if (turnResponse.relayAvailable) {
                        "TURN Cloudflare Sedia (Isyarat Terputus)"
                    } else {
                        "STUN Sahaja (Geganti TURN Tidak Tersedia)"
                    },
                    statusDetail = "Saluran Supabase Realtime belum bersambung untuk pertukaran SDP/ICE. ${turnResponse.detail}"
                )
            }
            return
        }

        realtimeClient.joinPrivateChannel(topic, accessToken)
        realtimeClient.sendCallSignal(
            callTopic = topic,
            signalType = "webrtc_offer",
            data = JSONObject().apply {
                put("peer_user_id", peerUserId)
                put("video", isVideo)
                put("relay_available", turnResponse.relayAvailable)
                put("ice_mode", turnResponse.mode)
            }
        )

        val relayNotice = if (turnResponse.relayAvailable) {
            "Isyarat WebRTC dihantar bersama kelayakan geganti TURN Cloudflare (DTLS/SRTP)."
        } else {
            "Isyarat WebRTC dihantar dalam mod STUN langsung sahaja. Sambungan geganti TURN Cloudflare tidak tersedia — panggilan di belakang NAT simetri atau tembok api ketat mungkin gagal."
        }

        _callState.update {
            it.copy(
                stage = CallStage.RINGING_OUTGOING,
                relayAvailable = turnResponse.relayAvailable,
                iceServers = turnResponse.iceServers,
                iceModeLabel = if (turnResponse.relayAvailable) {
                    "Cloudflare TURN + STUN"
                } else {
                    "Mod STUN Sahaja (Geganti TURN Tidak Tersedia)"
                },
                statusDetail = relayNotice
            )
        }
    }

    fun sendIceCandidate(candidateJson: JSONObject) {
        val topic = activeTopic ?: return
        realtimeClient.sendCallSignal(topic, "ice_candidate", candidateJson)
    }

    fun toggleMic() {
        _callState.update { it.copy(isMicMuted = !it.isMicMuted) }
    }

    fun toggleSpeaker() {
        _callState.update { it.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun toggleCamera() {
        _callState.update { it.copy(isCameraEnabled = !it.isCameraEnabled) }
    }

    fun endCall() {
        activeTopic?.let { topic ->
            realtimeClient.sendCallSignal(
                callTopic = topic,
                signalType = "call_hangup",
                data = JSONObject().apply { put("reason", "ended_by_local") }
            )
        }
        activeTopic = null
        _callState.value = ActiveCallState(stage = CallStage.ENDED, statusDetail = "Panggilan ditamatkan.")
    }
}
