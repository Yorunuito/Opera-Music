package com.yorunuito.operamusic.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

class LocalScanner(
    private val context: Context,
    private val paths: OperaPaths,
    private val repository: LibraryRepository,
) {
    private val _progress = MutableStateFlow(ScanProgress())
    val progress: StateFlow<ScanProgress> = _progress
    private val scanning = AtomicBoolean(false)

    suspend fun scanDeviceMediaStore(): ScanProgress = withContext(Dispatchers.IO) {
        if (!scanning.compareAndSet(false, true)) return@withContext _progress.value
        var scanned = 0
        var added = 0
        var duplicates = 0
        var failed = 0
        try {
            _progress.value = ScanProgress(active = true, currentFile = "Querying device audio…")

        val folderId = repository.ensureMusicFolder("Device Music", "mediastore://audio")
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.DATA,
        )
        val selection =
            "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%') " +
                "AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0 " +
                "AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 " +
                "AND ${MediaStore.Audio.Media.IS_ALARM} = 0"
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val mtimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (c.moveToNext()) {
                    scanned++
                    val mediaId = c.getLong(idCol)
                    val fileName = c.getString(nameCol) ?: "track_$mediaId.mp3"
                    val title = c.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: fileName.substringBeforeLast('.')
                    val artist = c.getString(artistCol)?.takeIf { it != "<unknown>" } ?: ""
                    val album = c.getString(albumCol)?.takeIf { it != "<unknown>" } ?: ""
                    val durationSec = c.getLong(durCol).takeIf { it > 0 }?.let { it / 1000.0 }
                    val sizeBytes = c.getLong(sizeCol)
                    val mime = c.getString(mimeCol)
                    val mtime = c.getLong(mtimeCol) * 1000L

                    val rawPath = if (dataCol >= 0) c.getString(dataCol) else null
                    val fileCandidate = rawPath?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId,
                    )
                    val storedPath = fileCandidate?.absolutePath ?: contentUri.toString()

                    _progress.value = ScanProgress(
                        active = true,
                        scanned = scanned,
                        added = added,
                        duplicates = duplicates,
                        failed = failed,
                        currentFile = fileName,
                    )

                    try {
                        val hash = computeHashFromUriOrFile(fileCandidate, contentUri)
                        val existing = repository.findSongByPathOrHash(storedPath, hash)
                        if (existing != null) {
                            duplicates++
                            continue
                        }
                        val songId = repository.insertSong(
                            filePath = storedPath,
                            fileName = fileName,
                            folderId = folderId,
                            displayTitle = title,
                            artist = artist,
                            album = album,
                            duration = durationSec,
                            mime = mime,
                            sizeBytes = sizeBytes,
                            appFolderId = null,
                            coverPath = null,
                            contentHash = hash,
                            fileMtime = mtime,
                        )
                        extractCoverBytes(fileCandidate, contentUri)?.let { (bytes, ext) ->
                            repository.saveSongCover(songId, bytes, ext, isVideo = false)
                        }
                        added++
                    } catch (_: Throwable) {
                        failed++
                    }
                }
            }
        } catch (_: Throwable) {
            failed++
        }

        } finally {
            scanning.set(false)
        }

        val finalState = ScanProgress(
            active = false,
            scanned = scanned,
            added = added,
            duplicates = duplicates,
            failed = failed,
            currentFile = "",
        )
        _progress.value = finalState
        finalState
    }

    suspend fun scanSafFolder(treeUri: Uri): ScanProgress = withContext(Dispatchers.IO) {
        if (!scanning.compareAndSet(false, true)) return@withContext _progress.value
        var scanned = 0
        var added = 0
        var duplicates = 0
        var failed = 0
        try {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        val folderName = OperaPaths.sanitizeName(rootDoc?.name ?: "Imported")
        val targetDir = File(paths.importedDir, folderName).apply { mkdirs() }
        val folderId = repository.ensureMusicFolder(folderName, targetDir.absolutePath)

        _progress.value = ScanProgress(active = true, currentFile = "Scanning $folderName…")

        fun walk(doc: DocumentFile?, depth: Int = 0) {
            if (doc == null || depth > 12) return
            for (child in doc.listFiles()) {
                if (child.isDirectory) {
                    walk(child, depth + 1)
                } else if (child.isFile) {
                    val name = child.name ?: continue
                    if (!OperaPaths.isAudioFileName(name)) continue
                    scanned++
                    _progress.value = ScanProgress(
                        active = true,
                        scanned = scanned,
                        added = added,
                        duplicates = duplicates,
                        failed = failed,
                        currentFile = name,
                    )
                    try {
                        val hash = computeHashFromUriOrFile(null, child.uri)
                        val candidatePath = File(targetDir, OperaPaths.sanitizeName(name)).absolutePath
                        val existing = repository.findSongByPathOrHash(candidatePath, hash)
                        if (existing != null) {
                            duplicates++
                            continue
                        }
                        val destFile = uniqueTargetFile(targetDir, name)
                        context.contentResolver.openInputStream(child.uri)?.use { input ->
                            destFile.outputStream().use { out -> input.copyTo(out) }
                        } ?: continue

                        val meta = readMetadata(destFile)
                        val songId = repository.insertSong(
                            filePath = destFile.absolutePath,
                            fileName = destFile.name,
                            folderId = folderId,
                            displayTitle = meta.title ?: destFile.nameWithoutExtension,
                            artist = meta.artist ?: "",
                            album = meta.album ?: "",
                            duration = meta.durationSec,
                            mime = child.type,
                            sizeBytes = destFile.length(),
                            appFolderId = null,
                            coverPath = null,
                            contentHash = hash,
                            fileMtime = destFile.lastModified(),
                        )
                        meta.coverBytes?.let { (bytes, ext) ->
                            repository.saveSongCover(songId, bytes, ext, isVideo = false)
                        }
                        added++
                    } catch (_: Throwable) {
                        failed++
                    }
                }
            }
        }

        walk(rootDoc)
        } finally {
            scanning.set(false)
        }
        val finalState = ScanProgress(
            active = false,
            scanned = scanned,
            added = added,
            duplicates = duplicates,
            failed = failed,
            currentFile = "",
        )
        _progress.value = finalState
        finalState
    }

    private data class AudioMeta(
        val title: String?,
        val artist: String?,
        val album: String?,
        val durationSec: Double?,
        val coverBytes: Pair<ByteArray, String>?,
    )

    private fun readMetadata(file: File): AudioMeta {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
            val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toDoubleOrNull()
            val pic = mmr.embeddedPicture?.let { bytes -> bytes to sniffImageExt(bytes) }
            AudioMeta(title, artist, album, durMs?.let { it / 1000.0 }, pic)
        } catch (_: Throwable) {
            AudioMeta(null, null, null, null, null)
        } finally {
            try {
                mmr.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractCoverBytes(file: File?, uri: Uri): Pair<ByteArray, String>? {
        val mmr = MediaMetadataRetriever()
        return try {
            if (file != null) mmr.setDataSource(file.absolutePath)
            else mmr.setDataSource(context, uri)
            mmr.embeddedPicture?.let { bytes -> bytes to sniffImageExt(bytes) }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                mmr.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun computeHashFromUriOrFile(file: File?, uri: Uri): String? {
        return try {
            val stream: InputStream? = file?.inputStream() ?: context.contentResolver.openInputStream(uri)
            stream?.use { input ->
                val md = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(16 * 1024)
                var total = 0
                // Fast partial hash of first 512KB + full length for speed on mobile
                while (total < 512 * 1024) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    md.update(buf, 0, read)
                    total += read
                }
                md.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun uniqueTargetFile(dir: File, fileName: String): File {
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "mp3")
        var candidate = File(dir, "$base.$ext")
        var idx = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($idx).$ext")
            idx++
        }
        return candidate
    }

    companion object {
        fun sniffImageExt(bytes: ByteArray): String {
            if (bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) return "png"
            if (bytes.size >= 12 && bytes[0] == 0x52.toByte() && bytes[8] == 0x57.toByte()) return "webp"
            if (bytes.size >= 3 && bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte()) return "gif"
            return "jpg"
        }
    }
}
