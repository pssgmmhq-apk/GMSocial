package com.example.features.community

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUpOffAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.AuthSession
import com.example.core.common.CommunityPost
import com.example.core.common.VisibilityScope
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.MembershipStatusBadge
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton

@Composable
fun CommunityScreen(
    session: AuthSession?,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    blockedAuthorIds: Set<String>,
    onToggleLike: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onBlockAuthor: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPssgmmColors.current
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Suapan, 1=Kumpulan, 2=Direktori
    var searchQuery by remember { mutableStateOf("") }
    var showComposer by remember { mutableStateOf(false) }
    var reportTargetPost by remember { mutableStateOf<CommunityPost?>(null) }
    var newPostTitle by remember { mutableStateOf("") }
    var newPostBody by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<String?>(null) }

    val customPosts = remember { mutableStateListOf<CommunityPost>() }
    val allPosts = remember(customPosts.size, blockedAuthorIds) {
        (customPosts + PssgmmCatalogData.sampleCommunityPosts)
            .filterNot { it.authorId in blockedAuthorIds }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attachedImageUri = uri.toString()
    }

    Scaffold(
        floatingActionButton = {
            if (tabIndex == 0) {
                FloatingActionButton(
                    onClick = { showComposer = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("community_compose_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Tulis Kiriman Baru")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Komuniti & Direktori Ahli",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari perbincangan, cawangan atau ahli...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("community_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Suapan", "Kumpulan", "Direktori").forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3)
                    ) {
                        Text(label)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            when (tabIndex) {
                0 -> {
                    val filtered = allPosts.filter {
                        searchQuery.isBlank() ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.content.contains(searchQuery, ignoreCase = true) ||
                            it.branchName.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateCard(
                            title = "Tiada Perbincangan Ditemui",
                            description = "Cuba kata kunci carian lain atau semak semula penapis cawangan."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { post ->
                                val isLiked = post.id in likedPostIds
                                val isBookmarked = post.id in bookmarkedPostIds
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, ext.border)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = post.authorName,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "${post.authorRole} • ${post.branchName} • ${post.createdAt}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (post.isPinned) {
                                                Icon(
                                                    Icons.Outlined.PushPin,
                                                    contentDescription = "Disematkan",
                                                    tint = ext.heritageBronze,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = MaterialTheme.shapes.extraSmall
                                        ) {
                                            Text(
                                                text = post.scope.labelBm,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        Text(text = post.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = post.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onToggleLike(post.id) }) {
                                                    Icon(
                                                        imageVector = if (isLiked) Icons.Outlined.ThumbUp else Icons.Outlined.ThumbUpOffAlt,
                                                        contentDescription = "Sokong",
                                                        tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = "${post.reactionCount + if (isLiked) 1 else 0}",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                IconButton(onClick = {
                                                    onShowMessage("Ulasan komuniti diselaraskan melalui Supabase RLS.")
                                                }) {
                                                    Icon(
                                                        Icons.Outlined.ChatBubbleOutline,
                                                        contentDescription = "Ulasan"
                                                    )
                                                }
                                                Text("${post.commentCount}", style = MaterialTheme.typography.labelMedium)
                                            }
                                            Row {
                                                IconButton(onClick = { onToggleBookmark(post.id) }) {
                                                    Icon(
                                                        imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                                        contentDescription = "Simpan Penanda"
                                                    )
                                                }
                                                IconButton(onClick = { reportTargetPost = post }) {
                                                    Icon(Icons.Outlined.Flag, contentDescription = "Lapor Kandungan")
                                                }
                                                IconButton(onClick = { onBlockAuthor(post.authorId) }) {
                                                    Icon(Icons.Outlined.Block, contentDescription = "Sekat Pengguna")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val groups = PssgmmCatalogData.sampleGroups.filter {
                        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(groups, key = { it.id }) { group ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, ext.border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(group.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${group.branchOrScope} • ${group.memberCount} ahli",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(group.description, style = MaterialTheme.typography.bodyMedium)
                                    PssgmmOutlinedButton(
                                        text = if (group.isJoined) "Ahli Kumpulan" else "Mohon Sertai Kumpulan",
                                        onClick = {
                                            if (session == null) onOpenAuth()
                                            else onShowMessage("Permintaan penyertaan kumpulan dihantar kepada ketua cawangan.")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val members = PssgmmCatalogData.sampleDirectory.filter {
                        searchQuery.isBlank() ||
                            it.fullName.contains(searchQuery, ignoreCase = true) ||
                            it.branchName.contains(searchQuery, ignoreCase = true)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(members, key = { it.id }) { member ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, ext.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(member.rankOrRole, style = MaterialTheme.typography.bodySmall, color = ext.heritageBronze)
                                        Text(
                                            text = "${member.branchName}, ${member.stateName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    MembershipStatusBadge(status = member.status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("Tulis Kiriman Komuniti") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (session == null) {
                        Text(
                            text = "Peringatan: Log masuk Supabase Persekitaran A diperlukan untuk menerbitkan kiriman ke pelayan. Kiriman tanpa sesi hanya kekal sebagai draf paparan tempatan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.warning
                        )
                    }
                    OutlinedTextField(
                        value = newPostTitle,
                        onValueChange = { newPostTitle = it },
                        label = { Text("Tajuk Perbincangan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPostBody,
                        onValueChange = { newPostBody = it },
                        label = { Text("Kandungan") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PssgmmOutlinedButton(
                        text = if (attachedImageUri == null) "Lampir Gambar (Photo Picker)" else "Gambar Dilampirkan ✓",
                        icon = Icons.Outlined.Image,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                PssgmmPrimaryButton(
                    text = "Terbitkan",
                    enabled = newPostTitle.isNotBlank() && newPostBody.isNotBlank(),
                    onClick = {
                        if (session == null) {
                            showComposer = false
                            onOpenAuth()
                        } else {
                            customPosts.add(
                                0,
                                CommunityPost(
                                    id = "local-${System.currentTimeMillis()}",
                                    authorId = session.userId,
                                    authorName = session.email.substringBefore("@"),
                                    authorRole = "Ahli Berdaftar",
                                    branchName = "Gelanggang Utama",
                                    title = newPostTitle.trim(),
                                    content = newPostBody.trim(),
                                    createdAt = "Baru sebentar",
                                    scope = VisibilityScope.AUTHENTICATED,
                                    attachmentUri = attachedImageUri
                                )
                            )
                            newPostTitle = ""
                            newPostBody = ""
                            attachedImageUri = null
                            showComposer = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showComposer = false }) { Text("Batal") }
            }
        )
    }

    reportTargetPost?.let { post ->
        AlertDialog(
            onDismissRequest = { reportTargetPost = null },
            title = { Text("Lapor Kandungan") },
            text = {
                Text("Adakah anda pasti mahu melaporkan kiriman '${post.title}' untuk semakan moderator melalui aliran moderasi Supabase?")
            },
            confirmButton = {
                PssgmmPrimaryButton(
                    text = "Hantar Laporan",
                    onClick = {
                        reportTargetPost = null
                        onShowMessage("Laporan moderasi direkodkan untuk semakan sekretariat.")
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { reportTargetPost = null }) { Text("Batal") }
            }
        )
    }
}
