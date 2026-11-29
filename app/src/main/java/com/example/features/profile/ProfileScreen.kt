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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.AuthSession
import com.example.core.common.MemberProfile
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.MembershipStatusBadge
import com.example.core.designsystem.PssgmmEmblemBadge
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton

@Composable
fun ProfileScreen(
    session: AuthSession?,
    profile: MemberProfile,
    unreadNotificationCount: Int = 0,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDigitalCard: () -> Unit,
    onOpenRegistration: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val ext = LocalPssgmmColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PssgmmEmblemBadge(sizeDp = 52)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            MembershipStatusBadge(status = profile.membershipStatus)
                        }
                    }

                    if (session == null) {
                        PssgmmPrimaryButton(
                            text = "Log Masuk / Daftar Akaun Ahli",
                            onClick = onOpenAuth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_login_button")
                        )
                    } else {
                        PssgmmOutlinedButton(
                            text = "Log Keluar Dengan Selamat",
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_logout_button")
                        )
                    }
                }
            }
        }

        item {
            Text("Perkhidmatan Keahlian & Komunikasi", style = MaterialTheme.typography.titleSmall)
        }

        item {
            ProfileMenuRow(
                icon = Icons.Outlined.Badge,
                title = "Kad Keahlian Digital & Kod QR",
                subtitle = "Papar kelayakan rasmi dan cap masa pengesahan luar talian",
                onClick = onOpenDigitalCard,
                tag = "profile_menu_card"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.HowToReg,
                title = "Permohonan & Kemas Kini Keahlian",
                subtitle = "Borang berbilang langkah dengan pemulihan draf automatik",
                onClick = onOpenRegistration,
                tag = "profile_menu_register"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.QrCodeScanner,
                title = "Pengimbas Pengesahan QR",
                subtitle = "Sahkan kad ahli atau kehadiran majlis menggunakan ML Kit",
                onClick = onOpenQrScanner,
                tag = "profile_menu_qr_scan"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "Mesej Peribadi & Panggilan",
                subtitle = "Saluran Supabase Realtime & isyarat panggilan WebRTC",
                onClick = onOpenMessages,
                tag = "profile_menu_messages"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.Notifications,
                title = "Pusat Notifikasi",
                subtitle = if (unreadNotificationCount > 0) {
                    "$unreadNotificationCount notifikasi belum dibaca • Hebahan, acara & panggilan"
                } else {
                    "Hebahan rasmi, peringatan acara dan amaran keselamatan"
                },
                badgeCount = unreadNotificationCount,
                onClick = onOpenNotifications,
                tag = "profile_menu_notifications"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.Settings,
                title = "Tetapan, Bahasa & Privasi PDPA",
                subtitle = "Bahasa Melayu / English, Tema, Kunci Biometrik & Cache",
                onClick = onOpenSettings,
                tag = "profile_menu_settings"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Outlined.Security,
                title = "Status Infrastruktur & Bajet Percuma",
                subtitle = "Diagnostik Environment A/B, Firebase Spark, Keystore & Kuota RM0",
                onClick = onOpenDiagnostics,
                tag = "profile_menu_diagnostics"
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    tag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalPssgmmColors.current.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge { Text(if (badgeCount > 99) "99+" else badgeCount.toString()) }
                    }
                }
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
