package com.yorunuito.operamusic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // Appearance
        item {
            SettingsCard("Appearance") {
                Text("Theme", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.theme == mode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
        }

        // Performance / Gaming Mode
        item {
            SettingsCard("Performance & Gaming Mode") {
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
            SettingsCard("Playback") {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepeatMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.repeatMode == mode,
                            onClick = { onSetRepeat(mode) },
                            label = { Text(mode.name) },
                        )
                    }
                }
            }
        }

        // Local Music Scanner
        item {
            SettingsCard("Music Folders") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onScanDevice,
                        enabled = !scanProgress.active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OperaGreen,
                            contentColor = Color(0xFF0A0A0A),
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
                    LinearProgressIndicator(color = OperaGreen, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Scanning (${scanProgress.scanned}): ${scanProgress.currentFile}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (musicFolders.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    musicFolders.forEach { mf ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
            SettingsCard("Backup & Restore (Windows Compatible)") {
                Text(
                    text = "Import any .zip backup created on Windows Opera Music (remaps Windows paths automatically) or export your Android library as a compatible .zip.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onImportBackup,
                        enabled = !backupProgress.active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OperaGreen,
                            contentColor = Color(0xFF0A0A0A),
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
                }
                if (folders.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { scopePickerOpen = true },
                        enabled = !backupProgress.active,
                    ) {
                        Text("Export Selected Folders…")
                    }
                }
                if (backupProgress.active) {
                    Spacer(Modifier.height(10.dp))
                    if (backupProgress.total > 0) {
                        LinearProgressIndicator(
                            progress = { (backupProgress.processed.toFloat() / backupProgress.total).coerceIn(0f, 1f) },
                            color = OperaGreen,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(color = OperaGreen, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(backupProgress.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Bundled Downloader Engine
        item {
            SettingsCard("Downloader Engine") {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenYoutubeSignIn) {
                        Text("Sign in to YouTube")
                    }
                    OutlinedButton(onClick = onImportCookies) {
                        Text("cookies.txt")
                    }
                    if (hasYoutubeCookies) {
                        TextButton(onClick = onClearCookies) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        // About
        item {
            SettingsCard("About") {
                Text("Opera Music Android v2.0.0", fontWeight = FontWeight.Bold)
                Text(
                    text = "Author: ヨルヌイ|Yorunuito · License: GPL-3.0-only",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(Modifier.height(100.dp)) }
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
                Column(
                    modifier = Modifier
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    folders.forEach { f ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Checkbox(
                                checked = selectedIds.contains(f.id),
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + f.id else selectedIds - f.id
                                },
                            )
                            Text("${f.name} (${f.totalSongCount})")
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
                ) { Text("Export") }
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
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
