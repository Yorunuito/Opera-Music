package com.yorunuito.operamusic.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.AppFolder
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.components.OperaCoverArt
import com.yorunuito.operamusic.ui.components.SongRow
import com.yorunuito.operamusic.ui.theme.OperaGreen
import java.io.File

@Composable
fun FoldersScreen(
    folders: List<AppFolder>,
    collages: Map<Long, List<Song>>,
    selectedFolderId: Long?,
    unorganizedOpen: Boolean,
    folderSongs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onOpenFolder: (Long?) -> Unit,
    onOpenUnorganized: () -> Unit,
    onCreateFolder: (String, Long?) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onMoveFolderOrder: (Long, Int) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onSetFolderCover: (Long, Uri) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
) {
    var createOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AppFolder?>(null) }
    var deleteTarget by remember { mutableStateOf<AppFolder?>(null) }
    var coverTargetId by remember { mutableStateOf<Long?>(null) }

    val pickFolderCover = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val fid = coverTargetId
        if (uri != null && fid != null) onSetFolderCover(fid, uri)
        coverTargetId = null
    }

    val currentFolder = folders.firstOrNull { it.id == selectedFolderId }
    val childFolders = remember(folders, selectedFolderId) {
        folders.filter { it.parentId == selectedFolderId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header / Breadcrumb
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentFolder != null || unorganizedOpen) {
                IconButton(onClick = { onOpenFolder(currentFolder?.parentId) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        unorganizedOpen -> "Unorganized"
                        currentFolder != null -> currentFolder.name
                        else -> "Folders"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currentFolder != null) {
                    Text(
                        text = "${folderSongs.size} songs · ${childFolders.size} subfolders",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (currentFolder != null) {
                IconButton(onClick = {
                    coverTargetId = currentFolder.id
                    try {
                        pickFolderCover.launch("*/*")
                    } catch (_: Throwable) {
                        coverTargetId = null
                    }
                }) {
                    Icon(Icons.Rounded.Image, contentDescription = "Set folder cover")
                }
                IconButton(onClick = { renameTarget = currentFolder }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename folder")
                }
                IconButton(onClick = { deleteTarget = currentFolder }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete folder")
                }
            }
            if (!unorganizedOpen) {
                IconButton(onClick = { createOpen = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New folder", tint = OperaGreen)
                }
            }
        }

        if (currentFolder == null && !unorganizedOpen) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "unorganized") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenUnorganized),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(40.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Unorganized", fontWeight = FontWeight.Bold)
                            Text("Songs without a folder", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(childFolders, key = { it.id }) { folder ->
                    FolderGridCard(
                        folder = folder,
                        samples = collages[folder.id].orEmpty(),
                        gamingMode = gamingMode,
                        resolveCover = resolveCover,
                        onClick = { onOpenFolder(folder.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 100.dp),
            ) {
                if (folderSongs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onPlayAll(folderSongs, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OperaGreen,
                                    contentColor = Color(0xFF0A0A0A),
                                ),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { onPlayAll(folderSongs, true) }) {
                                Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle")
                            }
                        }
                    }
                }

                if (childFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Subfolders",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }
                    items(childFolders, key = { "sub_${it.id}" }) { sub ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenFolder(sub.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = OperaGreen)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sub.totalSongCount} songs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onMoveFolderOrder(sub.id, -1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(onClick = { onMoveFolderOrder(sub.id, 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                }
                            }
                        }
                    }
                }

                items(folderSongs, key = { it.id }) { song ->
                    SongRow(
                        song = song,
                        coverFile = resolveCover(song.coverPath),
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying,
                        gamingMode = gamingMode,
                        onClick = { onPlaySong(song, folderSongs) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        onMore = { onSongMenu(song) },
                    )
                }
            }
        }
    }

    if (createOpen) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createOpen = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("New folder") },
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
                    onClick = {
                        if (name.isNotBlank()) onCreateFolder(name.trim(), selectedFolderId)
                        createOpen = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { createOpen = false }) { Text("Cancel") }
            },
        )
    }

    renameTarget?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Rename folder") },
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
                    onClick = {
                        if (name.isNotBlank()) onRenameFolder(target.id, name.trim())
                        renameTarget = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete folder?") },
            text = {
                Text("Delete “${target.name}” and any subfolders inside it? Songs inside will stay in your library under Unorganized.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(target.id)
                        deleteTarget = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FolderGridCard(
    folder: AppFolder,
    samples: List<Song>,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val ownCover = resolveCover(folder.coverPath)
                when {
                    ownCover != null -> {
                        OperaCoverArt(
                            coverFile = ownCover,
                            isVideo = folder.coverVideo == 1,
                            gamingMode = gamingMode,
                            contentDescription = folder.name,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 8.dp,
                        )
                    }
                    samples.isNotEmpty() -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.weight(1f)) {
                                OperaCoverArt(
                                    coverFile = samples.getOrNull(0)?.let { resolveCover(it.coverPath) },
                                    isVideo = false,
                                    gamingMode = gamingMode,
                                    contentDescription = null,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                    cornerRadius = 0.dp,
                                )
                                OperaCoverArt(
                                    coverFile = samples.getOrNull(1)?.let { resolveCover(it.coverPath) },
                                    isVideo = false,
                                    gamingMode = gamingMode,
                                    contentDescription = null,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                    cornerRadius = 0.dp,
                                )
                            }
                            Row(modifier = Modifier.weight(1f)) {
                                OperaCoverArt(
                                    coverFile = samples.getOrNull(2)?.let { resolveCover(it.coverPath) },
                                    isVideo = false,
                                    gamingMode = gamingMode,
                                    contentDescription = null,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                    cornerRadius = 0.dp,
                                )
                                OperaCoverArt(
                                    coverFile = samples.getOrNull(3)?.let { resolveCover(it.coverPath) },
                                    isVideo = false,
                                    gamingMode = gamingMode,
                                    contentDescription = null,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                    cornerRadius = 0.dp,
                                )
                            }
                        }
                    }
                    else -> {
                        Icon(Icons.Rounded.Folder, null, tint = OperaGreen, modifier = Modifier.size(40.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(folder.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${folder.totalSongCount} songs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
