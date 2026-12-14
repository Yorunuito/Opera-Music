package com.yorunuito.operamusic.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.AppFolder
import com.yorunuito.operamusic.data.AppSettings
import com.yorunuito.operamusic.data.BackupProgress
import com.yorunuito.operamusic.data.MusicFolder
import com.yorunuito.operamusic.data.RepeatMode
import com.yorunuito.operamusic.data.ScanProgress
import com.yorunuito.operamusic.data.ThemeMode
import com.yorunuito.operamusic.ui.theme.OperaGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    folders: List<AppFolder>,
    musicFolders: List<MusicFolder>,
    scanProgress: ScanProgress,
    backupProgress: BackupProgress,
    onSetTheme: (ThemeMode) -> Unit,
    onSetGamingMode: (Boolean) -> Unit,
    onFreeMemory: () -> Unit,
    onSetShuffle: (Boolean) -> Unit,
    onSetRepeat: (RepeatMode) -> Unit,
    onScanDevice: () -> Unit,
    onPickCustomFolder: () -> Unit,
    onRemoveMusicFolder: (Long) -> Unit,
    onImportBackup: () -> Unit,
    onExportFullBackup: () -> Unit,
    onExportScopedBackup: (List<Long>) -> Unit,
    onUpdateEngine: () -> Unit,
    hasYoutubeCookies: Boolean,
    onOpenYoutubeSignIn: () -> Unit,
    onImportCookies: () -> Unit,
    onClearCookies: () -> Unit,
) {
    var scopePickerOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // Appearance
        item {
            SettingsCard(title = "Appearance", icon = Icons.Rounded.Palette) {
                Text("Theme", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.AutoAwesome
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        FilterChip(
                            selected = settings.theme == mode,
                            onClick = { onSetTheme(mode) },
                            leadingIcon = { Icon(icon, null, Modifier.size(16.dp)) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OperaGreen.copy(alpha = 0.2f),
                                selectedLabelColor = OperaGreen,
                                selectedLeadingIconColor = OperaGreen,
                            ),
                        )
                    }
                }
            }
        }

        // Performance / Gaming Mode
        item {
            val gmBorder by animateColorAsState(
                targetValue = if (settings.gamingMode) OperaGreen.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                animationSpec = tween(if (settings.gamingMode) 0 else 220),
                label = "gmBorder",
            )
            SettingsCard(
                title = "Performance & Gaming Mode",
                icon = Icons.Rounded.SportsEsports,
                borderColor = gmBorder,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Gaming Mode", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Disables animations, ambient glows, and video covers while shrinking SQLite & image RAM caches.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.gamingMode,
                        onCheckedChange = onSetGamingMode,
                        colors = SwitchDefaults.colors(checkedTrackColor = OperaGreen),
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onFreeMemory) {
                    Text("Free RAM now")
                }
            }
        }

        // Playback defaults
        item {
            SettingsCard(title = "Playback", icon = Icons.Rounded.PlayCircle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Shuffle by default", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = settings.shuffle,
                        onCheckedChange = onSetShuffle,
                        colors = SwitchDefaults.colors(checkedTrackColor = OperaGreen),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Repeat mode", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RepeatMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.repeatMode == mode,
                            onClick = { onSetRepeat(mode) },
                            label = { Text(mode.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OperaGreen.copy(alpha = 0.2f),
                                selectedLabelColor = OperaGreen,
                            ),
                        )
                    }
                }
            }
        }

        // Local Music Scanner
        item {
            SettingsCard(title = "Music Folders", icon = Icons.Rounded.Folder) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onScanDevice,
                        enabled = !scanProgress.active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OperaGreen,
                            contentColor = Color(0xFF080808),
                        ),
                    ) {
                        Text("Scan Device Music", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onPickCustomFolder,
                        enabled = !scanProgress.active,
                    ) {
                        Text("Pick Folder")
                    }
                }
                if (scanProgress.active) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        color = OperaGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Scanning (${scanProgress.scanned}): ${scanProgress.currentFile}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (musicFolders.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(Modifier.height(6.dp))
                    musicFolders.forEach { mf ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mf.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = mf.path,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onRemoveMusicFolder(mf.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore (Windows <-> Android compatible)
        item {
            SettingsCard(title = "Backup & Restore (Windows Compatible)", icon = Icons.Rounded.Backup) {
                Text(
                    text = "Import any .zip backup created on Windows Opera Music (remaps Windows paths automatically) or export your Android library as a compatible .zip.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onImportBackup,
                        enabled = !backupProgress.active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OperaGreen,
                            contentColor = Color(0xFF080808),
                        ),
                    ) {
                        Text("Import Backup", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onExportFullBackup,
                        enabled = !backupProgress.active,
                    ) {
                        Text("Export Full")
                    }
                    if (folders.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { scopePickerOpen = true },
                            enabled = !backupProgress.active,
                        ) {
                            Text("Export Folders…")
                        }
                    }
                }
                if (backupProgress.active) {
                    Spacer(Modifier.height(10.dp))
                    if (backupProgress.total > 0) {
                        val smoothBackup by animateFloatAsState(
                            targetValue = (backupProgress.processed.toFloat() / backupProgress.total).coerceIn(0f, 1f),
                            animationSpec = tween(if (settings.gamingMode) 0 else 220),
                            label = "backupProg",
                        )
                        LinearProgressIndicator(
                            progress = { smoothBackup },
                            color = OperaGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    } else {
                        LinearProgressIndicator(
                            color = OperaGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(backupProgress.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Bundled Downloader Engine
        item {
            SettingsCard(title = "Downloader Engine", icon = Icons.Rounded.Download) {
                Text(
                    text = "Built-in Python 3 + yt-dlp + FFmpeg are packaged inside Opera Music.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onUpdateEngine) {
                    Text("Check for yt-dlp update")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (hasYoutubeCookies) "YouTube cookies: Active ✓" else "YouTube cookies: Not signed in (needed if VPN triggers bot-check)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasYoutubeCookies) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onOpenYoutubeSignIn) {
                        Text("Sign in to YouTube")
                    }
                    OutlinedButton(onClick = onImportCookies) {
                        Text("cookies.txt")
                    }
                    if (hasYoutubeCookies) {
                        TextButton(onClick = onClearCookies) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // About
        item {
            SettingsCard(title = "About", icon = Icons.Rounded.Info) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OperaGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF080808),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Opera Music Android v2.0.0", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Author: ヨルヌイ|Yorunuito · License: GPL-3.0-only",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (scopePickerOpen) {
        var selectedIds by remember { mutableStateOf(setOf<Long>()) }
        AlertDialog(
            onDismissRequest = { scopePickerOpen = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Export selected folders") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { selectedIds = folders.map { it.id }.toSet() }) {
                            Text("Select all", color = OperaGreen)
                        }
                        TextButton(onClick = { selectedIds = emptySet() }) {
                            Text("Clear")
                        }
                    }
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        folders.forEach { f ->
                            val checked = selectedIds.contains(f.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - f.id else selectedIds + f.id
                                    }
                                    .padding(vertical = 2.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selectedIds = if (c) selectedIds + f.id else selectedIds - f.id
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = OperaGreen, checkmarkColor = Color(0xFF080808)),
                                )
                                Text(
                                    text = "${f.name} (${f.totalSongCount})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        scopePickerOpen = false
                        onExportScopedBackup(selectedIds.toList())
                    },
                ) { Text("Export", color = OperaGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { scopePickerOpen = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(OperaGreen.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = OperaGreen, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
