package com.yorunuito.operamusic.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yorunuito.operamusic.data.AppFolder
import com.yorunuito.operamusic.data.DownloadState
import com.yorunuito.operamusic.data.EngineStatus
import com.yorunuito.operamusic.data.ResolvedCollection
import com.yorunuito.operamusic.ui.components.FolderPickerSheet
import com.yorunuito.operamusic.ui.components.formatTimeSeconds
import com.yorunuito.operamusic.ui.theme.OperaGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadScreen(
    input: String,
    resolving: Boolean,
    resolved: ResolvedCollection?,
    downloadState: DownloadState,
    folders: List<AppFolder>,
    hasYoutubeCookies: Boolean,
    needsYoutubeSignIn: Boolean,
    gamingMode: Boolean,
    onInputChange: (String) -> Unit,
    onResolve: () -> Unit,
    onToggleTrack: (String) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onStartDownload: (Long?) -> Unit,
    onCancelDownload: () -> Unit,
    onCancelResolve: () -> Unit,
    onClearSession: () -> Unit,
    onCreateFolder: suspend (String) -> Long,
    onOpenYoutubeSignIn: () -> Unit,
    onImportCookies: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var selectedFolderId by remember(folders) {
        mutableStateOf(folders.firstOrNull { it.name.equals("Downloads", ignoreCase = true) }?.id)
    }
    var folderPickerOpen by remember { mutableStateOf(false) }
    var newFolderOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val hasSessionContent = input.isNotEmpty() ||
            resolved != null ||
            needsYoutubeSignIn ||
            downloadState.statusLine.isNotEmpty() ||
            downloadState.error != null

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Download", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (downloadState.engineStatus == EngineStatus.READY) {
                            val dotScale = if (!gamingMode) {
                                val inf = rememberInfiniteTransition(label = "readyDot")
                                val s by inf.animateFloat(
                                    initialValue = 0.8f,
                                    targetValue = 1.25f,
                                    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                                    label = "dotScale",
                                )
                                s
                            } else 1f
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(OperaGreen),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = downloadState.engineMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasSessionContent) {
                    TextButton(onClick = onClearSession) {
                        Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInputChange,
                        placeholder = { Text("Spotify, YouTube, SoundCloud, Deezer link or search…") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                onResolve()
                            },
                        ),
                        trailingIcon = {
                            Row {
                                if (input.isNotEmpty()) {
                                    IconButton(onClick = { onInputChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear input")
                                    }
                                }
                                IconButton(onClick = {
                                    clipboard.getText()?.text?.let { onInputChange(it) }
                                }) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (resolving) {
                    OutlinedButton(onClick = onCancelResolve) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = OperaGreen,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel")
                    }
                } else {
                    Button(
                        onClick = {
                            keyboard?.hide()
                            onResolve()
                        },
                        enabled = !downloadState.active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OperaGreen,
                            contentColor = Color(0xFF080808),
                        ),
                    ) {
                        Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Find", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (needsYoutubeSignIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, OperaGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "YouTube Sign-In Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = OperaGreen,
                        )
                        Text(
                            text = "YouTube flagged this IP/VPN as a bot check. Sign in once to your YouTube account (or import cookies.txt) and tap Find again.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onOpenYoutubeSignIn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OperaGreen,
                                    contentColor = Color(0xFF080808),
                                ),
                            ) {
                                Text("Sign in to YouTube", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onImportCookies) {
                                Text("Import cookies.txt")
                            }
                        }
                    }
                }
            }
        }

        if (downloadState.active) {
            item {
                val smoothDlProgress by animateFloatAsState(
                    targetValue = (downloadState.progressPercent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(if (gamingMode) 0 else 250),
                    label = "dlProg",
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, OperaGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Downloading ${downloadState.currentIndex} / ${downloadState.totalCount}: ${downloadState.currentTitle}",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${downloadState.progressPercent.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = OperaGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { smoothDlProgress },
                            color = OperaGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = downloadState.statusLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(onClick = onCancelDownload) {
                                Text("Cancel", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (!downloadState.active && (downloadState.statusLine.isNotEmpty() || downloadState.error != null)) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = downloadState.statusLine.ifBlank { downloadState.error ?: "" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (downloadState.error != null && downloadState.statusLine.isNotEmpty()) {
                                Text(
                                    text = downloadState.error,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        TextButton(onClick = onClearSession) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        if (resolved == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Self-contained Downloader", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Python, yt-dlp, and FFmpeg are built right into this APK — no Termux, external server, or extra setup needed. You can also share any link directly from Spotify or YouTube to Opera Music.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(onClick = onOpenYoutubeSignIn) {
                                Text(if (hasYoutubeCookies) "YouTube Cookies ✓" else "Sign in to YouTube")
                            }
                            OutlinedButton(onClick = onImportCookies) {
                                Text("cookies.txt")
                            }
                        }
                    }
                }
            }
        } else {
            val selectedCount = resolved.tracks.count { it.selected }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (resolved.coverUrl != null) {
                                AsyncImage(
                                    model = resolved.coverUrl,
                                    contentDescription = resolved.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(resolved.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (resolved.owner.isNotBlank()) {
                                    Text(resolved.owner, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "$selectedCount / ${resolved.tracks.size} selected",
                                    color = OperaGreen,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            IconButton(onClick = onClearSession) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear resolved")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val targetName = folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Downloads (Auto)"
                            OutlinedButton(
                                onClick = { folderPickerOpen = true },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Folder, null, Modifier.size(16.dp), tint = OperaGreen)
                                Spacer(Modifier.width(6.dp))
                                Text(targetName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onStartDownload(selectedFolderId) },
                                enabled = !downloadState.active && selectedCount > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OperaGreen,
                                    contentColor = Color(0xFF080808),
                                ),
                            ) {
                                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (selectedCount > 1) "Save ($selectedCount)" else "Save", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (resolved.tracks.size > 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TextButton(onClick = { onSelectAll(true) }) { Text("Select all", color = OperaGreen) }
                                TextButton(onClick = { onSelectAll(false) }) { Text("Unselect all") }
                            }
                        }
                    }
                }
            }

            itemsIndexed(resolved.tracks, key = { idx, t -> "${idx}_${t.id}" }) { _, track ->
                val rowBg by animateColorAsState(
                    targetValue = if (track.selected) OperaGreen.copy(alpha = 0.08f) else Color.Transparent,
                    animationSpec = tween(if (gamingMode) 0 else 160),
                    label = "dlTrackBg",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(rowBg)
                        .clickable { onToggleTrack(track.id) }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = track.selected,
                        onCheckedChange = { onToggleTrack(track.id) },
                        colors = CheckboxDefaults.colors(checkedColor = OperaGreen, checkmarkColor = Color(0xFF080808)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = buildString {
                                append(track.artist.ifBlank { "Unknown artist" })
                                if (track.durationSec != null) {
                                    append(" · ")
                                    append(formatTimeSeconds(track.durationSec))
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (folderPickerOpen) {
        FolderPickerSheet(
            title = "Save downloads to",
            folders = folders,
            selectedFolderId = selectedFolderId,
            nullOptionLabel = "Downloads (Auto)",
            onSelect = { selectedFolderId = it },
            onDismiss = { folderPickerOpen = false },
            onCreateNewFolder = { newFolderOpen = true },
        )
    }

    if (newFolderOpen) {
        var name by remember { mutableStateOf("") }
        var creating by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        AlertDialog(
            onDismissRequest = { if (!creating) newFolderOpen = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("New download folder") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && !creating,
                    onClick = {
                        creating = true
                        val clean = name.trim()
                        newFolderOpen = false
                        scope.launch {
                            selectedFolderId = onCreateFolder(clean)
                        }
                    },
                ) { Text("Create", color = OperaGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(enabled = !creating, onClick = { newFolderOpen = false }) { Text("Cancel") }
            },
        )
    }
}
