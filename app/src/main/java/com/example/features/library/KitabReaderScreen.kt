package com.example.features.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.BookChapter
import com.example.core.common.ReadingTheme
import com.example.core.data.PssgmmCatalogData
import com.example.core.database.ReaderBookmarkEntity
import com.example.core.database.ReaderNoteEntity
import com.example.core.designsystem.NotoSerifFamily
import com.example.core.designsystem.PssgmmArabicStyles
import com.example.core.designsystem.PssgmmColors
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitabReaderScreen(
    bookId: String,
    initialChapterIndex: Int,
    fontSizeSp: Float,
    readingTheme: ReadingTheme,
    bookmarks: List<ReaderBookmarkEntity>,
    notes: List<ReaderNoteEntity>,
    onFontSizeChange: (Float) -> Unit,
    onReadingThemeChange: (ReadingTheme) -> Unit,
    onBookOpened: () -> Unit = {},
    onChapterChanged: (Int) -> Unit,
    onAddBookmark: (BookChapter) -> Unit,
    onAddNote: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val book = remember(bookId) {
        PssgmmCatalogData.sampleBooks.firstOrNull { it.id == bookId } ?: PssgmmCatalogData.sampleBooks.first()
    }
    val chapters = remember(book.id) {
        PssgmmCatalogData.sampleChapters.filter { it.bookId == book.id }
    }
    var chapterIndex by remember {
        mutableIntStateOf(initialChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0)))
    }
    var showToc by remember { mutableStateOf(false) }
    var showDisplayControls by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }

    val currentChapter = chapters.getOrNull(chapterIndex)

    LaunchedEffect(book.id) {
        onBookOpened()
    }

    LaunchedEffect(chapterIndex) {
        onChapterChanged(chapterIndex)
    }

    val (bgColor, textColor, secondaryColor) = when (readingTheme) {
        ReadingTheme.WARM_IVORY -> Triple(PssgmmColors.WarmIvory, PssgmmColors.CharcoalText, PssgmmColors.SecondaryText)
        ReadingTheme.CLASSIC_PAPER -> Triple(Color(0xFFF6F1E3), Color(0xFF2B2620), Color(0xFF6B6257))
        ReadingTheme.CALM_NIGHT -> Triple(Color(0xFF101916), Color(0xFFE7ECE9), Color(0xFF9FB0A8))
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                title = { Text(book.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { showToc = true }, modifier = Modifier.testTag("reader_toc_button")) {
                        Icon(Icons.AutoMirrored.Outlined.List, contentDescription = "Isi Kandungan")
                    }
                    IconButton(onClick = { showDisplayControls = true }, modifier = Modifier.testTag("reader_font_button")) {
                        Icon(Icons.Outlined.FormatSize, contentDescription = "Saiz & Tema Bacaan")
                    }
                    currentChapter?.let { ch ->
                        IconButton(onClick = { onAddBookmark(ch) }) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Tambah Penanda")
                        }
                        IconButton(onClick = { showNoteDialog = true }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "Tambah Nota")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentChapter != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = currentChapter.title,
                        style = TextStyle(
                            fontFamily = NotoSerifFamily,
                            fontSize = (fontSizeSp + 4f).sp,
                            lineHeight = (fontSizeSp * 1.45f + 6f).sp,
                            color = textColor
                        )
                    )

                    // Authoritative Arabic / Jawi RTL rendering with Amiri font (0.sp letter spacing)
                    if (!currentChapter.arabicOrJawiHeading.isNullOrBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, PssgmmColors.HeritageBronze.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = currentChapter.arabicOrJawiHeading,
                                        style = PssgmmArabicStyles.kitabScript(fontSizeSp + 4f),
                                        color = textColor,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!currentChapter.arabicOrJawiExcerpt.isNullOrBlank()) {
                                        Text(
                                            text = currentChapter.arabicOrJawiExcerpt,
                                            style = PssgmmArabicStyles.kitabScript(fontSizeSp + 2f),
                                            color = textColor,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Malay editorial body text
                    Text(
                        text = currentChapter.malayText,
                        style = TextStyle(
                            fontFamily = NotoSerifFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.65f).sp,
                            color = textColor
                        )
                    )

                    Text(
                        text = currentChapter.sourceCitation,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor
                    )

                    // Chapter notes list for this chapter
                    val chapterNotes = notes.filter { it.chapterId == currentChapter.id }
                    if (chapterNotes.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Nota Peribadi Anda", style = MaterialTheme.typography.titleSmall)
                                chapterNotes.forEach { n ->
                                    Text("• ${n.noteText}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PssgmmOutlinedButton(
                            text = "Fasal Sebelumnya",
                            enabled = chapterIndex > 0,
                            onClick = { chapterIndex -= 1 },
                            modifier = Modifier.weight(1f)
                        )
                        PssgmmPrimaryButton(
                            text = "Fasal Seterusnya",
                            enabled = chapterIndex < chapters.lastIndex,
                            onClick = { chapterIndex += 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showToc) {
        ModalBottomSheet(onDismissRequest = { showToc = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Isi Kandungan & Penanda (${bookmarks.size})", style = MaterialTheme.typography.titleLarge)
                chapters.forEachIndexed { idx, ch ->
                    Surface(
                        onClick = {
                            chapterIndex = idx
                            showToc = false
                        },
                        color = if (idx == chapterIndex) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${ch.chapterNumber}. ${ch.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDisplayControls) {
        ModalBottomSheet(onDismissRequest = { showDisplayControls = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Tetapan Paparan Kitab", style = MaterialTheme.typography.titleLarge)
                Text("Saiz Teks: ${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 14f..26f
                )
                Text("Tema Bacaan", style = MaterialTheme.typography.bodyMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReadingTheme.entries.forEachIndexed { index, theme ->
                        SegmentedButton(
                            selected = readingTheme == theme,
                            onClick = { onReadingThemeChange(theme) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 3)
                        ) {
                            Text(theme.labelBm, maxLines = 1)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showNoteDialog && currentChapter != null) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Tambah Nota Peribadi") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Catatan anda bagi fasal ini") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                PssgmmPrimaryButton(
                    text = "Simpan Nota",
                    enabled = noteDraft.isNotBlank(),
                    onClick = {
                        onAddNote(currentChapter.id, noteDraft)
                        noteDraft = ""
                        showNoteDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Batal") }
            }
        )
    }
}
