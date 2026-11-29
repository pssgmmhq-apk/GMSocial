package com.example.features.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.AppLanguage
import com.example.core.common.AuthSession
import com.example.core.common.MemberProfile
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.MembershipStatusBadge
import com.example.core.designsystem.PssgmmColors
import com.example.core.designsystem.PssgmmEmblemBadge
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.SongketAccentStrip
import com.example.core.firebase.ValidatedRemoteUiConfig

@Composable
fun DashboardScreen(
    session: AuthSession?,
    profile: MemberProfile,
    readingProgress: Map<String, Int>,
    unreadNotificationCount: Int = 0,
    language: AppLanguage = AppLanguage.MS,
    remoteUiConfig: ValidatedRemoteUiConfig = ValidatedRemoteUiConfig(),
    onOpenAuth: () -> Unit,
    onOpenDigitalCard: () -> Unit,
    onOpenMembershipForm: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenAudiobook: (String) -> Unit,
    onOpenActivities: () -> Unit,
    onAnnouncementClick: (String) -> Unit = {}
) {
    val ext = LocalPssgmmColors.current
    val featuredAnnouncement = PssgmmCatalogData.sampleAnnouncements.first()
    val continueBook = PssgmmCatalogData.sampleBooks.first()
    val continueChapterIdx = readingProgress[continueBook.id] ?: continueBook.lastReadChapterIndex
    val featuredAudiobook = PssgmmCatalogData.sampleAudiobooks.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Institutional Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PssgmmEmblemBadge(sizeDp = 48)
                    Column {
                        Text(
                            text = "PSSGMM MALAYSIA",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.heritageBronze,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (session != null) "Assalamualaikum, ${profile.fullName}" else "Portal Rasmi Institusi",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenMessages,
                        modifier = Modifier.testTag("dashboard_messages_button")
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Mesej Peribadi")
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge {
                                        Text(
                                            text = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Pusat Notifikasi")
                        }
                    }
                }
            }
        }

        // Validated Remote Config UI Banner (presentation-only, never used for entitlements/auth)
        item {
            val welcomeText = if (language == AppLanguage.EN) {
                remoteUiConfig.welcomeMessageEn
            } else {
                remoteUiConfig.welcomeMessageMs
            }
            if (remoteUiConfig.promoBannerVisible || remoteUiConfig.appUpdateNotice.isNotBlank() || welcomeText.isNotBlank()) {
                Surface(
                    color = ext.heritageBronzeContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, ext.heritageBronze.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = ext.heritageBronze
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = welcomeText,
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.heritageBronze
                            )
                            if (remoteUiConfig.promoBannerVisible && remoteUiConfig.promoBannerText.isNotBlank()) {
                                Text(
                                    text = remoteUiConfig.promoBannerText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (remoteUiConfig.appUpdateNotice.isNotBlank()) {
                                Text(
                                    text = remoteUiConfig.appUpdateNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Executive Digital Membership Credential Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_membership_hero"),
                colors = CardDefaults.cardColors(containerColor = PssgmmColors.InstitutionalForestGreen),
                shape = MaterialTheme.shapes.large
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    PssgmmColors.DeepHeritageGreen,
                                    PssgmmColors.InstitutionalForestGreen
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "STATUS KEAHLIAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PssgmmColors.MutedSage
                                )
                                Text(
                                    text = profile.membershipNumber ?: "Pendaftaran Belum Lengkap",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PssgmmColors.CorporateWhite
                                )
                                Text(
                                    text = "${profile.branchName} • ${profile.stateName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PssgmmColors.MutedSage
                                )
                            }
                            MembershipStatusBadge(status = profile.membershipStatus)
                        }

                        SongketAccentStrip(tint = PssgmmColors.HeritageBronze.copy(alpha = 0.7f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = PssgmmColors.CorporateWhite,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onOpenDigitalCard)
                                    .testTag("dashboard_open_card_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = PssgmmColors.InstitutionalForestGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Kad Keahlian",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PssgmmColors.InstitutionalForestGreen
                                    )
                                }
                            }

                            Surface(
                                color = PssgmmColors.HeritageBronze,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = if (session == null) onOpenAuth else onOpenMembershipForm)
                                    .testTag("dashboard_primary_membership_action")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = PssgmmColors.CorporateWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (session == null) "Log Masuk" else "Mohon / Kemas Kini",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PssgmmColors.CorporateWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.QrCodeScanner,
                    label = "Imbas QR",
                    onClick = onOpenQrScanner,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_qr_scan")
                )
                QuickActionTile(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "Mesej",
                    onClick = onOpenMessages,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_messages")
                )
                QuickActionTile(
                    icon = Icons.Outlined.CalendarMonth,
                    label = "Acara",
                    onClick = onOpenActivities,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_events")
                )
                QuickActionTile(
                    icon = Icons.Outlined.ShoppingBag,
                    label = "Kedai",
                    onClick = onOpenActivities,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_merch")
                )
            }
        }

        // Featured Organizational Announcement
        if (remoteUiConfig.announcementHighlightEnabled) {
            item {
                SectionHeader(title = "Pengumuman Rasmi Organisasi", actionText = null, onAction = {})
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAnnouncementClick(featuredAnnouncement.id) }
                        .testTag("dashboard_featured_announcement"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = ext.heritageBronzeContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = featuredAnnouncement.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.heritageBronze,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = featuredAnnouncement.publishedAt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = featuredAnnouncement.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = featuredAnnouncement.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }

        // Continue Reading & Continue Listening
        item {
            SectionHeader(title = "Teruskan Ilmu & Penghayatan", actionText = null, onAction = {})
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenBook(continueBook.id) }
                        .testTag("dashboard_continue_reading"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Teruskan Membaca", style = MaterialTheme.typography.labelMedium, color = ext.heritageBronze)
                        Text(
                            text = continueBook.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Fasal ${continueChapterIdx + 1} daripada ${continueBook.totalChapters}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenAudiobook(featuredAudiobook.id) }
                        .testTag("dashboard_continue_listening"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Teruskan Mendengar", style = MaterialTheme.typography.labelMedium, color = ext.heritageBronze)
                        Text(
                            text = featuredAudiobook.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = featuredAudiobook.totalDurationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Upcoming Events Strip
        item {
            SectionHeader(title = "Acara & Latihan Terdekat", actionText = "Lihat Semua", onAction = onOpenActivities)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PssgmmCatalogData.sampleEvents, key = { it.id }) { event ->
                    Card(
                        modifier = Modifier
                            .width(270.dp)
                            .clickable(onClick = onOpenActivities),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${event.category} • ${event.dateLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.heritageBronze
                            )
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = event.venue,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Featured Merchandise
        item {
            SectionHeader(title = "Kedai Rasmi Persatuan", actionText = "Buka Kedai", onAction = onOpenActivities)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PssgmmCatalogData.sampleProducts, key = { it.id }) { product ->
                    Card(
                        modifier = Modifier
                            .width(230.dp)
                            .clickable(onClick = onOpenActivities),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = product.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "RM ${String.format("%.2f", product.priceMyr)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Development Notice if Environment A not connected
        if (session == null) {
            item {
                PssgmmOutlinedButton(
                    text = "Daftar Permohonan Keahlian Baru",
                    onClick = onOpenMembershipForm,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalPssgmmColors.current.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (actionText != null) {
            TextButton(onClick = onAction) {
                Text(text = actionText)
            }
        }
    }
}
