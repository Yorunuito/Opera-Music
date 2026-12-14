package com.yorunuito.operamusic.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.yorunuito.operamusic.data.LibraryRepository
import com.yorunuito.operamusic.data.OperaPaths
import com.yorunuito.operamusic.data.RepeatMode
import com.yorunuito.operamusic.data.Song
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

data class PlaybackUiState(
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
) {
    val currentSong: Song?
        get() = queue.getOrNull(currentIndex)
}

class PlayerController(
    private val context: Context,
    private val paths: OperaPaths,
    private val repository: LibraryRepository,
    private val onHistoryUpdated: () -> Unit,
    private val onError: (String) -> Unit = {},
) {
    private val errHandler = CoroutineExceptionHandler { _, t ->
        onError(t.message ?: t::class.java.simpleName)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + errHandler)
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state

    private var controller: MediaController? = null
    private var pollJob: Job? = null
    private val shuffleHistory = ArrayDeque<Int>()
    private var lastRecordedSongId: Long? = null
    private var pendingPlay = false
    private var internalJump = false
    private val playGeneration = AtomicLong(0L)

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            scope.launch(Dispatchers.Main.immediate) { block() }
        }
    }

    init {
        connectController()
        scope.launch(Dispatchers.IO) {
            val settings = repository.getSettings()
            val restoredSong = repository.getSetting("lastSongId")?.toLongOrNull()?.let { id ->
                repository.getSong(id)
            }
            val restoredItems = if (restoredSong != null) listOf(buildMediaItem(restoredSong)) else emptyList()
            withContext(Dispatchers.Main.immediate) {
                val cur = _state.value
                // Only apply restored song if user hasn't already tapped a song while loading
                val shouldRestoreSong = cur.queue.isEmpty() && restoredSong != null
                _state.value = cur.copy(
                    queue = if (shouldRestoreSong) listOf(restoredSong!!) else cur.queue,
                    currentIndex = if (shouldRestoreSong) 0 else cur.currentIndex,
                    durationMs = if (shouldRestoreSong) ((restoredSong?.duration ?: 0.0) * 1000).toLong() else cur.durationMs,
                    shuffle = settings.shuffle,
                    repeat = settings.repeatMode,
                )
                controller?.let { mc ->
                    mc.volume = settings.volume
                    applyRepeatToPlayer(mc, settings.repeatMode)
                    if (shouldRestoreSong && mc.mediaItemCount == 0 && restoredItems.isNotEmpty()) {
                        mc.setMediaItems(restoredItems, 0, 0L)
                        mc.prepare()
                    }
                }
            }
        }
    }

    private fun connectController() {
        try {
            val token = SessionToken(context, ComponentName(context, OperaPlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            future.addListener(
                {
                    try {
                        val mc = future.get()
                        controller = mc
                        applyRepeatToPlayer(mc, _state.value.repeat)
                        mc.addListener(playerListener)
                        val initiallyEmpty = mc.mediaItemCount == 0
                        scope.launch(Dispatchers.IO) {
                            val vol = repository.getSettings().volume
                            val cur = _state.value
                            val items = if (initiallyEmpty && cur.queue.isNotEmpty() && cur.currentIndex in cur.queue.indices) {
                                cur.queue.map { buildMediaItem(it) }
                            } else {
                                null
                            }
                            withContext(Dispatchers.Main.immediate) {
                                mc.volume = vol
                                val latest = _state.value
                                val shouldStart = pendingPlay
                                pendingPlay = false
                                if (items != null && latest.currentIndex in items.indices && mc.mediaItemCount == 0) {
                                    mc.setMediaItems(items, latest.currentIndex, 0L)
                                    mc.prepare()
                                    if (shouldStart) {
                                        mc.play()
                                        latest.queue.getOrNull(latest.currentIndex)?.let { recordCurrentIfNeeded(it) }
                                    }
                                } else if (shouldStart && mc.mediaItemCount > 0) {
                                    mc.play()
                                }
                                syncFromController(mc)
                            }
                        }
                    } catch (_: Throwable) {
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        } catch (_: Throwable) {
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
            if (isPlaying) startPolling() else stopPolling()
        }

        override fun onPlayerError(error: PlaybackException) {
            val title = _state.value.currentSong?.displayTitle ?: "Track"
            onError("Could not play “$title” (${error.errorCodeName})")
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val mc = controller ?: return
            if (playbackState == Player.STATE_READY) {
                _state.value = _state.value.copy(
                    durationMs = mc.duration.coerceAtLeast(0L),
                    positionMs = mc.currentPosition.coerceAtLeast(0L),
                )
            } else if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            val cur = _state.value
            if (!internalJump && cur.shuffle && cur.queue.size > 1 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                next()
                return
            }
            val idx = mc.currentMediaItemIndex
            if (idx in cur.queue.indices) {
                _state.value = cur.copy(currentIndex = idx)
                recordCurrentIfNeeded(cur.queue[idx])
            }
        }
    }

    private fun syncFromController(mc: MediaController) {
        _state.value = _state.value.copy(
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = mc.duration.coerceAtLeast(0L),
        )
        if (mc.isPlaying) startPolling()
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = mc.currentPosition.coerceAtLeast(0L),
                        durationMs = mc.duration.coerceAtLeast(0L),
                    )
                }
                delay(400L)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun playSong(song: Song, list: List<Song> = listOf(song)) {
        val queue = if (list.any { it.id == song.id }) list else listOf(song)
        val idx = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        shuffleHistory.clear()
        setQueueAndPlay(queue, idx)
    }

    fun playAll(list: List<Song>, shuffled: Boolean = false) {
        if (list.isEmpty()) return
        shuffleHistory.clear()
        if (shuffled && !_state.value.shuffle) {
            _state.value = _state.value.copy(shuffle = true)
            scope.launch(Dispatchers.IO) {
                val s = repository.getSettings()
                repository.updateSettings(s.copy(shuffle = true))
            }
        }
        val startIdx = if (shuffled) Random.nextInt(list.size) else 0
        setQueueAndPlay(list, startIdx)
    }

    private fun setQueueAndPlay(queue: List<Song>, startIndex: Int) {
        val gen = playGeneration.incrementAndGet()
        _state.value = _state.value.copy(
            queue = queue,
            currentIndex = startIndex,
            positionMs = 0L,
            durationMs = ((queue.getOrNull(startIndex)?.duration ?: 0.0) * 1000).toLong(),
        )
        val mc = controller
        if (mc == null) {
            pendingPlay = true
            return
        }
        pendingPlay = false
        scope.launch(Dispatchers.IO) {
            val mediaItems = queue.map { buildMediaItem(it) }
            withContext(Dispatchers.Main.immediate) {
                if (playGeneration.get() != gen) return@withContext
                val activeMc = controller ?: return@withContext
                internalJump = true
                try {
                    activeMc.setMediaItems(mediaItems, startIndex, 0L)
                    activeMc.prepare()
                    activeMc.play()
                } finally {
                    internalJump = false
                }
                queue.getOrNull(startIndex)?.let { recordCurrentIfNeeded(it, force = true) }
            }
        }
    }

    fun playNext(song: Song) {
        val curState = _state.value
        if (curState.currentSong?.id == song.id) return
        val mutable = curState.queue.toMutableList()
        if (mutable.isEmpty() || curState.currentIndex < 0) {
            playSong(song)
            return
        }
        val existingIdx = mutable.indexOfFirst { it.id == song.id }
        var curIdx = curState.currentIndex
        if (existingIdx >= 0) {
            mutable.removeAt(existingIdx)
            if (existingIdx < curIdx) curIdx--
        }
        val insertAt = (curIdx + 1).coerceAtMost(mutable.size)
        mutable.add(insertAt, song)
        _state.value = curState.copy(queue = mutable, currentIndex = curIdx)
        scope.launch(Dispatchers.IO) {
            val mediaItem = buildMediaItem(song)
            withContext(Dispatchers.Main.immediate) {
                controller?.let { mc ->
                    if (existingIdx >= 0 && existingIdx < mc.mediaItemCount) mc.removeMediaItem(existingIdx)
                    mc.addMediaItem(insertAt.coerceAtMost(mc.mediaItemCount), mediaItem)
                }
            }
        }
    }

    fun addToQueue(song: Song) {
        val curState = _state.value
        if (curState.currentSong?.id == song.id) return
        if (curState.queue.isEmpty()) {
            playSong(song)
            return
        }
        if (curState.queue.any { it.id == song.id }) return
        val updated = curState.queue + song
        _state.value = curState.copy(queue = updated)
        scope.launch(Dispatchers.IO) {
            val mediaItem = buildMediaItem(song)
            withContext(Dispatchers.Main.immediate) {
                controller?.addMediaItem(mediaItem)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        runOnMain {
            val curState = _state.value
            if (index !in curState.queue.indices || index == curState.currentIndex) return@runOnMain
            val mutable = curState.queue.toMutableList()
            mutable.removeAt(index)
            val newCur = if (index < curState.currentIndex) curState.currentIndex - 1 else curState.currentIndex
            _state.value = curState.copy(queue = mutable, currentIndex = newCur)
            controller?.let { mc ->
                if (index < mc.mediaItemCount) mc.removeMediaItem(index)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        runOnMain {
            val curState = _state.value
            if (fromIndex !in curState.queue.indices || toIndex !in curState.queue.indices) return@runOnMain
            if (fromIndex == toIndex || fromIndex == curState.currentIndex || toIndex == curState.currentIndex) return@runOnMain
            val mutable = curState.queue.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            val newCur = when {
                curState.currentIndex in (fromIndex + 1)..toIndex -> curState.currentIndex - 1
                curState.currentIndex in toIndex until fromIndex -> curState.currentIndex + 1
                else -> curState.currentIndex
            }
            _state.value = curState.copy(queue = mutable, currentIndex = newCur)
            controller?.let { mc ->
                if (fromIndex < mc.mediaItemCount && toIndex < mc.mediaItemCount) {
                    mc.moveMediaItem(fromIndex, toIndex)
                }
            }
        }
    }

    fun jumpToQueueIndex(index: Int) {
        runOnMain {
            val curState = _state.value
            if (index !in curState.queue.indices) return@runOnMain
            _state.value = curState.copy(currentIndex = index)
            controller?.let { mc ->
                internalJump = true
                try {
                    mc.seekTo(index, 0L)
                    mc.play()
                } finally {
                    internalJump = false
                }
            }
            recordCurrentIfNeeded(curState.queue[index], force = true)
        }
    }

    fun togglePlay() {
        runOnMain {
            val mc = controller ?: return@runOnMain
            if (mc.isPlaying) mc.pause() else mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        runOnMain {
            val clamped = positionMs.coerceAtLeast(0L)
            _state.value = _state.value.copy(positionMs = clamped)
            controller?.seekTo(clamped)
        }
    }

    fun seekBy(deltaMs: Long) {
        runOnMain {
            val cur = controller?.currentPosition ?: _state.value.positionMs
            val dur = controller?.duration?.takeIf { it > 0 } ?: Long.MAX_VALUE
            seekTo((cur + deltaMs).coerceIn(0L, dur))
        }
    }

    fun next() {
        runOnMain {
            val cur = _state.value
            if (cur.queue.isEmpty()) return@runOnMain
            val nextIdx = if (cur.shuffle && cur.queue.size > 1) {
                if (cur.currentIndex >= 0) shuffleHistory.addLast(cur.currentIndex)
                var pick = Random.nextInt(cur.queue.size)
                if (pick == cur.currentIndex) pick = (pick + 1) % cur.queue.size
                pick
            } else {
                val candidate = cur.currentIndex + 1
                if (candidate < cur.queue.size) candidate
                else if (cur.repeat == RepeatMode.ALL) 0
                else return@runOnMain
            }
            jumpToQueueIndex(nextIdx)
        }
    }

    fun prev() {
        runOnMain {
            val cur = _state.value
            if (cur.queue.isEmpty()) return@runOnMain
            val pos = controller?.currentPosition ?: cur.positionMs
            if (pos > 3000L) {
                seekTo(0L)
                return@runOnMain
            }
            val prevIdx = if (cur.shuffle && shuffleHistory.isNotEmpty()) {
                shuffleHistory.removeLast()
            } else {
                val candidate = cur.currentIndex - 1
                if (candidate >= 0) candidate
                else if (cur.repeat == RepeatMode.ALL) cur.queue.lastIndex
                else 0
            }
            jumpToQueueIndex(prevIdx)
        }
    }

    fun toggleShuffle() {
        setShuffle(!_state.value.shuffle)
    }

    fun setShuffle(enabled: Boolean) {
        if (_state.value.shuffle == enabled) return
        _state.value = _state.value.copy(shuffle = enabled)
        scope.launch(Dispatchers.IO) {
            val s = repository.getSettings()
            repository.updateSettings(s.copy(shuffle = enabled))
        }
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeat) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        setRepeat(next)
    }

    fun setRepeat(mode: RepeatMode) {
        runOnMain {
            if (_state.value.repeat == mode) return@runOnMain
            _state.value = _state.value.copy(repeat = mode)
            controller?.let { applyRepeatToPlayer(it, mode) }
            scope.launch(Dispatchers.IO) {
                val s = repository.getSettings()
                repository.updateSettings(s.copy(repeatMode = mode))
            }
        }
    }

    fun stopAndClearQueue() {
        runOnMain {
            playGeneration.incrementAndGet()
            pendingPlay = false
            shuffleHistory.clear()
            lastRecordedSongId = null
            stopPolling()
            controller?.let { mc ->
                mc.stop()
                mc.clearMediaItems()
            }
            _state.value = _state.value.copy(
                queue = emptyList(),
                currentIndex = -1,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
            )
        }
    }

    fun refreshSongInQueue(updated: Song) {
        val q = _state.value.queue.map { if (it.id == updated.id) updated else it }
        _state.value = _state.value.copy(queue = q)
    }

    fun removeSongFromQueueById(songId: Long) {
        runOnMain {
            val cur = _state.value
            val idx = cur.queue.indexOfFirst { it.id == songId }
            if (idx < 0) return@runOnMain
            if (idx == cur.currentIndex) {
                controller?.stop()
                val mutable = cur.queue.toMutableList()
                mutable.removeAt(idx)
                _state.value = cur.copy(queue = mutable, currentIndex = -1, isPlaying = false)
            } else {
                removeFromQueue(idx)
            }
        }
    }

    private fun handleTrackEnded() {
        val cur = _state.value
        if (cur.repeat == RepeatMode.ONE && cur.currentIndex in cur.queue.indices) {
            jumpToQueueIndex(cur.currentIndex)
        } else if (cur.shuffle || cur.repeat == RepeatMode.ALL || cur.currentIndex + 1 < cur.queue.size) {
            next()
        } else {
            _state.value = cur.copy(isPlaying = false, positionMs = 0L)
        }
    }

    private fun applyRepeatToPlayer(mc: MediaController, mode: RepeatMode) {
        // Keep ExoPlayer REPEAT_MODE_ONE only for single-track repeat so STATE_ENDED
        // drives Shuffle + RepeatMode.ALL + shuffleHistory cleanly without conflict.
        mc.repeatMode = when (mode) {
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL, RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }

    private fun recordCurrentIfNeeded(song: Song, force: Boolean = false) {
        if (!force && lastRecordedSongId == song.id) return
        lastRecordedSongId = song.id
        scope.launch(Dispatchers.IO) {
            repository.recordPlay(song.id)
            repository.setSetting("lastSongId", song.id.toString())
            onHistoryUpdated()
        }
    }

    private fun buildMediaItem(song: Song): MediaItem {
        val mediaUri = if (song.filePath.startsWith("content://")) {
            Uri.parse(song.filePath)
        } else {
            Uri.fromFile(File(song.filePath))
        }
        val coverFile = paths.resolveCoverFile(song.coverPath)
        val artworkUri = coverFile?.takeIf { song.coverVideo == 0 }?.let { f ->
            try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            } catch (_: Throwable) {
                Uri.fromFile(f)
            }
        }
        val meta = MediaMetadata.Builder()
            .setTitle(song.displayTitle)
            .setArtist(song.artist.ifBlank { "Unknown artist" })
            .setAlbumTitle(song.album.ifBlank { null })
            .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
            .build()

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(mediaUri)
            .setMediaMetadata(meta)
            .build()
    }
}
