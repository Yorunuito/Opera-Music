package com.yorunuito.operamusic.data

import android.content.Context
import java.io.File

class OperaPaths(context: Context) {
    val dataDir: File = File(context.filesDir, "opera_data").apply { mkdirs() }
    val dbFile: File = File(dataDir, "library.db")
    val coversDir: File = File(dataDir, "covers").apply { mkdirs() }
    val downloadsDir: File = File(dataDir, "downloads").apply { mkdirs() }
    val importedDir: File = File(dataDir, "imported").apply { mkdirs() }
    val cookiesFile: File = File(dataDir, "youtube_cookies.txt")

    fun resolveDataRelative(relPath: String?): File? {
        if (relPath.isNullOrBlank()) return null
        return try {
            val normalized = relPath.replace('\\', '/').trimStart('/')
            val candidate = File(dataDir, normalized).canonicalFile
            val base = dataDir.canonicalFile
            val basePath = base.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
            if (!candidate.path.startsWith(basePath)) null else candidate
        } catch (_: Throwable) {
            null
        }
    }

    fun resolveCoverFile(coverPath: String?): File? {
        val f = resolveDataRelative(coverPath) ?: return null
        return if (f.exists() && f.isFile) f else null
    }

    companion object {
        val RESERVED_NAMES = setOf(
            "downloads",
            "covers",
            "backups",
            "engine-venv",
            "unstream-jobs",
            "external",
            "imported",
        )

        val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "webm", "alac", "aiff",
        )

        fun isAudioFileName(name: String): Boolean {
            val dot = name.lastIndexOf('.')
            if (dot < 0 || dot == name.length - 1) return false
            return name.substring(dot + 1).lowercase() in AUDIO_EXTENSIONS
        }

        fun sanitizeName(name: String): String {
            val clean = name
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .replace(Regex("^\\.+"), "")
                .trim()
                .replace(Regex("[. ]+$"), "")
            return if (clean.isEmpty() || clean == "." || clean == "..") "music" else clean
        }

        fun mimeForExtension(ext: String): String = when (ext.lowercase().trimStart('.')) {
            "mp3" -> "audio/mpeg"
            "m4a", "aac", "alac" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "webm" -> "audio/webm"
            "wma" -> "audio/x-ms-wma"
            "aiff" -> "audio/aiff"
            else -> "audio/mp4"
        }

        fun isInside(target: File, base: File): Boolean = try {
            val t = target.canonicalFile.path
            val b = base.canonicalFile.path
            val prefix = if (b.endsWith(File.separator)) b else b + File.separator
            t == b || t.startsWith(prefix)
        } catch (_: Throwable) {
            false
        }
    }
}
