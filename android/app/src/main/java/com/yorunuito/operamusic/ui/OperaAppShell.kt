package com.yorunuito.operamusic.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.components.AnimatedFavoriteButton
import com.yorunuito.operamusic.ui.components.EditSongDialog
import com.yorunuito.operamusic.ui.components.FolderPickerSheet
import com.yorunuito.operamusic.ui.components.MiniPlayerBar
import com.yorunuito.operamusic.ui.components.NowPlayingContent
import com.yorunuito.operamusic.ui.components.OperaCoverArt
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

    val haptic = LocalHapticFeedback.current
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

    val currentFolder = folders.firstOrNull { it.id == selectedFolderId }
    val handleBack = tab != NavTab.HOME || nowPlayingOpen || (tab == NavTab.FOLDERS && (selectedFolderId != null || unorganizedOpen))
    BackHandler(enabled = handleBack) {
        when {
            nowPlayingOpen -> vm.setNowPlayingOpen(false)
            tab == NavTab.FOLDERS && (selectedFolderId != null || unorganizedOpen) -> {
                vm.openFolder(currentFolder?.parentId)
            }
            tab != NavTab.HOME -> vm.selectTab(NavTab.HOME)
        }
    }

    OperaMusicTheme(mode = settings.theme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 600.dp
            val showDockedNowPlaying = maxWidth >= 840.dp && nowPlayingOpen && playback.currentSong != null

            Scaffold(
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, OperaGreen.copy(alpha = 0.45f)),
                            shadowElevation = if (settings.gamingMode) 0.dp else 8.dp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(OperaGreen),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                bottomBar = {
                    if (!isTablet) {
                        Column(modifier = Modifier.navigationBarsPadding()) {
                            AnimatedVisibility(
                                visible = playback.currentSong != null,
                                enter = if (settings.gamingMode) EnterTransition.None else slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
                                exit = if (settings.gamingMode) ExitTransition.None else slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140)),
                            ) {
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
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                NavTab.entries.forEach { item ->
                                    val selected = tab == item
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (!settings.gamingMode && selected) 1.14f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "navIconScale",
                                    )
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.selectTab(item)
                                        },
                                        icon = {
                                            Icon(
                                                tabIcon(item),
                                                contentDescription = item.label,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = iconScale
                                                    scaleY = iconScale
                                                },
                                            )
                                        },
                                        label = {
                                            Text(
                                                item.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = OperaGreen,
                                            selectedTextColor = OperaGreen,
                                            indicatorColor = OperaGreen.copy(alpha = 0.16f),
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
                                    modifier = Modifier.padding(vertical = 12.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = "Opera Music",
                                        tint = OperaGreen,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            },
                        ) {
                            NavTab.entries.forEach { item ->
                                val selected = tab == item
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.selectTab(item)
                                    },
                                    icon = { Icon(tabIcon(item), contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OperaGreen,
                                        selectedTextColor = OperaGreen,
                                        indicatorColor = OperaGreen.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                if (settings.gamingMode) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val slideIn = slideInHorizontally(tween(200)) { if (forward) it / 8 else -it / 8 } + fadeIn(tween(200))
                                    val slideOut = slideOutHorizontally(tween(160)) { if (forward) -it / 10 else it / 10 } + fadeOut(tween(150))
                                    slideIn togetherWith slideOut
                                }
                            },
                            label = "tabTransition",
                        ) { activeTab ->
                            when (activeTab) {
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
                                    gamingMode = settings.gamingMode,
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
                        }

                        if (isTablet) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !showDockedNowPlaying && playback.currentSong != null,
                                enter = if (settings.gamingMode) EnterTransition.None else slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
                                exit = if (settings.gamingMode) ExitTransition.None else slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140)),
                                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                            ) {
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
                            modifier = Modifier.width(360.dp).fillMaxHeight(),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !showDockedNowPlaying && nowPlayingOpen && playback.currentSong != null,
                enter = if (settings.gamingMode) EnterTransition.None else slideInVertically(tween(260)) { it } + fadeIn(tween(180)),
                exit = if (settings.gamingMode) ExitTransition.None else slideOutVertically(tween(220)) { it } + fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize(),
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
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        songMenuTarget?.let { target ->
            val liveTarget = allSongs.firstOrNull { it.id == target.id } ?: target
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val transparentItem = ListItemDefaults.colors(containerColor = Color.Transparent)
            ModalBottomSheet(
                onDismissRequest = { songMenuTarget = null },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp)
                        .padding(bottom = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OperaCoverArt(
                            coverFile = vm.resolveCoverFile(liveTarget.coverPath),
                            isVideo = liveTarget.coverVideo == 1,
                            gamingMode = settings.gamingMode,
                            contentDescription = liveTarget.displayTitle,
                            modifier = Modifier.size(50.dp),
                            cornerRadius = 10.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveTarget.displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = liveTarget.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AnimatedFavoriteButton(
                            isFavorite = liveTarget.favorite == 1,
                            gamingMode = settings.gamingMode,
                            onClick = { vm.toggleFavorite(liveTarget) },
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    ActionSheetRow(
                        label = "Play next",
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        tint = OperaGreen,
                        colors = transparentItem,
                        onClick = {
                            vm.player.playNext(liveTarget)
                            songMenuTarget = null
                            vm.showToast("Playing next: ${liveTarget.displayTitle}")
                        },
                    )
                    ActionSheetRow(
                        label = "Add to queue",
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        tint = MaterialTheme.colorScheme.onSurface,
                        colors = transparentItem,
                        onClick = {
                            vm.player.addToQueue(liveTarget)
                            songMenuTarget = null
                            vm.showToast("Added to queue")
                        },
                    )
                    ActionSheetRow(
                        label = "Move to folder",
                        icon = Icons.Rounded.Folder,
                        tint = OperaGreen,
                        colors = transparentItem,
                        onClick = {
                            moveFolderTarget = liveTarget
                            songMenuTarget = null
                        },
                    )
                    ActionSheetRow(
                        label = "Edit title, artist, album & cover",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.onSurface,
                        colors = transparentItem,
                        onClick = {
                            editingSong = liveTarget
                            songMenuTarget = null
                        },
                    )
                    ActionSheetRow(
                        label = "Delete from library",
                        icon = Icons.Rounded.Delete,
                        tint = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        colors = transparentItem,
                        onClick = {
                            deleteSongConfirmTarget = liveTarget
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
                        Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteSongConfirmTarget = null }) { Text("Cancel") }
                },
            )
        }

        moveFolderTarget?.let { song ->
            FolderPickerSheet(
                title = "Move “${song.displayTitle}”",
                folders = folders,
                selectedFolderId = song.appFolderId,
                onSelect = { fid -> vm.moveSong(song.id, fid) },
                onDismiss = { moveFolderTarget = null },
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
                title = { Text("Backup restored", fontWeight = FontWeight.Bold) },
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
                    TextButton(onClick = vm::dismissRestoreSummary) {
                        Text("OK", color = OperaGreen, fontWeight = FontWeight.Bold)
                    }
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

@Composable
private fun ActionSheetRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    colors: androidx.compose.material3.ListItemColors,
    onClick: () -> Unit,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    ListItem(
        headlineContent = { Text(label, color = textColor, fontWeight = FontWeight.Medium) },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
        },
        colors = colors,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    )
}

private fun tabIcon(tab: NavTab): ImageVector = when (tab) {
    NavTab.HOME -> Icons.Rounded.Home
    NavTab.LIBRARY -> Icons.Rounded.LibraryMusic
    NavTab.FOLDERS -> Icons.Rounded.Folder
    NavTab.DOWNLOAD -> Icons.Rounded.Download
    NavTab.SETTINGS -> Icons.Rounded.Settings
}
