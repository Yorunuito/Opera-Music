package com.yorunuito.operamusic.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.yorunuito.operamusic.OperaMusicApp
import com.yorunuito.operamusic.data.AppFolder
import com.yorunuito.operamusic.data.AppSettings
import com.yorunuito.operamusic.data.BackupProgress
import com.yorunuito.operamusic.data.FolderNode
import com.yorunuito.operamusic.data.MusicFolder
import com.yorunuito.operamusic.data.RepeatMode
import com.yorunuito.operamusic.data.ResolvedCollection
import com.yorunuito.operamusic.data.RestoreSummary
import com.yorunuito.operamusic.data.ScanProgress
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.data.SongOrder
import com.yorunuito.operamusic.data.ThemeMode
import com.yorunuito.operamusic.downloader.CookieHelper
import com.yorunuito.operamusic.downloader.YoutubeSignInRequiredException
import com.yorunuito.operamusic.player.PlaybackUiState
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext

enum class NavTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    FOLDERS("Folders"),
    DOWNLOAD("Download"),
    SETTINGS("Settings"),
}

data class HomeFeed(
    val rootFolders: List<FolderNode> = emptyList(),
    val recent: List<Song> = emptyList(),
    val played: List<Song> = emptyList(),
    val topPlayed: List<Song> = emptyList(),
    val liked: List<Song> = emptyList(),
    val totalSongs: Int = 0,
)

class OperaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as OperaMusicApp
    val paths = app.paths
    val repository = app.repository
    val player = app.player
    val scanner = app.scanner
    val backupManager = app.backupManager
    val downloadManager = app.downloadManager

    val playbackState: StateFlow<PlaybackUiState> = player.state
    val scanProgress: StateFlow<ScanProgress> = scanner.progress
    val backupProgress: StateFlow<BackupProgress> = backupManager.progress
    val downloadState = downloadManager.state

    private val _tab = MutableStateFlow(NavTab.HOME)
    val tab: StateFlow<NavTab> = _tab

    private val _settings = MutableStateFlow(repository.getSettings())
    val settings: StateFlow<AppSettings> = _settings

    private val _homeFeed = MutableStateFlow(HomeFeed())
    val homeFeed: StateFlow<HomeFeed> = _homeFeed

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs

    private val _folders = MutableStateFlow<List<AppFolder>>(emptyList())
    val folders: StateFlow<List<AppFolder>> = _folders

    private val _folderCollages = MutableStateFlow<Map<Long, List<Song>>>(emptyMap())
    val folderCollages: StateFlow<Map<Long, List<Song>>> = _folderCollages

    private val _musicFolders = MutableStateFlow<List<MusicFolder>>(emptyList())
    val musicFolders: StateFlow<List<MusicFolder>> = _musicFolders

    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    val selectedFolderId: StateFlow<Long?> = _selectedFolderId

    private val _unorganizedOpen = MutableStateFlow(false)
    val unorganizedOpen: StateFlow<Boolean> = _unorganizedOpen

    private val _folderSongs = MutableStateFlow<List<Song>>(emptyList())
    val folderSongs: StateFlow<List<Song>> = _folderSongs

    private val _nowPlayingOpen = MutableStateFlow(false)
    val nowPlayingOpen: StateFlow<Boolean> = _nowPlayingOpen

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast

    private val _downloadInput = MutableStateFlow("")
    val downloadInput: StateFlow<String> = _downloadInput

    private val _resolving = MutableStateFlow(false)
    val resolving: StateFlow<Boolean> = _resolving

    private val _resolved = MutableStateFlow<ResolvedCollection?>(null)
    val resolved: StateFlow<ResolvedCollection?> = _resolved

    private val _restoreSummary = MutableStateFlow<RestoreSummary?>(null)
    val restoreSummary: StateFlow<RestoreSummary?> = _restoreSummary

    private val _hasYoutubeCookies = MutableStateFlow(paths.cookiesFile.exists() && paths.cookiesFile.length() > 0L)
    val hasYoutubeCookies: StateFlow<Boolean> = _hasYoutubeCookies

    private val _needsYoutubeSignIn = MutableStateFlow(false)
    val needsYoutubeSignIn: StateFlow<Boolean> = _needsYoutubeSignIn

    private var resolveJob: Job? = null

    private val errHandler = CoroutineExceptionHandler { _, throwable ->
        _toast.value = "Error: ${throwable.message ?: throwable::class.java.simpleName}"
    }

    private fun safeLaunch(
        context: CoroutineContext = Dispatchers.Main.immediate,
        block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit,
    ) = viewModelScope.launch(context + errHandler, block = block)

    init {
        app.database.applyPerformanceProfile(_settings.value.gamingMode)
        refreshAll()
        viewModelScope.launch {
            app.historyEvents.collect { refreshHome() }
        }
        viewModelScope.launch {
            app.libraryEvents.collect { refreshAll() }
        }
        viewModelScope.launch {
            app.errorEvents.collect { msg -> _toast.value = msg }
        }
    }

    fun selectTab(next: NavTab) {
        _tab.value = next
    }

    fun setNowPlayingOpen(open: Boolean) {
        _nowPlayingOpen.value = open
    }

    fun clearToast() {
        _toast.value = null
    }

    fun showToast(msg: String) {
        _toast.value = msg
    }

    fun dismissRestoreSummary() {
        _restoreSummary.value = null
    }

    fun refreshAll() {
        safeLaunch(Dispatchers.IO) {
            val songs = repository.listSongs(order = SongOrder.MANUAL)
            val allFolders = repository.listAppFolders()
            val collages = repository.getFolderCollages(allFolders.map { it.id })
            val mFolders = repository.listMusicFolders()
            val currentSettings = repository.getSettings()
            _allSongs.value = songs
            _folders.value = allFolders
            _folderCollages.value = collages
            _musicFolders.value = mFolders
            _settings.value = currentSettings
            loadFolderSongsLocked()
            refreshHomeLocked()
        }
    }

    fun refreshHome() {
        safeLaunch(Dispatchers.IO) {
            refreshHomeLocked()
        }
    }

    private fun refreshHomeLocked() {
        _homeFeed.value = HomeFeed(
            rootFolders = repository.getFolderTree(),
            recent = repository.listSongs(order = SongOrder.RECENT, limit = 12),
            played = repository.listSongs(order = SongOrder.PLAYED, limit = 12),
            topPlayed = repository.listSongs(order = SongOrder.PLAYS, limit = 12),
            liked = repository.listSongs(favoriteOnly = true, limit = 10),
            totalSongs = repository.countSongs(),
        )
    }

    private fun loadFolderSongsLocked() {
        val fid = _selectedFolderId.value
        _folderSongs.value = when {
            _unorganizedOpen.value -> repository.listSongs(unorganizedOnly = true)
            fid != null -> repository.listSongs(appFolderId = fid)
            else -> emptyList()
        }
    }

    fun openFolder(folderId: Long?) {
        _unorganizedOpen.value = false
        _selectedFolderId.value = folderId
        _tab.value = NavTab.FOLDERS
        safeLaunch(Dispatchers.IO) { loadFolderSongsLocked() }
    }

    fun openUnorganizedFolder() {
        _selectedFolderId.value = null
        _unorganizedOpen.value = true
        _tab.value = NavTab.FOLDERS
        safeLaunch(Dispatchers.IO) { loadFolderSongsLocked() }
    }

    fun playSong(song: Song, list: List<Song>) {
        player.playSong(song, list)
    }

    fun toggleFavorite(song: Song) {
        safeLaunch(Dispatchers.IO) {
            val updated = repository.toggleFavorite(song.id) ?: return@safeLaunch
            player.refreshSongInQueue(updated)
            refreshAll()
        }
    }

    fun moveSong(songId: Long, folderId: Long?) {
        safeLaunch(Dispatchers.IO) {
            val updated = repository.moveSong(songId, folderId) ?: return@safeLaunch
            player.refreshSongInQueue(updated)
            refreshAll()
            _toast.value = "Moved “${updated.displayTitle}”"
        }
    }

    private fun readBoundedBytes(uri: Uri, maxBytes: Int = 15 * 1024 * 1024): ByteArray? {
        app.contentResolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val r = input.read(buf)
                if (r <= 0) break
                total += r
                if (total > maxBytes) {
                    _toast.value = "Selected file is too large (max 15 MB)"
                    return null
                }
                out.write(buf, 0, r)
            }
            return out.toByteArray()
        }
        return null
    }

    fun updateSongMetadata(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        folderId: Long?,
        newCoverUri: Uri?,
    ) {
        safeLaunch(Dispatchers.IO) {
            var updated = repository.updateSongMetadata(songId, title, artist, album, folderId)
            if (newCoverUri != null) {
                val bytes = readBoundedBytes(newCoverUri)
                if (bytes != null && bytes.isNotEmpty()) {
                    val mime = app.contentResolver.getType(newCoverUri) ?: ""
                    val isVideo = mime.contains("mp4", ignoreCase = true)
                    val ext = if (isVideo) "mp4" else com.yorunuito.operamusic.data.LocalScanner.sniffImageExt(bytes)
                    repository.saveSongCover(songId, bytes, ext, isVideo = isVideo)
                    updated = repository.getSong(songId)
                }
            }
            if (updated != null) {
                player.refreshSongInQueue(updated)
            }
            refreshAll()
            _toast.value = "Song updated"
        }
    }

    fun deleteSong(song: Song) {
        safeLaunch(Dispatchers.IO) {
            repository.deleteSong(song.id)
            player.removeSongFromQueueById(song.id)
            refreshAll()
            _toast.value = "Deleted “${song.displayTitle}”"
        }
    }

    fun createFolder(name: String, parentId: Long?) {
        safeLaunch(Dispatchers.IO) {
            val created = repository.createAppFolder(name, parentId)
            refreshAll()
            _toast.value = "Created folder “${created.name}”"
        }
    }

    fun renameFolder(id: Long, name: String) {
        safeLaunch(Dispatchers.IO) {
            repository.renameAppFolder(id, name)
            refreshAll()
        }
    }

    fun moveFolderOrder(folderId: Long, delta: Int) {
        safeLaunch(Dispatchers.IO) {
            val all = repository.listAppFolders()
            val target = all.firstOrNull { it.id == folderId } ?: return@safeLaunch
            val siblings = all.filter { it.parentId == target.parentId }.toMutableList()
            val idx = siblings.indexOfFirst { it.id == folderId }
            val nextIdx = idx + delta
            if (idx < 0 || nextIdx !in siblings.indices) return@safeLaunch
            val item = siblings.removeAt(idx)
            siblings.add(nextIdx, item)
            repository.reorderAppFolders(siblings.map { it.id })
            refreshAll()
        }
    }

    fun deleteFolder(id: Long) {
        safeLaunch(Dispatchers.IO) {
            repository.deleteAppFolder(id)
            if (_selectedFolderId.value == id) _selectedFolderId.value = null
            refreshAll()
            _toast.value = "Folder deleted"
        }
    }

    fun setFolderCover(folderId: Long, uri: Uri) {
        safeLaunch(Dispatchers.IO) {
            val bytes = readBoundedBytes(uri) ?: return@safeLaunch
            if (bytes.isEmpty()) return@safeLaunch
            val mime = app.contentResolver.getType(uri) ?: ""
            val isVideo = mime.contains("mp4", ignoreCase = true)
            val ext = if (isVideo) "mp4" else com.yorunuito.operamusic.data.LocalScanner.sniffImageExt(bytes)
            repository.saveFolderCover(folderId, bytes, ext, isVideo = isVideo)
            refreshAll()
            _toast.value = "Folder cover updated"
        }
    }

    fun setTheme(mode: ThemeMode) {
        val next = _settings.value.copy(theme = mode)
        _settings.value = next
        safeLaunch(Dispatchers.IO) { repository.updateSettings(next) }
    }

    fun setGamingMode(enabled: Boolean) {
        val next = _settings.value.copy(gamingMode = enabled)
        _settings.value = next
        if (enabled) {
            try {
                Coil.imageLoader(app).memoryCache?.clear()
            } catch (_: Throwable) {
            }
        }
        safeLaunch(Dispatchers.IO) {
            repository.updateSettings(next)
            app.database.applyPerformanceProfile(enabled)
        }
        _toast.value = if (enabled) {
            "Gaming Mode ON: animations & video covers off, RAM trimmed"
        } else {
            "Gaming Mode OFF: full animations restored"
        }
    }

    fun freeMemoryNow() {
        try {
            Coil.imageLoader(app).memoryCache?.clear()
        } catch (_: Throwable) {
        }
        safeLaunch(Dispatchers.IO) {
            app.database.applyPerformanceProfile(true)
        }
        _toast.value = "Memory & image caches trimmed"
    }

    fun setDefaultShuffle(enabled: Boolean) {
        val next = _settings.value.copy(shuffle = enabled)
        _settings.value = next
        player.setShuffle(enabled)
    }

    fun setDefaultRepeat(mode: RepeatMode) {
        val next = _settings.value.copy(repeatMode = mode)
        _settings.value = next
        player.setRepeat(mode)
    }

    fun scanDeviceMusic() {
        safeLaunch {
            val res = scanner.scanDeviceMediaStore()
            refreshAll()
            _toast.value = "Scan finished: ${res.added} added, ${res.duplicates} already in library"
        }
    }

    fun scanCustomFolder(treeUri: Uri) {
        safeLaunch {
            val res = scanner.scanSafFolder(treeUri)
            refreshAll()
            _toast.value = "Folder scan finished: ${res.added} added, ${res.duplicates} duplicates"
        }
    }

    fun removeMusicFolder(id: Long) {
        safeLaunch(Dispatchers.IO) {
            repository.removeMusicFolder(id)
            refreshAll()
        }
    }

    fun importBackup(uri: Uri) {
        safeLaunch {
            try {
                val summary = backupManager.importBackup(uri)
                player.stopAndClearQueue()
                _selectedFolderId.value = null
                _unorganizedOpen.value = false
                _folderSongs.value = emptyList()
                try {
                    Coil.imageLoader(app).memoryCache?.clear()
                } catch (_: Throwable) {
                }
                refreshAll()
                _restoreSummary.value = summary
            } catch (t: Throwable) {
                _toast.value = "Import failed: ${t.message ?: "Unknown error"}"
            }
        }
    }

    fun exportBackup(destUri: Uri, scopedFolderIds: List<Long>? = null) {
        safeLaunch {
            try {
                val name = backupManager.exportBackup(destUri, scopedFolderIds)
                _toast.value = "Backup saved ($name)"
            } catch (t: Throwable) {
                _toast.value = "Export failed: ${t.message ?: "Unknown error"}"
            }
        }
    }

    fun setDownloadInput(value: String) {
        _downloadInput.value = value
    }

    fun handleSharedText(text: String) {
        val urlMatch = Regex("""https?://\S+|spotify:\S+""").find(text)?.value ?: text.trim()
        _downloadInput.value = urlMatch
        _tab.value = NavTab.DOWNLOAD
        resolveDownloadInput(urlMatch)
    }

    fun resolveDownloadInput(inputOverride: String? = null) {
        val query = (inputOverride ?: _downloadInput.value).trim()
        if (query.isEmpty()) {
            _toast.value = "Paste a Spotify, YouTube, SoundCloud, Deezer link or song name"
            return
        }
        resolveJob?.cancel()
        downloadManager.cancelResolve()
        resolveJob = safeLaunch {
            _resolving.value = true
            _needsYoutubeSignIn.value = false
            try {
                val col = downloadManager.resolveInput(query)
                _resolved.value = col
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                if (t is YoutubeSignInRequiredException || CookieHelper.isYoutubeSignInRequiredError(t.message)) {
                    _needsYoutubeSignIn.value = true
                    _toast.value = "YouTube requires sign-in on this network. Tap 'Sign in to YouTube' above."
                } else {
                    _toast.value = "Could not resolve: ${t.message ?: "Unknown error"}"
                }
            } finally {
                _resolving.value = false
            }
        }
    }

    fun cancelResolve() {
        resolveJob?.cancel()
        resolveJob = null
        downloadManager.cancelResolve()
        _resolving.value = false
        _toast.value = "Search cancelled"
    }

    fun clearDownloadSession() {
        resolveJob?.cancel()
        resolveJob = null
        downloadManager.cancelResolve()
        if (downloadState.value.active) {
            downloadManager.cancelDownload()
        }
        _resolving.value = false
        _downloadInput.value = ""
        _resolved.value = null
        _needsYoutubeSignIn.value = false
        downloadManager.clearFinishedState()
    }

    fun saveYoutubeCookies(netscapeContent: String) {
        safeLaunch(Dispatchers.IO) {
            paths.dataDir.mkdirs()
            paths.cookiesFile.writeText(netscapeContent)
            _hasYoutubeCookies.value = paths.cookiesFile.exists() && paths.cookiesFile.length() > 0L
            _needsYoutubeSignIn.value = false
            _toast.value = if (CookieHelper.hasSignedInYoutubeCookies(netscapeContent)) {
                "YouTube cookies saved ✓ Try Find again"
            } else {
                "Cookies saved (sign in inside YouTube first if downloads still ask)"
            }
        }
    }

    fun importCookiesFile(uri: Uri) {
        safeLaunch(Dispatchers.IO) {
            val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text.isNullOrBlank()) {
                _toast.value = "Selected cookies file is empty"
                return@safeLaunch
            }
            paths.dataDir.mkdirs()
            paths.cookiesFile.writeText(text)
            _hasYoutubeCookies.value = true
            _needsYoutubeSignIn.value = false
            _toast.value = "Imported cookies.txt ✓"
        }
    }

    fun clearYoutubeCookies() {
        safeLaunch(Dispatchers.IO) {
            paths.cookiesFile.delete()
            _hasYoutubeCookies.value = false
            _toast.value = "YouTube cookies cleared"
        }
    }

    fun dismissYoutubeSignInHint() {
        _needsYoutubeSignIn.value = false
    }

    fun toggleTrackSelected(trackId: String) {
        val cur = _resolved.value ?: return
        _resolved.value = cur.copy(
            tracks = cur.tracks.map {
                if (it.id == trackId) it.copy(selected = !it.selected) else it
            },
        )
    }

    fun setAllTracksSelected(selected: Boolean) {
        val cur = _resolved.value ?: return
        _resolved.value = cur.copy(
            tracks = cur.tracks.map { it.copy(selected = selected) },
        )
    }

    fun startSelectedDownload(targetFolderId: Long?) {
        if (downloadState.value.active) {
            _toast.value = "A download is already in progress"
            return
        }
        val tracks = _resolved.value?.tracks?.filter { it.selected } ?: return
        if (tracks.isEmpty()) {
            _toast.value = "Select at least one track"
            return
        }
        safeLaunch {
            val saved = downloadManager.downloadTracks(tracks, targetFolderId)
            refreshAll()
            if (saved > 0) {
                _toast.value = "Downloaded $saved track(s) into library"
            }
        }
    }

    fun updateDownloaderEngine() {
        safeLaunch {
            try {
                val msg = downloadManager.updateEngine()
                _toast.value = msg
            } catch (t: Throwable) {
                _toast.value = "Engine update failed: ${t.message}"
            }
        }
    }

    fun resolveCoverFile(coverPath: String?): File? = paths.resolveCoverFile(coverPath)

    suspend fun createFolderAndReturnId(name: String): Long = withContext(Dispatchers.IO) {
        val f = repository.createAppFolder(name, null)
        refreshAll()
        f.id
    }
}
