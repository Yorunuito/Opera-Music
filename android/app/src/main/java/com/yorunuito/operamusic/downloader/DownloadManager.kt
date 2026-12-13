package com.yorunuito.operamusic.downloader

import android.content.Context
import android.media.MediaMetadataRetriever
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yorunuito.operamusic.data.DownloadState
import com.yorunuito.operamusic.data.EngineStatus
import com.yorunuito.operamusic.data.LibraryRepository
import com.yorunuito.operamusic.data.LocalScanner
import com.yorunuito.operamusic.data.OperaPaths
import com.yorunuito.operamusic.data.ResolvedCollection
import com.yorunuito.operamusic.data.ResolvedTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class YoutubeSignInRequiredException(message: String) : IllegalStateException(message)

class DownloadManager(
    private val context: Context,
    private val paths: OperaPaths,
    private val repository: LibraryRepository,
    private val onLibraryChanged: () -> Unit,
) {
    private val _state = MutableStateFlow(DownloadState())
    val state: StateFlow<DownloadState> = _state

    @Volatile
    private var cancelled = false

    @Volatile
    private var activeProcessId: String? = null

    @Volatile
    private var activeResolveProcessId: String? = null

    private val downloading = AtomicBoolean(false)

    fun initEngineAsync() {
        try {
            YoutubeDL.getInstance().init(context)
            FFmpeg.getInstance().init(context)
            _state.value = _state.value.copy(
                engineStatus = EngineStatus.READY,
                engineMessage = "Bundled Python + yt-dlp + FFmpeg ready",
            )
        } catch (t: Throwable) {
            _state.value = _state.value.copy(
                engineStatus = EngineStatus.ERROR,
                engineMessage = t.message ?: "Could not initialize bundled downloader",
            )
        }
    }

    suspend fun updateEngine(): String = withContext(Dispatchers.IO) {
        val status = YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
        when (status) {
            YoutubeDL.UpdateStatus.DONE -> "yt-dlp updated to latest stable."
            YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is already up to date."
            else -> "Update check finished."
        }
    }

    suspend fun resolveInput(rawInput: String): ResolvedCollection = withContext(Dispatchers.IO) {
        val rawTrimmed = rawInput.trim()
        if (rawTrimmed.isEmpty()) throw IllegalArgumentException("Enter a link or search query.")
        val input = LinkResolver.expandShortUrlIfNeeded(rawTrimmed)

        LinkResolver.parseSpotifyUrl(input)?.let { (kind, id) ->
            return@withContext LinkResolver.resolveSpotify(kind, id, input)
        }
        LinkResolver.parseDeezerUrl(input)?.let { (kind, id) ->
            return@withContext LinkResolver.resolveDeezer(kind, id, input)
        }
        LinkResolver.parseAppleMusicId(input)?.let { (isTrack, id) ->
            return@withContext LinkResolver.resolveAppleMusic(id, isTrack, input)
        }

        // YouTube, YouTube Music, SoundCloud, or plain search via bundled yt-dlp
        ensureReady()
        val query = if (LinkResolver.isHttpUrl(input)) input else "ytsearch5:$input"
        val req = YoutubeDLRequest(query).apply {
            addOption("--dump-single-json")
            addOption("--flat-playlist")
            addOption("--no-warnings")
            addOption("--no-check-certificates")
            applyCookieOption(this)
        }
        val procId = "opera_resolve_${UUID.randomUUID()}"
        activeResolveProcessId = procId
        val out = try {
            YoutubeDL.getInstance().execute(req, procId, null).out
        } catch (t: Throwable) {
            if (CookieHelper.isYoutubeSignInRequiredError(t.message)) {
                throw YoutubeSignInRequiredException(
                    "YouTube requires sign-in on this network (common with VPNs). Tap 'Sign in to YouTube' or import cookies.txt, then try again.",
                )
            }
            throw t
        } finally {
            activeResolveProcessId = null
        }
        val jsonStart = out.indexOf('{')
        if (jsonStart < 0) {
            throw IllegalStateException("Downloader returned no metadata for this link.")
        }
        val json = JSONObject(out.substring(jsonStart))
        val entries = json.optJSONArray("entries")
        if (entries != null && entries.length() > 0) {
            val tracks = mutableListOf<ResolvedTrack>()
            val seenIds = mutableSetOf<String>()
            for (i in 0 until entries.length()) {
                val e = entries.optJSONObject(i) ?: continue
                val tTitle = e.optString("title", "Track ${i + 1}")
                val tArtist = e.optString("uploader", e.optString("channel", ""))
                val rawId = e.optString("id", "yt_$i")
                val rawUrl = e.optString("url", "")
                val tUrl = e.optString("webpage_url")
                    .takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    ?: rawUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    ?: "https://www.youtube.com/watch?v=${rawId.ifEmpty { rawUrl }}"
                val tid = if (seenIds.add(rawId)) rawId else "${rawId}_$i"
                val thumb = e.optString("thumbnail").ifEmpty { null }
                val dur = e.optDouble("duration", 0.0).takeIf { it > 0 }
                tracks += ResolvedTrack(
                    id = tid,
                    title = tTitle,
                    artist = tArtist,
                    durationSec = dur,
                    coverUrl = thumb,
                    queryUrl = tUrl,
                )
            }
            val colTitle = json.optString("title", input)
            val owner = json.optString("uploader", "")
            val cover = tracks.firstOrNull()?.coverUrl
            ResolvedCollection(
                kind = if (LinkResolver.isHttpUrl(input)) "playlist" else "search",
                title = colTitle,
                owner = owner,
                coverUrl = cover,
                sourceUrl = input,
                tracks = tracks,
            )
        } else {
            val tTitle = json.optString("title", "Audio")
            val tArtist = json.optString("uploader", json.optString("artist", ""))
            val tCover = json.optString("thumbnail").ifEmpty { null }
            val tDur = json.optDouble("duration", 0.0).takeIf { it > 0 }
            val tUrl = json.optString("webpage_url").ifEmpty { query }
            ResolvedCollection(
                kind = "track",
                title = tTitle,
                owner = tArtist,
                coverUrl = tCover,
                sourceUrl = input,
                tracks = listOf(
                    ResolvedTrack(
                        id = json.optString("id", UUID.randomUUID().toString()),
                        title = tTitle,
                        artist = tArtist,
                        durationSec = tDur,
                        coverUrl = tCover,
                        queryUrl = tUrl,
                    ),
                ),
            )
        }
    }

    suspend fun downloadTracks(
        tracks: List<ResolvedTrack>,
        targetFolderId: Long?,
    ): Int = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) return@withContext 0
        if (!downloading.compareAndSet(false, true)) {
            throw IllegalStateException("A download is already in progress.")
        }
        ensureReady()
        cancelled = false
        val folderId = targetFolderId ?: repository.getOrCreateDownloadsFolder().id
        val sourceFolderId = repository.ensureMusicFolder("downloads", paths.downloadsDir.absolutePath)
        var completed = 0
        var failed = 0

        _state.value = _state.value.copy(
            active = true,
            currentIndex = 0,
            totalCount = tracks.size,
            completedCount = 0,
            failedCount = 0,
            error = null,
            progressPercent = 0f,
            statusLine = "Starting download…",
        )

        val stageDir = File(paths.dataDir, ".dl-stage-${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            tracks.forEachIndexed { idx, track ->
                if (cancelled) return@forEachIndexed
                _state.value = _state.value.copy(
                    currentIndex = idx + 1,
                    currentTitle = track.title,
                    progressPercent = 0f,
                    statusLine = "Downloading ${idx + 1} / ${tracks.size}: ${track.title}",
                )

                val itemDir = File(stageDir, "item_$idx").apply { mkdirs() }
                try {
                    val procId = "opera_dl_${UUID.randomUUID()}"
                    activeProcessId = procId
                    try {
                        executeTrackDownload(track, itemDir, procId, embedThumbnail = true)
                    } catch (firstErr: Throwable) {
                        if (cancelled || CookieHelper.isYoutubeSignInRequiredError(firstErr.message)) {
                            throw firstErr
                        }
                        itemDir.listFiles()?.forEach { it.deleteRecursively() }
                        val fallbackId = "opera_dl_fb_${UUID.randomUUID()}"
                        activeProcessId = fallbackId
                        executeTrackDownload(track, itemDir, fallbackId, embedThumbnail = false)
                    }
                    activeProcessId = null
                    if (cancelled) return@forEachIndexed

                    val downloadedFile = itemDir.listFiles()?.firstOrNull {
                        it.isFile && OperaPaths.isAudioFileName(it.name)
                    } ?: throw IllegalStateException("Audio file not produced for ${track.title}")

                    val safeBase = OperaPaths.sanitizeName(
                        listOf(track.artist, track.title).filter { it.isNotBlank() }.joinToString(" - ")
                            .ifBlank { downloadedFile.nameWithoutExtension },
                    ).take(120)
                    val ext = downloadedFile.extension.ifBlank { "m4a" }
                    val finalFile = uniqueFile(paths.downloadsDir, "$safeBase.$ext")
                    downloadedFile.copyTo(finalFile, overwrite = true)

                    val duration = readDuration(finalFile) ?: track.durationSec
                    val hash = sha256(finalFile)
                    val songId = repository.insertSong(
                        filePath = finalFile.absolutePath,
                        fileName = finalFile.name,
                        folderId = sourceFolderId,
                        displayTitle = track.title,
                        artist = track.artist,
                        album = track.album,
                        duration = duration,
                        mime = OperaPaths.mimeForExtension(ext),
                        sizeBytes = finalFile.length(),
                        appFolderId = folderId,
                        coverPath = null,
                        contentHash = hash,
                        fileMtime = finalFile.lastModified(),
                    )

                    val coverBytes = track.coverUrl?.let { LinkResolver.downloadBytes(it) }
                        ?: extractEmbeddedArt(finalFile)
                    if (coverBytes != null) {
                        val cExt = LocalScanner.sniffImageExt(coverBytes)
                        repository.saveSongCover(songId, coverBytes, cExt, isVideo = false)
                    }

                    completed++
                    onLibraryChanged()
                    _state.value = _state.value.copy(completedCount = completed)
                } catch (t: Throwable) {
                    if (!cancelled) {
                        failed++
                        val cleanErr = if (CookieHelper.isYoutubeSignInRequiredError(t.message)) {
                            "YouTube requires sign-in. Tap 'Sign in to YouTube' and try again."
                        } else {
                            (t.message ?: "Download failed").take(400)
                        }
                        _state.value = _state.value.copy(
                            failedCount = failed,
                            error = cleanErr,
                        )
                    }
                } finally {
                    itemDir.deleteRecursively()
                }
            }
        } finally {
            activeProcessId = null
            stageDir.deleteRecursively()
            downloading.set(false)
            _state.value = _state.value.copy(
                active = false,
                statusLine = if (cancelled) "Download cancelled." else "Finished: $completed saved, $failed failed.",
            )
        }
        completed
    }

    fun cancelResolve() {
        activeResolveProcessId?.let { id ->
            try {
                YoutubeDL.getInstance().destroyProcessById(id)
            } catch (_: Throwable) {
            }
            activeResolveProcessId = null
        }
    }

    fun cancelDownload() {
        cancelled = true
        activeProcessId?.let { id ->
            try {
                YoutubeDL.getInstance().destroyProcessById(id)
            } catch (_: Throwable) {
            }
        }
    }

    fun clearFinishedState() {
        if (_state.value.active) return
        _state.value = _state.value.copy(
            currentIndex = 0,
            totalCount = 0,
            currentTitle = "",
            progressPercent = 0f,
            statusLine = "",
            completedCount = 0,
            failedCount = 0,
            error = null,
        )
    }

    private fun executeTrackDownload(
        track: ResolvedTrack,
        itemDir: File,
        procId: String,
        embedThumbnail: Boolean,
    ) {
        val req = YoutubeDLRequest(track.queryUrl).apply {
            addOption("-f", "bestaudio/best")
            addOption("-x")
            addOption("--audio-format", "m4a")
            addOption("--audio-quality", "0")
            addOption("--add-metadata")
            if (embedThumbnail) addOption("--embed-thumbnail")
            addOption("--no-playlist")
            addOption("--no-warnings")
            applyCookieOption(this)
            addOption("-o", "${itemDir.absolutePath}/%(title).120B.%(ext)s")
        }
        YoutubeDL.getInstance().execute(req, procId) { progress, _, line ->
            if (progress >= 0f) {
                _state.value = _state.value.copy(
                    progressPercent = progress.coerceIn(0f, 100f),
                    statusLine = line.ifBlank { "Downloading ${track.title}…" },
                )
            }
        }
    }

    private fun applyCookieOption(req: YoutubeDLRequest) {
        if (paths.cookiesFile.exists() && paths.cookiesFile.length() > 0L) {
            req.addOption("--cookies", paths.cookiesFile.absolutePath)
        }
    }

    private fun ensureReady() {
        if (_state.value.engineStatus != EngineStatus.READY) {
            initEngineAsync()
        }
        if (_state.value.engineStatus != EngineStatus.READY) {
            throw IllegalStateException(_state.value.engineMessage)
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        dir.mkdirs()
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "m4a")
        var f = File(dir, "$base.$ext")
        var n = 1
        while (f.exists()) {
            f = File(dir, "$base ($n).$ext")
            n++
        }
        return f
    }

    private fun readDuration(file: File): Double? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toDoubleOrNull()?.let { it / 1000.0 }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                mmr.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractEmbeddedArt(file: File): ByteArray? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            mmr.embeddedPicture
        } catch (_: Throwable) {
            null
        } finally {
            try {
                mmr.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun sha256(file: File): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (total < 512 * 1024) {
                val r = input.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
                total += r
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Throwable) {
        null
    }
}
