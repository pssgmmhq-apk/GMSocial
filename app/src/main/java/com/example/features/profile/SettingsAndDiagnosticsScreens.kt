package com.example.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.AppLanguage
import com.example.core.common.AppNotification
import com.example.core.common.EnvironmentStatus
import com.example.core.common.UserPreferences
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.ThemeMode
import com.example.core.firebase.ValidatedRemoteUiConfig
import com.example.core.network.FirebaseInfraStatus
import com.example.core.security.DeviceRiskSignal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onMarkAllRead: () -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    var selectedFilter by remember { mutableStateOf("Semua") }
    val filters = listOf("Semua", "Belum Dibaca", "Panggilan", "Mesej", "Keahlian", "Pengumuman", "Acara", "Pesanan")

    val filtered = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            "Semua" -> notifications
            "Belum Dibaca" -> notifications.filter { !it.isRead }
            "Panggilan" -> notifications.filter { it.category.contains("Panggilan", ignoreCase = true) }
            "Mesej" -> notifications.filter { it.category.contains("Mesej", ignoreCase = true) }
            "Keahlian" -> notifications.filter { it.category.contains("Keahlian", ignoreCase = true) || it.category.contains("Pembaharuan", ignoreCase = true) }
            "Pengumuman" -> notifications.filter {
                it.category.contains("Pengumuman", ignoreCase = true) ||
                    it.category.contains("Komuniti", ignoreCase = true) ||
                    it.category.contains("Kitab", ignoreCase = true) ||
                    it.category.contains("Audio", ignoreCase = true)
            }
            "Acara" -> notifications.filter { it.category.contains("Acara", ignoreCase = true) || it.category.contains("Aktiviti", ignoreCase = true) }
            "Pesanan" -> notifications.filter {
                it.category.contains("Pesanan", ignoreCase = true) ||
                    it.category.contains("Bayaran", ignoreCase = true) ||
                    it.category.contains("Penghantaran", ignoreCase = true) ||
                    it.category.contains("Promosi", ignoreCase = true)
            }
            else -> notifications
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pusat Notifikasi") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (notifications.any { !it.isRead }) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("notifications_mark_all_read")
                        ) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Baca Semua")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasNotificationPermission) {
                item {
                    Surface(
                        color = ext.warningContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = ext.warning)
                                Text(
                                    text = "Kebenaran Notifikasi Android Belum Diberikan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.warning
                                )
                            }
                            Text(
                                text = "Benarkan notifikasi sistem supaya amaran panggilan masuk, status keahlian dan hebahan rasmi dapat dipaparkan serta-merta.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            PssgmmOutlinedButton(
                                text = "Benarkan Notifikasi",
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_notification_permission_button")
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Tiada Rekod Notifikasi",
                        description = "Semua sejarah penghantaran notifikasi FCM dan pemberitahuan tempatan bagi kategori ini akan dipaparkan di sini."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNotificationClick(item) }
                            .testTag("notification_item_${item.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isRead) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.isRead) ext.border else ext.heritageBronze
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (item.isRead) MaterialTheme.colorScheme.onSurfaceVariant else ext.heritageBronze
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${item.category} • ${item.createdAt}" + if (!item.isRead) " • BAHARU" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.heritageBronze
                                )
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
fun SettingsScreen(
    preferences: UserPreferences,
    isBiometricHardwareAvailable: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onHideLockscreenPreviewChange: (Boolean) -> Unit,
    onAnalyticsConsentChange: (Boolean) -> Unit,
    onNotifyCallsChange: (Boolean) -> Unit,
    onNotifyMessagesChange: (Boolean) -> Unit,
    onNotifyMembershipChange: (Boolean) -> Unit,
    onNotifyAnnouncementsChange: (Boolean) -> Unit,
    onNotifyEventsChange: (Boolean) -> Unit,
    onNotifyOrdersChange: (Boolean) -> Unit,
    onNotifyPromotionsChange: (Boolean) -> Unit,
    onSyncFcmTokenNow: () -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tetapan & Privasi") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Bahasa Antara Muka", style = MaterialTheme.typography.titleSmall)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppLanguage.entries.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    selected = preferences.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                                ) {
                                    Text(if (lang == AppLanguage.MS) "Bahasa Melayu" else "English")
                                }
                            }
                        }

                        Text("Tema Visual", style = MaterialTheme.typography.titleSmall)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                                ) {
                                    Text(
                                        when (mode) {
                                            ThemeMode.LIGHT -> "Cerah"
                                            ThemeMode.DARK -> "Gelap"
                                            ThemeMode.SYSTEM -> "Sistem"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pilihan Notifikasi Tolak FCM", style = MaterialTheme.typography.titleSmall)
                        ToggleSettingRow(
                            title = "Panggilan Suara, Video & Terlepas",
                            subtitle = "Isyarat panggilan WebRTC masa nyata dan amaran panggilan terlepas",
                            checked = preferences.notifyCalls,
                            enabled = true,
                            onCheckedChange = onNotifyCallsChange
                        )
                        ToggleSettingRow(
                            title = "Mesej Peribadi & Kumpulan",
                            subtitle = "Mesej baharu gelanggang dan perbualan peribadi",
                            checked = preferences.notifyMessages,
                            enabled = true,
                            onCheckedChange = onNotifyMessagesChange
                        )
                        ToggleSettingRow(
                            title = "Status & Pembaharuan Keahlian",
                            subtitle = "Kelulusan, penolakan dan peringatan pembaharuan keahlian",
                            checked = preferences.notifyMembership,
                            enabled = true,
                            onCheckedChange = onNotifyMembershipChange
                        )
                        ToggleSettingRow(
                            title = "Pengumuman Rasmi, Komuniti, Kitab & Audio",
                            subtitle = "Pekeliling rasmi, terbitan Kitab dan buku audio baharu",
                            checked = preferences.notifyAnnouncements,
                            enabled = true,
                            onCheckedChange = onNotifyAnnouncementsChange
                        )
                        ToggleSettingRow(
                            title = "Aktiviti & Pendaftaran Acara",
                            subtitle = "Hebahan majlis rasmi dan pengesahan RSVP gelanggang",
                            checked = preferences.notifyEvents,
                            enabled = true,
                            onCheckedChange = onNotifyEventsChange
                        )
                        ToggleSettingRow(
                            title = "Bayaran, Status Pesanan & Penghantaran",
                            subtitle = "Pengesahan resit, status pesanan dan kemas kini bayaran balik",
                            checked = preferences.notifyOrdersAndPayments,
                            enabled = true,
                            onCheckedChange = onNotifyOrdersChange
                        )
                        ToggleSettingRow(
                            title = "Promosi Barangan Rasmi",
                            subtitle = "Tawaran bermusim dan keluaran khas kelengkapan persatuan",
                            checked = preferences.notifyPromotions,
                            enabled = true,
                            onCheckedChange = onNotifyPromotionsChange
                        )
                        PssgmmOutlinedButton(
                            text = "Selaraskan Token Peranti FCM Sekarang",
                            icon = Icons.Outlined.Sync,
                            onClick = onSyncFcmTokenNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_sync_fcm_button")
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Keselamatan & Privasi PDPA", style = MaterialTheme.typography.titleSmall)
                        ToggleSettingRow(
                            title = "Kunci Biometrik Aplikasi",
                            subtitle = if (isBiometricHardwareAvailable) {
                                "Lindungi akses tempatan bagi sesi ahli yang telah disahkan"
                            } else {
                                "Perkakasan biometrik tidak dikesan pada peranti ini"
                            },
                            checked = preferences.biometricUnlockEnabled,
                            enabled = isBiometricHardwareAvailable,
                            onCheckedChange = onBiometricChange
                        )
                        ToggleSettingRow(
                            title = "Sembunyi Pratonton Mesej di Skrin Kunci",
                            subtitle = "Elakkan pendedahan kandungan mesej sulit pada notifikasi",
                            checked = preferences.hideNotificationPreviewsOnLockScreen,
                            enabled = true,
                            onCheckedChange = onHideLockscreenPreviewChange
                        )
                        ToggleSettingRow(
                            title = "Persetujuan Analitik Tanpa Nama",
                            subtitle = "Metrik penggunaan tanpa sebarang data peribadi atau mesej",
                            checked = preferences.analyticsConsentGranted,
                            enabled = true,
                            onCheckedChange = onAnalyticsConsentChange
                        )
                    }
                }
            }

            item {
                PssgmmOutlinedButton(
                    text = "Kosongkan Cache Luar Talian Tempatan",
                    icon = Icons.Outlined.DeleteOutline,
                    onClick = onClearCache,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_cache")
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfrastructureDiagnosticsScreen(
    envStatus: EnvironmentStatus,
    firebaseStatus: FirebaseInfraStatus,
    remoteUiConfig: ValidatedRemoteUiConfig,
    deviceRisk: DeviceRiskSignal,
    hasStoredVaultSession: Boolean,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Infrastruktur & Bajet Percuma") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("diagnostics_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pemisahan Persekitaran (Environment A vs B)", style = MaterialTheme.typography.titleMedium)
                        Text("• Identiti Aplikasi: ${envStatus.appNickname} (${envStatus.packageName})", style = MaterialTheme.typography.bodySmall)
                        Text("• Seni Bina Aktif: ${envStatus.architectureMode}", style = MaterialTheme.typography.bodySmall)
                        Text("• Persekitaran A (Ahli — Supabase): ${envStatus.supabaseHost}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "• Gerbang API Cloudflare: ${if (envStatus.isCloudflareGatewayConfigured) "Aktif" else "Pilihan — Belum Dilancarkan (Sambungan terus ke Supabase aktif)"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Pelayan Geganti Cloudflare TURN: ${if (envStatus.isTurnServerConfigured) "Fungsi Edge turn-credentials tersedia (fallback STUN jika token belum diisi)" else "Belum dikonfigurasi — mod STUN langsung sahaja"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Status MFA (2FA TOTP): ${if (envStatus.isMfaTemporarilyDisabled) "Dinyahdayakan sementara (aplikasi pengesah belum tersedia)" else "Aktif"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Persekitaran B (Pentadbir Web Laravel): Akaun Supabase bebas (wskffatrjyjpwqwxieaz). Integrasi pelayan-ke-pelayan menggunakan HMAC-SHA256 + timestamp + nonce; tiada kelayakan pentadbir dalam APK.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Simpanan Sesi Keystore (AES-256-GCM): ${if (hasStoredVaultSession) "Sesi Disulitkan Aktif" else "Tiada Sesi Aktif"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Isyarat Integriti Peranti (Nasihat): ${deviceRisk.summaryLabel}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SDK Firebase Spark (BoM 35.2.0 • GS 4.6.0)", style = MaterialTheme.typography.titleMedium)
                        Text("• Projek Firebase: ${envStatus.fcmProjectId} (#${envStatus.fcmProjectNumber})", style = MaterialTheme.typography.bodySmall)
                        Text("• App Check: ${firebaseStatus.appCheckMode}", style = MaterialTheme.typography.bodySmall)
                        Text("• FCM Notifikasi Tolak: ${firebaseStatus.fcmStatusLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("• Remote Config: ${firebaseStatus.remoteConfigStatusLabel} (${remoteUiConfig.sourceLabel})", style = MaterialTheme.typography.bodySmall)
                        Text("• Firebase Analytics: ${firebaseStatus.analyticsStatusLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("• Firebase Crashlytics (v3.0.8): ${firebaseStatus.crashlyticsStatusLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("• Firebase Performance (v2.0.2): ${firebaseStatus.performanceStatusLabel}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Text("Pemantauan Bajet Peringkat Percuma (Sasaran RM0)", style = MaterialTheme.typography.titleMedium)
                Surface(
                    color = ext.heritageBronzeContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ambang amaran dikonfigurasi pada 60%, 80% dan 90%. Nilai di bawah membezakan anggaran dalaman aplikasi daripada metrik rasmi pembekal.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            items(PssgmmCatalogData.freeTierQuotas) { metric ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${metric.provider} • ${metric.resourceName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (metric.isEstimated) "Anggaran" else "Rasmi",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.heritageBronze
                            )
                        }
                        LinearProgressIndicator(
                            progress = { metric.usageRatio.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${metric.currentUsageLabel} / Had: ${metric.quotaLimitLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
