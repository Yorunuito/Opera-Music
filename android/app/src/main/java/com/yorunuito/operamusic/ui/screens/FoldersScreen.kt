package com.yorunuito.operamusic.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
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
import com.yorunuito.operamusic.ui.components.AmbientAuroraBackdrop
import com.yorunuito.operamusic.ui.components.OperaCoverArt
import com.yorunuito.operamusic.ui.components.OperaEmptyState
import com.yorunuito.operamusic.ui.components.SongRow
import com.yorunuito.operamusic.ui.components.pressScale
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
    var folderMenuExpanded by remember { mutableStateOf(false) }

    val pickFolderCover = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val fid = coverTargetId
        if (uri != null && fid != null) onSetFolderCover(fid, uri)
        coverTargetId = null
    }

    val currentFolder = folders.firstOrNull { it.id == selectedFolderId }
    val childFolders = remember(folders, selectedFolderId) {
        folders.filter { it.parentId == selectedFolderId }
    }
    val breadcrumbs = remember(folders, selectedFolderId) {
        val byId = folders.associateBy { it.id }
        val chain = mutableListOf<AppFolder>()
        var cursor = selectedFolderId?.let { byId[it] }
        val seen = mutableSetOf<Long>()
        while (cursor != null && seen.add(cursor.id)) {
            chain += cursor
            cursor = cursor.parentId?.let { byId[it] }
        }
        chain.reversed()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentFolder != null || unorganizedOpen) {
                IconButton(onClick = { onOpenFolder(currentFolder?.parentId) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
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
                if (currentFolder == null && !unorganizedOpen) {
                    Text(
                        text = "${folders.size} total folders",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!unorganizedOpen) {
                IconButton(onClick = { createOpen = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New folder", tint = OperaGreen)
                }
            }
            if (currentFolder != null) {
                Box {
                    IconButton(onClick = { folderMenuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Folder actions")
                    }
                    DropdownMenu(
                        expanded = folderMenuExpanded,
                        onDismissRequest = { folderMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Set cover") },
                            leadingIcon = { Icon(Icons.Rounded.Image, null) },
                            onClick = {
                                folderMenuExpanded = false
                                coverTargetId = currentFolder.id
                                try {
                                    pickFolderCover.launch("*/*")
                                } catch (_: Throwable) {
                                    coverTargetId = null
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename folder") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = {
                                folderMenuExpanded = false
                                renameTarget = currentFolder
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete folder", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                folderMenuExpanded = false
                                deleteTarget = currentFolder
                            },
                        )
                    }
                }
            }
        }

        if (breadcrumbs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = OperaGreen.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenFolder(null) },
                ) {
                    Text(
                        text = "Folders",
                        style = MaterialTheme.typography.labelMedium,
                        color = OperaGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                breadcrumbs.forEachIndexed { idx, crumb ->
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    val isLast = idx == breadcrumbs.lastIndex
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLast) MaterialTheme.colorScheme.surfaceContainerHigh else OperaGreen.copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isLast) { onOpenFolder(crumb.id) },
                    ) {
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            color = if (isLast) MaterialTheme.colorScheme.onSurface else OperaGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        if (currentFolder == null && !unorganizedOpen) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "unorganized") {
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interaction, gamingMode)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(interactionSource = interaction, indication = ripple(), onClick = onOpenUnorganized),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(40.dp), tint = OperaGreen)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Unorganized", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Songs without a folder", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (currentFolder != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AmbientAuroraBackdrop(
                                    isPlaying = isPlaying,
                                    gamingMode = gamingMode,
                                    modifier = Modifier.matchParentSize(),
                                )
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FolderVisualArt(
                                            folder = currentFolder,
                                            samples = collages[currentFolder.id].orEmpty(),
                                            gamingMode = gamingMode,
                                            resolveCover = resolveCover,
                                            modifier = Modifier.size(76.dp),
                                            cornerRadius = 12.dp,
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentFolder.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${folderSongs.size} songs · ${childFolders.size} subfolders",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (folderSongs.isNotEmpty()) {
                                        val playInt = remember { MutableInteractionSource() }
                                        val shufInt = remember { MutableInteractionSource() }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Button(
                                                onClick = { onPlayAll(folderSongs, false) },
                                                interactionSource = playInt,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = OperaGreen,
                                                    contentColor = Color(0xFF080808),
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .pressScale(playInt, gamingMode, pressedScale = 0.97f),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Play", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { onPlayAll(folderSongs, true) },
                                                interactionSource = shufInt,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .pressScale(shufInt, gamingMode, pressedScale = 0.97f),
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Shuffle")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (folderSongs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onPlayAll(folderSongs, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OperaGreen,
                                    contentColor = Color(0xFF080808),
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onPlayAll(folderSongs, true) },
                                modifier = Modifier.weight(1f),
                            ) {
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
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .pressScale(interaction, gamingMode, pressedScale = 0.98f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(interactionSource = interaction, indication = ripple()) { onOpenFolder(sub.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(OperaGreen.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Folder, null, tint = OperaGreen, modifier = Modifier.size(20.dp))
                                }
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

                if (folderSongs.isEmpty() && childFolders.isEmpty()) {
                    item {
                        OperaEmptyState(
                            icon = Icons.Rounded.CreateNewFolder,
                            title = "This folder is empty",
                            subtitle = "Move songs here from Library or tap + above to create a subfolder.",
                            primaryLabel = if (!unorganizedOpen) "New subfolder" else null,
                            onPrimary = if (!unorganizedOpen) ({ createOpen = true }) else null,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                } else {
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
                ) { Text("Create", color = OperaGreen, fontWeight = FontWeight.Bold) }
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
                ) { Text("Save", color = OperaGreen, fontWeight = FontWeight.Bold) }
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
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FolderVisualArt(
    folder: AppFolder,
    samples: List<Song>,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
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
                    cornerRadius = cornerRadius,
                )
            }
            samples.isNotEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    ) {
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
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    ) {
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
}

@Composable
private fun FolderGridCard(
    folder: AppFolder,
    samples: List<Song>,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, gamingMode)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box {
                FolderVisualArt(
                    folder = folder,
                    samples = samples,
                    gamingMode = gamingMode,
                    resolveCover = resolveCover,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    cornerRadius = 10.dp,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "${folder.totalSongCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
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
