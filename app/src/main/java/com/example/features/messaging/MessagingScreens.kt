package com.example.features.messaging

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.ChatMessage
import com.example.core.common.ConversationSummary
import com.example.core.common.MessageSyncStatus
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.PssgmmColors
import com.example.core.network.RealtimeConnectionState
import com.example.core.rtc.ActiveCallState
import com.example.core.rtc.CallStage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    realtimeState: RealtimeConnectionState,
    onOpenThread: (ConversationSummary) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    var search by remember { mutableStateOf("") }
    val conversations = PssgmmCatalogData.sampleConversations.filter {
        search.isBlank() || it.title.contains(search, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mesej Peribadi & Kumpulan") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("conversations_back_button")) {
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (realtimeState == RealtimeConnectionState.CONNECTED) ext.successContainer else ext.warningContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (realtimeState) {
                        RealtimeConnectionState.CONNECTED -> "Saluran Peribadi Supabase Realtime Aktif"
                        RealtimeConnectionState.CONNECTING -> "Menyambung ke Supabase Realtime..."
                        RealtimeConnectionState.DISCONNECTED -> "Mod Cache Tempatan — Mesej keluar akan digilirkan"
                        RealtimeConnectionState.UNCONFIGURED -> "Mod Cache Tempatan — Konfigurasikan Supabase Environment A untuk penghantaran masa nyata"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Cari perbualan...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenThread(conv) }
                            .testTag("conversation_row_${conv.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conv.title.take(1),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = conv.lastTimestamp,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = conv.lastMessagePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (conv.isPinned) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = "Disematkan",
                                            modifier = Modifier.size(14.dp),
                                            tint = ext.heritageBronze
                                        )
                                    }
                                    if (conv.unreadCount > 0) {
                                        Badge { Text("${conv.unreadCount}") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    conversationId: String,
    title: String,
    messages: List<ChatMessage>,
    onSendMessage: (String, String?) -> Unit,
    onRetryMessage: (ChatMessage) -> Unit,
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    var draftText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSendMessage("[Lampiran Imej Dipilih]", replyTarget?.body)
            replyTarget = null
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSendMessage("[Nota Suara — memerlukan muat naik Supabase Storage yang disahkan]", null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = onStartAudioCall, modifier = Modifier.testTag("chat_audio_call_button")) {
                        Icon(Icons.Outlined.Call, contentDescription = "Panggilan Suara WebRTC")
                    }
                    IconButton(onClick = onStartVideoCall, modifier = Modifier.testTag("chat_video_call_button")) {
                        Icon(Icons.Outlined.Videocam, contentDescription = "Panggilan Video WebRTC")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.clientMessageId }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isFromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = if (msg.isFromMe) null else BorderStroke(1.dp, ext.border),
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .clickable { replyTarget = msg }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!msg.isFromMe) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.heritageBronze,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!msg.replyToPreview.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = "Balas: ${msg.replyToPreview}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromMe) PssgmmColors.CorporateWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = msg.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.isFromMe) PssgmmColors.MutedSage else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (msg.isFromMe) {
                                        val syncLabel = when (msg.syncStatus) {
                                            MessageSyncStatus.QUEUED -> "Digilirkan"
                                            MessageSyncStatus.SENDING -> "Menghantar..."
                                            MessageSyncStatus.SENT -> "Dihantar"
                                            MessageSyncStatus.DELIVERED -> "Diterima"
                                            MessageSyncStatus.READ -> "Dibaca"
                                            MessageSyncStatus.FAILED -> "Gagal (Ketuk Cuba Semula)"
                                        }
                                        Text(
                                            text = syncLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (msg.syncStatus == MessageSyncStatus.FAILED) {
                                                PssgmmColors.HeritageBronzeContainer
                                            } else {
                                                PssgmmColors.MutedSage
                                            }
                                        )
                                        if (msg.syncStatus == MessageSyncStatus.FAILED) {
                                            IconButton(
                                                onClick = { onRetryMessage(msg) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Refresh,
                                                    contentDescription = "Cuba Semula",
                                                    tint = PssgmmColors.CorporateWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            replyTarget?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Membalas: ${target.body}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Tutup",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { replyTarget = null }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = "Lampir Gambar")
                }
                IconButton(
                    onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Nota Suara")
                }
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Tulis mesej...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                FilledIconButton(
                    onClick = {
                        onSendMessage(draftText, replyTarget?.body)
                        draftText = ""
                        replyTarget = null
                    },
                    enabled = draftText.isNotBlank(),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Hantar Mesej")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceVideoCallScreen(
    callState: ActiveCallState,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onEndCall: () -> Unit
) {
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    Scaffold(
        containerColor = PssgmmColors.DeepHeritageGreen,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (callState.isVideoCall) "Panggilan Video WebRTC" else "Panggilan Suara WebRTC",
                        color = PssgmmColors.CorporateWhite
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onEndCall) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Tamat",
                            tint = PssgmmColors.CorporateWhite
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(PssgmmColors.InstitutionalForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = callState.peerName.take(1).ifBlank { "P" },
                        style = MaterialTheme.typography.displaySmall,
                        color = PssgmmColors.HeritageBronze
                    )
                }
                Text(
                    text = callState.peerName.ifBlank { "Panggilan Ahli PSSGMM" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = PssgmmColors.CorporateWhite
                )
                Text(
                    text = when (callState.stage) {
                        CallStage.PREPARING_TURN -> "Menyediakan Kelayakan TURN Sementara..."
                        CallStage.RINGING_OUTGOING -> "Memanggil Melalui Isyarat Realtime..."
                        CallStage.CONNECTED_ENCRYPTED -> "Sambungan Disulitkan (SRTP/DTLS)"
                        CallStage.INFRASTRUCTURE_UNAVAILABLE -> "Infrastruktur WebRTC / Isyarat Diperlukan"
                        CallStage.ENDED -> "Panggilan Ditamatkan"
                        CallStage.IDLE -> "Sedia"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = PssgmmColors.HeritageBronze
                )
                Surface(
                    color = if (callState.relayAvailable) {
                        PssgmmColors.InstitutionalForestGreen
                    } else {
                        PssgmmColors.HeritageBronze.copy(alpha = 0.22f)
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("call_ice_mode_badge")
                ) {
                    Text(
                        text = callState.iceModeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (callState.relayAvailable) PssgmmColors.MutedSage else PssgmmColors.HeritageBronzeContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    color = PssgmmColors.InstitutionalForestGreen,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = callState.statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = PssgmmColors.MutedSage,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        audioLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
                        onToggleMic()
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = PssgmmColors.InstitutionalForestGreen,
                        contentColor = PssgmmColors.CorporateWhite
                    ),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        if (callState.isMicMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = "Bisu Mikrofon"
                    )
                }

                IconButton(
                    onClick = onToggleSpeaker,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = PssgmmColors.InstitutionalForestGreen,
                        contentColor = PssgmmColors.CorporateWhite
                    ),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Pembesar Suara")
                }

                if (callState.isVideoCall) {
                    IconButton(
                        onClick = onToggleCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = PssgmmColors.InstitutionalForestGreen,
                            contentColor = PssgmmColors.CorporateWhite
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            if (callState.isCameraEnabled) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                            contentDescription = "Kamera"
                        )
                    }
                }

                FilledIconButton(
                    onClick = onEndCall,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = PssgmmColors.Error,
                        contentColor = PssgmmColors.CorporateWhite
                    ),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("call_end_button")
                ) {
                    Icon(Icons.Outlined.CallEnd, contentDescription = "Tamatkan Panggilan")
                }
            }
        }
    }
}
