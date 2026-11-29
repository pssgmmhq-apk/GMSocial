package com.example.features.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.media.AudiobookPlayerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookPlayerScreen(
    audiobookId: String,
    playerState: AudiobookPlayerState,
    onPlayTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBack15s: () -> Unit,
    onSeekForward30s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimerSelect: (Int?) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    val audiobook = remember(audiobookId) {
        PssgmmCatalogData.sampleAudiobooks.firstOrNull { it.id == audiobookId }
            ?: PssgmmCatalogData.sampleAudiobooks.first()
    }
    val tracks = remember(audiobook.id) {
        PssgmmCatalogData.sampleTracks.filter { it.audiobookId == audiobook.id }
    }
    val activeTrack = playerState.activeTrack ?: tracks.firstOrNull()
    val durationMs = playerState.durationMs.coerceAtLeast((activeTrack?.durationSeconds ?: 1) * 1000L)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pemain Buku Audio (Media3)") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("audio_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Outlined.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(audiobook.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${audiobook.narrator} • ${audiobook.category}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = activeTrack?.title ?: "",
                        style = MaterialTheme.typography.titleSmall,
                        color = ext.heritageBronze
                    )

                    Slider(
                        value = playerState.positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..durationMs.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(playerState.positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onSeekBack15s, modifier = Modifier.testTag("audio_rewind_button")) {
                            Icon(Icons.Outlined.Replay10, contentDescription = "Undur 15 saat")
                        }
                        FilledIconButton(
                            onClick = {
                                if (playerState.activeTrack == null) onPlayTrack(0) else onTogglePlayPause()
                            },
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("audio_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = "Main / Jeda",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = onSeekForward30s, modifier = Modifier.testTag("audio_forward_button")) {
                            Icon(Icons.Outlined.Forward30, contentDescription = "Maju 30 saat")
                        }
                    }

                    // Speed Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            FilterChip(
                                selected = playerState.playbackSpeed == speed,
                                onClick = { onSpeedChange(speed) },
                                label = { Text("${speed}x") }
                            )
                        }
                    }

                    // Sleep Timer Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Bedtime, contentDescription = "Pemasa Tidur", modifier = Modifier.size(18.dp))
                        listOf(15, 30, null).forEach { mins ->
                            FilterChip(
                                selected = playerState.sleepTimerRemainingMinutes == mins,
                                onClick = { onSleepTimerSelect(mins) },
                                label = { Text(if (mins == null) "Tiada Pemasa" else "${mins}m") }
                            )
                        }
                    }

                    if (!playerState.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = ext.warningContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = playerState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.warning,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Text("Senarai Bab Audio", style = MaterialTheme.typography.titleMedium)
            tracks.forEachIndexed { idx, track ->
                val isSelected = activeTrack?.id == track.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(idx) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${track.trackNumber}. ${track.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${track.durationSeconds / 60}m",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}
