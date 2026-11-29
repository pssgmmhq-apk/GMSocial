package com.example.core.media

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.core.common.AudiobookItem
import com.example.core.common.AudiobookTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudiobookPlayerState(
    val activeAudiobook: AudiobookItem? = null,
    val activeTrack: AudiobookTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMinutes: Int? = null,
    val errorMessage: String? = null
)

class AudiobookPlaybackManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AudiobookPlayerState())
    val state: StateFlow<AudiobookPlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null

    fun connectIfNeeded() {
        if (controller != null) return
        val sessionToken = SessionToken(context, ComponentName(context, AudiobookPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _state.update { it.copy(isPlaying = isPlaying, errorMessage = null) }
                            if (isPlaying) startTicker() else stopTicker()
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            _state.update {
                                it.copy(
                                    isBuffering = playbackState == Player.STATE_BUFFERING,
                                    durationMs = mc.duration.coerceAtLeast(0L)
                                )
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            _state.update {
                                it.copy(
                                    isPlaying = false,
                                    isBuffering = false,
                                    errorMessage = "Strim audio tidak tersedia apabila luar talian atau URL storan peribadi belum dikonfigurasi."
                                )
                            }
                        }
                    })
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playTrack(audiobook: AudiobookItem, track: AudiobookTrack) {
        connectIfNeeded()
        _state.update {
            it.copy(
                activeAudiobook = audiobook,
                activeTrack = track,
                positionMs = 0L,
                durationMs = track.durationSeconds * 1000L,
                errorMessage = null
            )
        }
        val mc = controller ?: run {
            _state.update {
                it.copy(
                    errorMessage = "Perkhidmatan Media3 sedang dimulakan. Sila tekan Main sebentar lagi."
                )
            }
            return
        }
        if (track.streamUrl.isBlank()) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = "URL audio yang ditandatangani (Supabase Storage) diperlukan untuk main balik strim."
                )
            }
            return
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(audiobook.narrator)
            .setAlbumTitle(audiobook.title)
            .build()
        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.streamUrl)
            .setMediaMetadata(metadata)
            .build()
        mc.setMediaItem(mediaItem)
        mc.setPlaybackSpeed(_state.value.playbackSpeed)
        mc.prepare()
        mc.play()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.mediaItemCount > 0) mc.play()
        }
    }

    fun seekForward30s() {
        val mc = controller ?: return
        val target = (mc.currentPosition + 30_000L).coerceAtMost(mc.duration.coerceAtLeast(0L))
        mc.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun seekBack15s() {
        val mc = controller ?: return
        val target = (mc.currentPosition - 15_000L).coerceAtLeast(0L)
        mc.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _state.update { it.copy(positionMs = positionMs) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            _state.update { it.copy(sleepTimerRemainingMinutes = null) }
            return
        }
        _state.update { it.copy(sleepTimerRemainingMinutes = minutes) }
        sleepJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingMinutes = if (remaining > 0) remaining else null) }
            }
            controller?.pause()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = mc.duration.coerceAtLeast(it.durationMs)
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
    }
}
