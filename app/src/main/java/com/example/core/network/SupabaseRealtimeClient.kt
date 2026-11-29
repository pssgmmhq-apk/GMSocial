package com.example.core.network

import com.example.core.common.AppConfig
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

enum class RealtimeConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNCONFIGURED
}

data class RealtimeBroadcastEvent(
    val topic: String,
    val event: String,
    val payloadJson: String
)

/**
 * Private-channel Supabase Realtime Phoenix WebSocket client.
 * Handles messaging broadcasts, presence state/diffs, and WebRTC signaling (SDP/ICE).
 */
class SupabaseRealtimeClient(private val okHttpClient: OkHttpClient) {
    private val _connectionState = MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
    val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    private val _onlineMemberIds = MutableStateFlow<Set<String>>(emptySet())
    val onlineMemberIds: StateFlow<Set<String>> = _onlineMemberIds.asStateFlow()

    private val _events = MutableSharedFlow<RealtimeBroadcastEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeBroadcastEvent> = _events.asSharedFlow()

    private val refCounter = AtomicInteger(1)
    private var webSocket: WebSocket? = null
    private var lastTypingSentMs = 0L

    fun connect(accessToken: String) {
        val status = AppConfig.getEnvironmentStatus()
        if (!status.isSupabaseConfigured) {
            _connectionState.value = RealtimeConnectionState.UNCONFIGURED
            return
        }
        disconnect()
        _connectionState.value = RealtimeConnectionState.CONNECTING
        val wsUrl = AppConfig.supabaseUrl
            .replaceFirst("https://", "wss://") +
            "/realtime/v1/websocket?apikey=${AppConfig.supabaseAnonKey}&vsn=1.0.0"

        val request = Request.Builder()
            .url(wsUrl)
            .addHeader("Authorization", "Bearer $accessToken")
            .build()

        webSocket = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _connectionState.value = RealtimeConnectionState.CONNECTED
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching {
                        val obj = JSONObject(text)
                        val topic = obj.optString("topic")
                        val event = obj.optString("event")
                        val payloadObj = obj.optJSONObject("payload") ?: JSONObject()
                        handlePresenceEvent(event, payloadObj)
                        _events.tryEmit(RealtimeBroadcastEvent(topic, event, payloadObj.toString()))
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    _connectionState.value = RealtimeConnectionState.DISCONNECTED
                    _onlineMemberIds.value = emptySet()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _connectionState.value = RealtimeConnectionState.DISCONNECTED
                    _onlineMemberIds.value = emptySet()
                }
            }
        )
    }

    private fun handlePresenceEvent(event: String, payload: JSONObject) {
        when (event) {
            "presence_state" -> {
                val keys = mutableSetOf<String>()
                payload.keys().forEachRemaining { keys.add(it) }
                _onlineMemberIds.value = keys
            }
            "presence_diff" -> {
                val joins = payload.optJSONObject("joins")
                val leaves = payload.optJSONObject("leaves")
                _onlineMemberIds.update { current ->
                    val next = current.toMutableSet()
                    joins?.keys()?.forEachRemaining { next.add(it) }
                    leaves?.keys()?.forEachRemaining { next.remove(it) }
                    next
                }
            }
        }
    }

    fun joinPrivateChannel(
        topic: String,
        accessToken: String,
        presenceKey: String? = null
    ): Boolean {
        val ws = webSocket ?: return false
        val configObj = JSONObject().apply {
            put("private", true)
            if (!presenceKey.isNullOrBlank()) {
                put("presence", JSONObject().apply { put("key", presenceKey) })
            }
        }
        val frame = JSONObject().apply {
            put("topic", topic)
            put("event", "phx_join")
            put(
                "payload",
                JSONObject().apply {
                    put("config", configObj)
                    put("access_token", accessToken)
                }
            )
            put("ref", refCounter.getAndIncrement().toString())
        }
        return ws.send(frame.toString())
    }

    fun trackPresence(topic: String, userId: String, statusLabel: String = "online"): Boolean {
        val ws = webSocket ?: return false
        val frame = JSONObject().apply {
            put("topic", topic)
            put("event", "presence")
            put(
                "payload",
                JSONObject().apply {
                    put("type", "presence")
                    put("event", "track")
                    put(
                        "payload",
                        JSONObject().apply {
                            put("user_id", userId)
                            put("status", statusLabel)
                            put("online_at", System.currentTimeMillis() / 1000L)
                        }
                    )
                }
            )
            put("ref", refCounter.getAndIncrement().toString())
        }
        return ws.send(frame.toString())
    }

    fun sendTypingThrottled(conversationTopic: String, userId: String): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastTypingSentMs < 2000L) return false
        lastTypingSentMs = now
        val ws = webSocket ?: return false
        val frame = JSONObject().apply {
            put("topic", conversationTopic)
            put("event", "broadcast")
            put(
                "payload",
                JSONObject().apply {
                    put("type", "broadcast")
                    put("event", "typing")
                    put("payload", JSONObject().apply { put("user_id", userId) })
                }
            )
            put("ref", refCounter.getAndIncrement().toString())
        }
        return ws.send(frame.toString())
    }

    fun sendCallSignal(callTopic: String, signalType: String, data: JSONObject): Boolean {
        val ws = webSocket ?: return false
        val frame = JSONObject().apply {
            put("topic", callTopic)
            put("event", "broadcast")
            put(
                "payload",
                JSONObject().apply {
                    put("type", "broadcast")
                    put("event", signalType)
                    put("payload", data)
                }
            )
            put("ref", refCounter.getAndIncrement().toString())
        }
        return ws.send(frame.toString())
    }

    fun disconnect() {
        webSocket?.close(1000, "Session closed")
        webSocket = null
        _onlineMemberIds.value = emptySet()
        _connectionState.value = RealtimeConnectionState.DISCONNECTED
    }
}
