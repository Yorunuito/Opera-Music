package com.yorunuito.operamusic.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.components.EditSongDialog
import com.yorunuito.operamusic.ui.components.MiniPlayerBar
import com.yorunuito.operamusic.ui.components.NowPlayingContent
import com.yorunuito.operamusic.ui.components.QueueBottomSheet
import com.yorunuito.operamusic.ui.components.YoutubeSignInDialog
import com.yorunuito.operamusic.ui.screens.DownloadScreen
import com.yorunuito.operamusic.ui.screens.FoldersScreen
import com.yorunuito.operamusic.ui.screens.HomeScreen
import com.yorunuito.operamusic.ui.screens.LibraryScreen
import com.yorunuito.operamusic.ui.screens.SettingsScreen
import com.yorunuito.operamusic.ui.theme.OperaGreen
import com.yorunuito.operamusic.ui.theme.OperaMusicTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperaAppShell(
    vm: OperaViewModel,
    onRequestScanPermission: (onGranted: () -> Unit) -> Unit,
) {
    val tab by vm.tab.collectAsState()
    val settings by vm.settings.collectAsState()
    val playback by vm.playbackState.collectAsState()
    val homeFeed by vm.homeFeed.collectAsState()
    val allSongs by vm.allSongs.collectAsState()
    val folders by vm.folders.collectAsState()
    val collages by vm.folderCollages.collectAsState()
    val musicFolders by vm.musicFolders.collectAsState()
    val selectedFolderId by vm.selectedFolderId.collectAsState()
    val unorganizedOpen by vm.unorganizedOpen.collectAsState()
    val folderSongs by vm.folderSongs.collectAsState()
    val scanProgress by vm.scanProgress.collectAsState()
    val backupProgress by vm.backupProgress.collectAsState()
    val downloadInput by vm.downloadInput.collectAsState()
    val resolving by vm.resolving.collectAsState()
    val resolved by vm.resolved.collectAsState()
    val downloadState by vm.downloadState.collectAsState()
    val nowPlayingOpen by vm.nowPlayingOpen.collectAsState()
    val toastMsg by vm.toast.collectAsState()
    val restoreSummary by vm.restoreSummary.collectAsState()
    val hasYoutubeCookies by vm.hasYoutubeCookies.collectAsState()
    val needsYoutubeSignIn by vm.needsYoutubeSignIn.collectAsState()

    var songMenuTarget by remember { mutableStateOf<Song?>(null) }
    var moveFolderTarget by remember { mutableStateOf<Song?>(null) }
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var deleteSongConfirmTarget by remember { mutableStateOf<Song?>(null) }
    var queueOpen by remember { mutableStateOf(false) }
    var pendingExportScope by remember { mutableStateOf<List<Long>?>(null) }
    var youtubeSignInOpen by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val msg = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) vm.importBackup(uri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri: Uri? ->
        if (uri != null) vm.exportBackup(uri, pendingExportScope)
        pendingExportScope = null
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) vm.scanCustomFolder(uri)
    }

    val importCookiesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) vm.importCookiesFile(uri)
    }

    val triggerScanDevice = {
        try {
            onRequestScanPermission { vm.scanDeviceMusic() }
        } catch (t: Throwable) {
            vm.showToast("Permission error: ${t.message ?: "Unavailable"}")
        }
    }

    fun safeLaunchPicker(action: () -> Unit) {
        try {
            action()
        } catch (t: Throwable) {
            vm.showToast("Could not open file picker: ${t.message ?: "Unavailable"}")
        }
    }

    OperaMusicTheme(mode = settings.theme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 600.dp
            val showDockedNowPlaying = maxWidth >= 840.dp && nowPlayingOpen && playback.currentSong != null

            Scaffold(
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                bottomBar = {
                    if (!isTablet) {
                        Column {
                            if (playback.currentSong != null) {
                                MiniPlayerBar(
                                    playback = playback,
                                    coverFile = vm.resolveCoverFile(playback.currentSong?.coverPath),
                                    gamingMode = settings.gamingMode,
                                    onOpenNowPlaying = { vm.setNowPlayingOpen(true) },
                                    onTogglePlay = { vm.player.togglePlay() },
                                    onPrev = { vm.player.prev() },
                                    onNext = { vm.player.next() },
                                    onToggleFavorite = {
                                        playback.currentSong?.let { vm.toggleFavorite(it) }
                                    },
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                NavTab.entries.forEach { item ->
                                    NavigationBarItem(
                                        selected = tab == item,
                                        onClick = { vm.selectTab(item) },
                                        icon = { Icon(tabIcon(item), contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = OperaGreen,
                                            selectedTextColor = OperaGreen,
                                            indicatorColor = OperaGreen.copy(alpha = 0.14f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isTablet) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = "Opera Music",
                                        tint = OperaGreen,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            },
                        ) {
                            NavTab.entries.forEach { item ->
                                NavigationRailItem(
                                    selected = tab == item,
                                    onClick = { vm.selectTab(item) },
                                    icon = { Icon(tabIcon(item), contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OperaGreen,
                                        selectedTextColor = OperaGreen,
                                        indicatorColor = OperaGreen.copy(alpha = 0.14f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                feed = homeFeed,
                                gamingMode = settings.gamingMode,
                                resolveCover = vm::resolveCoverFile,
                                onPlaySong = vm::playSong,
                                onOpenFolder = { fid -> vm.openFolder(fid) },
                                onNavigate = vm::selectTab,
                                onScanDevice = triggerScanDevice,
                                onImportBackup = {
                                    safeLaunchPicker {
                                        importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                    }
                                },
                                onToggleGaming = { vm.setGamingMode(!settings.gamingMode) },
                            )
                            NavTab.LIBRARY -> LibraryScreen(
                                songs = allSongs,
                                currentSongId = playback.currentSong?.id,
                                isPlaying = playback.isPlaying,
                                gamingMode = settings.gamingMode,
                                resolveCover = vm::resolveCoverFile,
                                onPlaySong = vm::playSong,
                                onPlayAll = vm.player::playAll,
                                onToggleFavorite = vm::toggleFavorite,
                                onSongMenu = { songMenuTarget = it },
                            )
                            NavTab.FOLDERS -> FoldersScreen(
                                folders = folders,
                                collages = collages,
                                selectedFolderId = selectedFolderId,
                                unorganizedOpen = unorganizedOpen,
                                folderSongs = folderSongs,
                                currentSongId = playback.currentSong?.id,
                                isPlaying = playback.isPlaying,
                                gamingMode = settings.gamingMode,
                                resolveCover = vm::resolveCoverFile,
                                onOpenFolder = vm::openFolder,
                                onOpenUnorganized = vm::openUnorganizedFolder,
                                onCreateFolder = vm::createFolder,
                                onRenameFolder = vm::renameFolder,
                                onMoveFolderOrder = vm::moveFolderOrder,
                                onDeleteFolder = vm::deleteFolder,
                                onSetFolderCover = vm::setFolderCover,
                                onPlaySong = vm::playSong,
                                onPlayAll = vm.player::playAll,
                                onToggleFavorite = vm::toggleFavorite,
                                onSongMenu = { songMenuTarget = it },
                            )
                            NavTab.DOWNLOAD -> DownloadScreen(
                                input = downloadInput,
                                resolving = resolving,
                                resolved = resolved,
                                downloadState = downloadState,
                                folders = folders,
                                hasYoutubeCookies = hasYoutubeCookies,
                                needsYoutubeSignIn = needsYoutubeSignIn,
                                onInputChange = vm::setDownloadInput,
                                onResolve = { vm.resolveDownloadInput() },
                                onToggleTrack = vm::toggleTrackSelected,
                                onSelectAll = vm::setAllTracksSelected,
                                onStartDownload = vm::startSelectedDownload,
                                onCancelDownload = { vm.downloadManager.cancelDownload() },
                                onCancelResolve = vm::cancelResolve,
                                onClearSession = vm::clearDownloadSession,
                                onCreateFolder = vm::createFolderAndReturnId,
                                onOpenYoutubeSignIn = { youtubeSignInOpen = true },
                                onImportCookies = {
                                    safeLaunchPicker {
                                        importCookiesLauncher.launch(arrayOf("text/plain", "*/*"))
                                    }
                                },
                            )
                            NavTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                folders = folders,
                                musicFolders = musicFolders,
                                scanProgress = scanProgress,
                                backupProgress = backupProgress,
                                onSetTheme = vm::setTheme,
                                onSetGamingMode = vm::setGamingMode,
                                onFreeMemory = vm::freeMemoryNow,
                                onSetShuffle = vm::setDefaultShuffle,
                                onSetRepeat = vm::setDefaultRepeat,
                                onScanDevice = triggerScanDevice,
                                onPickCustomFolder = { safeLaunchPicker { pickFolderLauncher.launch(null) } },
                                onRemoveMusicFolder = vm::removeMusicFolder,
                                onImportBackup = {
                                    safeLaunchPicker {
                                        importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                    }
                                },
                                onExportFullBackup = {
                                    safeLaunchPicker {
                                        pendingExportScope = null
                                        exportBackupLauncher.launch("opera-music-backup.zip")
                                    }
                                },
                                onExportScopedBackup = { ids ->
                                    safeLaunchPicker {
                                        pendingExportScope = ids
                                        exportBackupLauncher.launch("opera-music-folders-backup.zip")
                                    }
                                },
                                onUpdateEngine = vm::updateDownloaderEngine,
                                hasYoutubeCookies = hasYoutubeCookies,
                                onOpenYoutubeSignIn = { youtubeSignInOpen = true },
                                onImportCookies = {
                                    safeLaunchPicker {
                                        importCookiesLauncher.launch(arrayOf("text/plain", "*/*"))
                                    }
                                },
                                onClearCookies = vm::clearYoutubeCookies,
                            )
                        }

                        if (isTablet && !showDockedNowPlaying && playback.currentSong != null) {
                            MiniPlayerBar(
                                playback = playback,
                                coverFile = vm.resolveCoverFile(playback.currentSong?.coverPath),
                                gamingMode = settings.gamingMode,
                                onOpenNowPlaying = { vm.setNowPlayingOpen(true) },
                                onTogglePlay = { vm.player.togglePlay() },
                                onPrev = { vm.player.prev() },
                                onNext = { vm.player.next() },
                                onToggleFavorite = {
                                    playback.currentSong?.let { vm.toggleFavorite(it) }
                                },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }

                    if (showDockedNowPlaying) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                        NowPlayingContent(
                            playback = playback,
                            coverFile = vm.resolveCoverFile(playback.currentSong?.coverPath),
                            folders = folders,
                            gamingMode = settings.gamingMode,
                            isDockedSidePanel = true,
                            onClose = { vm.setNowPlayingOpen(false) },
                            onTogglePlay = { vm.player.togglePlay() },
                            onPrev = { vm.player.prev() },
                            onNext = { vm.player.next() },
                            onSeekTo = { vm.player.seekTo(it) },
                            onSeekBy = { vm.player.seekBy(it) },
                            onToggleShuffle = { vm.player.toggleShuffle() },
                            onCycleRepeat = { vm.player.cycleRepeat() },
                            onToggleFavorite = { playback.currentSong?.let { vm.toggleFavorite(it) } },
                            onOpenQueue = { queueOpen = true },
                            onMoveToFolder = { fid ->
                                playback.currentSong?.let { vm.moveSong(it.id, fid) }
                            },
                            onEditSong = { editingSong = it },
                            modifier = Modifier.width(340.dp).fillMaxHeight(),
                        )
                    }
                }
            }

            if (!showDockedNowPlaying && nowPlayingOpen && playback.currentSong != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { vm.setNowPlayingOpen(false) },
                    sheetState = sheetState,
                    dragHandle = null,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    NowPlayingContent(
                        playback = playback,
                        coverFile = vm.resolveCoverFile(playback.currentSong?.coverPath),
                        folders = folders,
                        gamingMode = settings.gamingMode,
                        isDockedSidePanel = false,
                        onClose = { vm.setNowPlayingOpen(false) },
                        onTogglePlay = { vm.player.togglePlay() },
                        onPrev = { vm.player.prev() },
                        onNext = { vm.player.next() },
                        onSeekTo = { vm.player.seekTo(it) },
                        onSeekBy = { vm.player.seekBy(it) },
                        onToggleShuffle = { vm.player.toggleShuffle() },
                        onCycleRepeat = { vm.player.cycleRepeat() },
                        onToggleFavorite = { playback.currentSong?.let { vm.toggleFavorite(it) } },
                        onOpenQueue = { queueOpen = true },
                        onMoveToFolder = { fid ->
                            playback.currentSong?.let { vm.moveSong(it.id, fid) }
                        },
                        onEditSong = { editingSong = it },
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.95f),
                    )
                }
            }
        }

        songMenuTarget?.let { target ->
            val transparentItem = ListItemDefaults.colors(containerColor = Color.Transparent)
            ModalBottomSheet(
                onDismissRequest = { songMenuTarget = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(modifier = Modifier.padding(bottom = 24.dp)) {
                    ListItem(
                        headlineContent = { Text("Play next") },
                        leadingContent = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null) },
                        colors = transparentItem,
                        modifier = Modifier.clickable {
                            vm.player.playNext(target)
                            songMenuTarget = null
                            vm.showToast("Playing next: ${target.displayTitle}")
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Add to queue") },
                        leadingContent = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        colors = transparentItem,
                        modifier = Modifier.clickable {
                            vm.player.addToQueue(target)
                            songMenuTarget = null
                            vm.showToast("Added to queue")
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Move to folder") },
                        leadingContent = { Icon(Icons.Rounded.Folder, null) },
                        colors = transparentItem,
                        modifier = Modifier.clickable {
                            moveFolderTarget = target
                            songMenuTarget = null
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Edit title, artist, album & cover") },
                        leadingContent = { Icon(Icons.Rounded.Edit, null) },
                        colors = transparentItem,
                        modifier = Modifier.clickable {
                            editingSong = target
                            songMenuTarget = null
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Delete from library", color = MaterialTheme.colorScheme.error) },
                        leadingContent = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        colors = transparentItem,
                        modifier = Modifier.clickable {
                            deleteSongConfirmTarget = target
                            songMenuTarget = null
                        },
                    )
                }
            }
        }

        deleteSongConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteSongConfirmTarget = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                title = { Text("Delete song?") },
                text = { Text("Remove “${target.displayTitle}” from your Opera Music library?") },
                confirmButton = {
                    TextButton(onClick = {
                        vm.deleteSong(target)
                        deleteSongConfirmTarget = null
                    }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteSongConfirmTarget = null }) { Text("Cancel") }
                },
            )
        }

        moveFolderTarget?.let { song ->
            val transparentItem = ListItemDefaults.colors(containerColor = Color.Transparent)
            AlertDialog(
                onDismissRequest = { moveFolderTarget = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                title = { Text("Move “${song.displayTitle}”") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        ListItem(
                            headlineContent = { Text("No folder (Unorganized)") },
                            colors = transparentItem,
                            modifier = Modifier.clickable {
                                vm.moveSong(song.id, null)
                                moveFolderTarget = null
                            },
                        )
                        folders.forEach { f ->
                            ListItem(
                                headlineContent = { Text(f.name) },
                                leadingContent = { Icon(Icons.Rounded.Folder, null, tint = OperaGreen) },
                                colors = transparentItem,
                                modifier = Modifier.clickable {
                                    vm.moveSong(song.id, f.id)
                                    moveFolderTarget = null
                                },
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { moveFolderTarget = null }) { Text("Close") }
                },
            )
        }

        editingSong?.let { song ->
            EditSongDialog(
                song = song,
                folders = folders,
                onDismiss = { editingSong = null },
                onSave = { title, artist, album, folderId, coverUri ->
                    vm.updateSongMetadata(song.id, title, artist, album, folderId, coverUri)
                },
            )
        }

        if (queueOpen) {
            QueueBottomSheet(
                playback = playback,
                gamingMode = settings.gamingMode,
                resolveCover = vm::resolveCoverFile,
                onJumpTo = { idx ->
                    vm.player.jumpToQueueIndex(idx)
                    queueOpen = false
                },
                onMove = { from, to -> vm.player.moveQueueItem(from, to) },
                onRemove = { idx -> vm.player.removeFromQueue(idx) },
                onDismiss = { queueOpen = false },
            )
        }

        restoreSummary?.let { summary ->
            AlertDialog(
                onDismissRequest = vm::dismissRestoreSummary,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                title = { Text("Backup restored") },
                text = {
                    Text(
                        buildString {
                            append("Imported ${summary.songs} songs and ${summary.folders} folders.\n")
                            append("Covers: ${summary.covers} · Audio files: ${summary.downloads}\n")
                            if (summary.remapped > 0) {
                                append("Remapped ${summary.remapped} Windows/external paths to Android.")
                            }
                            if (!summary.note.isNullOrBlank()) {
                                append("\n\n${summary.note}")
                            }
                        },
                    )
                },
                confirmButton = {
                    TextButton(onClick = vm::dismissRestoreSummary) { Text("OK") }
                },
            )
        }

        if (youtubeSignInOpen) {
            YoutubeSignInDialog(
                onSaveCookies = { netscape -> vm.saveYoutubeCookies(netscape) },
                onDismiss = { youtubeSignInOpen = false },
            )
        }
    }
}

private fun tabIcon(tab: NavTab): ImageVector = when (tab) {
    NavTab.HOME -> Icons.Rounded.Home
    NavTab.LIBRARY -> Icons.Rounded.LibraryMusic
    NavTab.FOLDERS -> Icons.Rounded.Folder
    NavTab.DOWNLOAD -> Icons.Rounded.Download
    NavTab.SETTINGS -> Icons.Rounded.Settings
}
