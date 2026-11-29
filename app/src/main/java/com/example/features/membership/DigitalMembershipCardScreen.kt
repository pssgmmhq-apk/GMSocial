package com.example.features.membership

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.common.DigitalMembershipCard
import com.example.core.common.MemberProfile
import com.example.core.common.MembershipStatus
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.MembershipStatusBadge
import com.example.core.designsystem.PssgmmColors
import com.example.core.designsystem.PssgmmEmblemBadge
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton
import com.example.core.designsystem.SongketAccentStrip
import com.example.core.qr.QrCodeGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalMembershipCardScreen(
    profile: MemberProfile,
    cachedCard: DigitalMembershipCard?,
    onOpenRegistration: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalPssgmmColors.current
    val status = cachedCard?.status ?: profile.membershipStatus
    val isApproved = status == MembershipStatus.APPROVED && cachedCard != null
    val qrPayload = cachedCard?.let { "pssgmm://verify?ref=${it.opaqueVerificationToken}" }
    val qrBitmap = remember(qrPayload) {
        qrPayload?.let { QrCodeGenerator.generateQrBitmap(it, sizePx = 420) }
    }
    val verifiedTimeText = remember(cachedCard?.lastVerifiedEpochMs) {
        cachedCard?.lastVerifiedEpochMs?.let {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(it))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kad Keahlian Digital") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("card_back_button")) {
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_membership_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = PssgmmColors.DeepHeritageGreen),
                    border = BorderStroke(1.5.dp, PssgmmColors.HeritageBronze)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PssgmmEmblemBadge(sizeDp = 46)
                                Column {
                                    Text(
                                        text = "KAD KEAHLIAN RASMI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PssgmmColors.HeritageBronze,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "PSSGMM MALAYSIA",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PssgmmColors.CorporateWhite
                                    )
                                }
                            }
                            MembershipStatusBadge(status = status)
                        }

                        SongketAccentStrip(tint = PssgmmColors.HeritageBronze.copy(alpha = 0.75f))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = cachedCard?.memberName ?: profile.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PssgmmColors.CorporateWhite
                            )
                            Text(
                                text = "No. Ahli: ${cachedCard?.membershipNumber ?: "Belum Dikeluarkan"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PssgmmColors.HeritageBronze
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CardMetaColumn("Cawangan", cachedCard?.branchName ?: profile.branchName)
                            CardMetaColumn("Kategori", cachedCard?.categoryName ?: profile.membershipCategory)
                            CardMetaColumn("Sah Sehingga", cachedCard?.validUntil ?: "-")
                        }

                        // Opaque QR Verification Panel
                        Surface(
                            color = PssgmmColors.CorporateWhite,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isApproved && qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Kod QR Pengesahan Keahlian PSSGMM",
                                        modifier = Modifier.size(180.dp)
                                    )
                                    Text(
                                        text = "Kod QR mengandungi rujukan kriptografi terhad sahaja (tiada maklumat NRIC).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PssgmmColors.SecondaryText,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.VerifiedUser,
                                                contentDescription = null,
                                                tint = PssgmmColors.SecondaryText,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Text(
                                                text = "Kod QR Rasmi Hanya Dijana Untuk Ahli Sah",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PssgmmColors.CharcoalText,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "Lengkapkan permohonan dan tunggu pengesahan rasmi sekretariat melalui Environment A.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PssgmmColors.SecondaryText,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (verifiedTimeText != null) {
                            Text(
                                text = "Pengesahan Luar Talian Terakhir: $verifiedTimeText",
                                style = MaterialTheme.typography.labelSmall,
                                color = PssgmmColors.MutedSage
                            )
                        }
                    }
                }

                if (!isApproved) {
                    PssgmmPrimaryButton(
                        text = "Lengkapkan Permohonan Keahlian",
                        onClick = onOpenRegistration,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                PssgmmOutlinedButton(
                    text = "Imbas & Sahkan Kod QR Ahli Lain",
                    icon = Icons.Outlined.QrCodeScanner,
                    onClick = onOpenQrScanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_open_qr_scanner")
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nota Keselamatan: Status keahlian ditentukan oleh pelayan Supabase Persekitaran A dan disegerakkan daripada keputusan rasmi Persekitaran B (Pentadbir). Aplikasi ini menyokong paparan luar talian dengan cap masa pengesahan terakhir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CardMetaColumn(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = PssgmmColors.MutedSage
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = PssgmmColors.CorporateWhite,
            fontWeight = FontWeight.SemiBold
        )
    }
}
