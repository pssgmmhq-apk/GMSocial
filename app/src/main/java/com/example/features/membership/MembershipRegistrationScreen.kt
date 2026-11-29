package com.example.features.membership

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.data.PssgmmCatalogData
import com.example.core.database.MembershipDraftEntity
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembershipRegistrationScreen(
    existingDraft: MembershipDraftEntity?,
    initialEmail: String,
    onSaveDraft: (MembershipDraftEntity) -> Unit,
    onSubmitApplication: (MembershipDraftEntity) -> Unit,
    onBack: () -> Unit
) {
    var step by remember { mutableIntStateOf(existingDraft?.currentStep ?: 1) }
    var fullName by remember { mutableStateOf(existingDraft?.fullName ?: "") }
    var email by remember { mutableStateOf(existingDraft?.email?.ifBlank { initialEmail } ?: initialEmail) }
    var phone by remember { mutableStateOf(existingDraft?.phone ?: "") }
    var stateName by remember { mutableStateOf(existingDraft?.stateName ?: PssgmmCatalogData.malaysiaStates.first()) }
    var districtName by remember { mutableStateOf(existingDraft?.districtName ?: "") }
    var branchName by remember { mutableStateOf(existingDraft?.branchName ?: "") }
    var categoryName by remember { mutableStateOf(existingDraft?.categoryName ?: PssgmmCatalogData.membershipCategories.first()) }
    var avatarUri by remember { mutableStateOf(existingDraft?.avatarUri) }
    var docUri by remember { mutableStateOf(existingDraft?.supportingDocUri) }
    var consentAccepted by remember { mutableStateOf(existingDraft?.consentAccepted ?: false) }
    var termsAccepted by remember { mutableStateOf(existingDraft?.termsAccepted ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingDraft) {
        if (existingDraft != null && fullName.isBlank()) {
            fullName = existingDraft.fullName
            email = existingDraft.email.ifBlank { initialEmail }
            phone = existingDraft.phone
            stateName = existingDraft.stateName
            districtName = existingDraft.districtName
            branchName = existingDraft.branchName
            categoryName = existingDraft.categoryName
            avatarUri = existingDraft.avatarUri
            docUri = existingDraft.supportingDocUri
            consentAccepted = existingDraft.consentAccepted
            termsAccepted = existingDraft.termsAccepted
            step = existingDraft.currentStep
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) avatarUri = uri.toString()
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) docUri = uri.toString()
    }

    fun buildDraft(targetStep: Int) = MembershipDraftEntity(
        draftId = "active_draft",
        fullName = fullName.trim(),
        email = email.trim(),
        phone = phone.trim(),
        stateName = stateName,
        districtName = districtName.trim(),
        branchName = branchName.trim(),
        categoryName = categoryName,
        avatarUri = avatarUri,
        supportingDocUri = docUri,
        consentAccepted = consentAccepted,
        termsAccepted = termsAccepted,
        currentStep = targetStep,
        updatedAtEpochMs = System.currentTimeMillis()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permohonan Keahlian PSSGMM") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("membership_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onSaveDraft(buildDraft(step)) },
                        modifier = Modifier.testTag("membership_save_draft_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = "Simpan Draf")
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
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Langkah $step daripada 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { step / 4f },
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, LocalPssgmmColors.current.border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (step) {
                            1 -> {
                                Text("1. Maklumat Asas Pemohon", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; validationError = null },
                                    label = { Text("Nama Penuh (Mengikut Rekod Rasmi)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_full_name")
                                )
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it; validationError = null },
                                    label = { Text("E-mel Ahli") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_email")
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it; validationError = null },
                                    label = { Text("Nombor Telefon (cth: 0123456789)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_phone")
                                )
                            }
                            2 -> {
                                Text("2. Cawangan Negeri & Gelanggang", style = MaterialTheme.typography.titleMedium)
                                DropdownSelectorField(
                                    label = "Negeri",
                                    selected = stateName,
                                    options = PssgmmCatalogData.malaysiaStates,
                                    onSelect = { stateName = it }
                                )
                                OutlinedTextField(
                                    value = districtName,
                                    onValueChange = { districtName = it; validationError = null },
                                    label = { Text("Daerah") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_district")
                                )
                                OutlinedTextField(
                                    value = branchName,
                                    onValueChange = { branchName = it; validationError = null },
                                    label = { Text("Nama Gelanggang / Cawangan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_branch")
                                )
                                DropdownSelectorField(
                                    label = "Kategori Keahlian",
                                    selected = categoryName,
                                    options = PssgmmCatalogData.membershipCategories,
                                    onSelect = { categoryName = it }
                                )
                            }
                            3 -> {
                                Text("3. Gambar Profil & Dokumen Sokongan", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Dokumen pengenalan rasmi hanya diminta sekiranya diaktifkan oleh polisi pentadbiran. Pemilihan fail menggunakan Android Photo Picker tanpa kebenaran storan luas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PssgmmOutlinedButton(
                                    text = if (avatarUri == null) "Pilih Gambar Profil Rasmi" else "Gambar Profil Dipilih ✓",
                                    icon = Icons.Outlined.PhotoCamera,
                                    onClick = {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("reg_pick_avatar")
                                )
                                PssgmmOutlinedButton(
                                    text = if (docUri == null) "Lampirkan Surat Pengesahan Gelanggang (Pilihan)" else "Lampiran Sokongan Dipilih ✓",
                                    icon = Icons.Outlined.AttachFile,
                                    onClick = {
                                        docPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("reg_pick_doc")
                                )
                            }
                            4 -> {
                                Text("4. Semakan & Pengakuan Rasmi", style = MaterialTheme.typography.titleMedium)
                                SummaryLine("Nama", fullName)
                                SummaryLine("E-mel", email)
                                SummaryLine("Telefon", phone)
                                SummaryLine("Negeri / Daerah", "$stateName • $districtName")
                                SummaryLine("Gelanggang", branchName)
                                SummaryLine("Kategori", categoryName)

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = consentAccepted,
                                        onCheckedChange = { consentAccepted = it },
                                        modifier = Modifier.testTag("reg_consent_checkbox")
                                    )
                                    Text(
                                        text = "Saya memberi persetujuan pemprosesan data keahlian menurut dasar privasi PDPA PSSGMM.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = termsAccepted,
                                        onCheckedChange = { termsAccepted = it },
                                        modifier = Modifier.testTag("reg_terms_checkbox")
                                    )
                                    Text(
                                        text = "Saya berikrar mematuhi adab gelanggang, perlembagaan dan tatatertib PSSGMM.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        PssgmmOutlinedButton(
                            text = "Sebelumnya",
                            onClick = {
                                step -= 1
                                onSaveDraft(buildDraft(step))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PssgmmPrimaryButton(
                        text = if (step < 4) "Seterusnya" else "Hantar Permohonan",
                        onClick = {
                            when (step) {
                                1 -> {
                                    if (fullName.isBlank() || !email.contains("@") || phone.length < 9) {
                                        validationError = "Sila lengkapkan nama penuh, e-mel sah dan nombor telefon."
                                    } else {
                                        step = 2
                                        onSaveDraft(buildDraft(step))
                                    }
                                }
                                2 -> {
                                    if (districtName.isBlank() || branchName.isBlank()) {
                                        validationError = "Sila masukkan daerah dan nama gelanggang anda."
                                    } else {
                                        step = 3
                                        onSaveDraft(buildDraft(step))
                                    }
                                }
                                3 -> {
                                    step = 4
                                    onSaveDraft(buildDraft(step))
                                }
                                4 -> {
                                    if (!consentAccepted || !termsAccepted) {
                                        validationError = "Sila tandakan kedua-dua pengakuan persetujuan dan tatatertib."
                                    } else {
                                        onSubmitApplication(buildDraft(4))
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reg_next_or_submit_button")
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownSelectorField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
