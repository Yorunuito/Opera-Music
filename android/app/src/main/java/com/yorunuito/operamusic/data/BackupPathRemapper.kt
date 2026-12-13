package com.yorunuito.operamusic.data

import java.io.File

/**
 * Pure-Kotlin path remapper shared between BackupRestoreManager and JVM unit tests.
 * Mirrors Windows Opera Music's `remapBackupPaths` so backups exported on Windows
 * (C:\Users\...\Documents\Opera Music\...) seamlessly relocate into Android's
 * `opera_data/` directory while normalizing `covers\...` backslashes.
 */
object BackupPathRemapper {
    data class Mapping(val from: String, val to: String)

    fun stripExtendedWindowsPrefix(p: String): String {
        return when {
            p.startsWith("\\\\?\\") -> p.substring(4)
            p.startsWith("//?/") -> p.substring(4)
            else -> p
        }
    }

    fun stripTrailing(p: String): String {
        val clean = stripExtendedWindowsPrefix(p)
        if (clean.length <= 1 || Regex("^[A-Za-z]:[\\\\/]?$").matches(clean)) return clean
        return clean.replace(Regex("[\\\\/]+$"), "")
    }

    fun buildMappings(manifest: BackupManifest, targetDataDir: String): List<Mapping> {
        val list = mutableListOf<Mapping>()
        if (!manifest.dataDir.isNullOrBlank()) {
            list += Mapping(stripTrailing(manifest.dataDir), stripTrailing(targetDataDir))
        }
        for (ext in manifest.external) {
            if (ext.from.isNotBlank() && ext.asName.isNotBlank()) {
                val safeName = OperaPaths.sanitizeName(ext.asName)
                list += Mapping(
                    stripTrailing(ext.from),
                    "${stripTrailing(targetDataDir)}/$safeName",
                )
            }
        }
        return list.filter { it.from.isNotEmpty() }.sortedByDescending { it.from.length }
    }

    fun claim(value: String, mappings: List<Mapping>): String? {
        val cleanValue = stripExtendedWindowsPrefix(value)
        for ((from, to) in mappings) {
            val isWindows = Regex("^[A-Za-z]:[\\\\/]|^\\\\\\\\").containsMatchIn(from)
            val source = if (isWindows) {
                from.replace('\\', '/').lowercase()
            } else {
                from.trimEnd('/')
            }
            val candidate = if (isWindows) {
                cleanValue.replace('\\', '/').lowercase()
            } else {
                cleanValue
            }
            if (candidate == source || candidate == "$source/") return to
            if (!candidate.startsWith("$source/")) continue
            val tail = cleanValue.substring(from.length + 1).replace('\\', '/')
            val normalizedDest = normalizeJoin(to, tail) ?: continue
            return normalizedDest
        }
        return null
    }

    private fun normalizeJoin(base: String, tail: String): String? {
        val baseNorm = base.replace('\\', '/').trimEnd('/')
        val segments = tail.split('/').filter { it.isNotEmpty() && it != "." }
        if (segments.any { it == ".." }) return null
        return if (segments.isEmpty()) baseNorm else "$baseNorm/${segments.joinToString("/")}"
    }

    fun normalizeRelativeCoverPath(coverPath: String?): String? {
        if (coverPath.isNullOrBlank()) return null
        return coverPath.replace('\\', '/').trimStart('/')
    }

    fun isSafeZipEntry(entryName: String): Boolean {
        val rel = entryName.replace('\\', '/')
        if (rel.startsWith("/")) return false
        if (Regex("^[A-Za-z]:").containsMatchIn(rel)) return false
        val parts = rel.split('/')
        return parts.none { it == ".." }
    }

    fun resolveZipDestination(
        relRaw: String,
        manifest: BackupManifest,
        targetDataDir: File,
    ): File? {
        val rel = relRaw.replace('\\', '/')
        if (!isSafeZipEntry(rel)) {
            throw IllegalArgumentException("Unsafe zip entry path: $relRaw")
        }
        if (rel == "library.db" || rel == "manifest.json") return null
        val dest: File? = when {
            rel.startsWith("external/") -> {
                val rest = rel.removePrefix("external/")
                val slash = rest.indexOf('/')
                if (slash > 0) {
                    val targetName = OperaPaths.sanitizeName(rest.substring(0, slash))
                    if (!OperaPaths.RESERVED_NAMES.contains(targetName.lowercase())) {
                        File(File(targetDataDir, targetName), rest.substring(slash + 1))
                    } else null
                } else null
            }
            else -> {
                val top = rel.substringBefore('/')
                when {
                    top == "covers" || top == "downloads" -> File(targetDataDir, rel)
                    manifest.internal.any { i -> rel == i || rel.startsWith("$i/") } ->
                        File(targetDataDir, rel)
                    else -> null
                }
            }
        }
        if (dest != null && !OperaPaths.isInside(dest, targetDataDir)) {
            throw IllegalArgumentException("Zip-slip outside dataDir: $relRaw")
        }
        return dest
    }
}
