package com.example.features.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.common.EnvironmentStatus
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.OtpCodeInput
import com.example.core.designsystem.PssgmmEmblemBadge
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton
import com.example.core.designsystem.SongketAccentStrip
import com.example.features.main.AuthUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    authUi: AuthUiState,
    envStatus: EnvironmentStatus,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onPasswordSignIn: () -> Unit,
    onBiometricUnlockClick: () -> Unit,
    onBack: () -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = OTP E-mel, 1 = Kata Laluan
    val ext = LocalPssgmmColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Akses Akaun Ahli PSSGMM") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_button")) {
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
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PssgmmEmblemBadge(sizeDp = 76)
                Text(
                    text = "Persatuan Seni Silat Gayong Ma'arifat Malaysia",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Log masuk melalui sistem identiti rasmi Supabase Auth (Persekitaran A). Sesi berjaya tidak melangkau semakan pengesahan keahlian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                SongketAccentStrip()

                // Environment A & MFA Status Card
                Surface(
                    color = if (envStatus.isSupabaseConfigured) ext.successContainer else ext.warningContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = if (envStatus.isSupabaseConfigured) ext.success else ext.warning
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (envStatus.isSupabaseConfigured) {
                                    "Persekitaran A Aktif: ${envStatus.supabaseHost}"
                                } else {
                                    "Konfigurasi Supabase Persekitaran A Diperlukan"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (envStatus.isSupabaseConfigured) ext.success else ext.warning
                            )
                            Text(
                                text = "Mod: ${envStatus.architectureMode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (envStatus.isMfaTemporarilyDisabled) {
                                Text(
                                    text = "MFA (Pengesah 2FA): Dinyahdayakan sementara sehingga aplikasi pengesah rasmi tersedia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!envStatus.isSupabaseConfigured) {
                                Text(
                                    text = "Tetapkan SUPABASE_URL dan SUPABASE_ANON_KEY dalam panel Secrets AI Studio. CF_API_GATEWAY_URL & TURN_API_BASE_URL adalah pilihan semasa pembangunan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("OTP E-mel")
                    }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Kata Laluan")
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = authUi.email,
                            onValueChange = onEmailChange,
                            label = { Text("Alamat E-mel Rasmi") },
                            leadingIcon = { Icon(Icons.Outlined.MailOutline, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input")
                        )

                        if (modeIndex == 0) {
                            PssgmmPrimaryButton(
                                text = if (authUi.otpCooldownSeconds > 0) {
                                    "Hantar Semula OTP (${authUi.otpCooldownSeconds}s)"
                                } else {
                                    "Hantar Kod OTP 6-Digit"
                                },
                                onClick = onSendOtp,
                                enabled = !authUi.isBusy && authUi.otpCooldownSeconds == 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_send_otp_button")
                            )

                            if (authUi.isOtpSent) {
                                Text(
                                    text = "Masukkan 6 digit kod OTP yang diterima melalui e-mel:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OtpCodeInput(
                                    code = authUi.otpCode,
                                    onCodeChange = onOtpChange,
                                    modifier = Modifier.testTag("auth_otp_input")
                                )
                                PssgmmPrimaryButton(
                                    text = "Sahkan Kod OTP",
                                    onClick = onVerifyOtp,
                                    enabled = !authUi.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_verify_otp_button")
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = authUi.password,
                                onValueChange = onPasswordChange,
                                label = { Text("Kata Laluan") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )
                            PssgmmPrimaryButton(
                                text = "Log Masuk Dengan Kata Laluan",
                                onClick = onPasswordSignIn,
                                enabled = !authUi.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_submit_button")
                            )
                        }

                        if (!authUi.feedbackMessage.isNullOrBlank()) {
                            Surface(
                                color = if (authUi.isError) MaterialTheme.colorScheme.errorContainer else ext.successContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authUi.feedbackMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (authUi.isError) MaterialTheme.colorScheme.error else ext.success,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                PssgmmOutlinedButton(
                    text = "Buka Sesi Sedia Ada Dengan Biometrik",
                    icon = Icons.Outlined.Fingerprint,
                    onClick = onBiometricUnlockClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_biometric_button")
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
