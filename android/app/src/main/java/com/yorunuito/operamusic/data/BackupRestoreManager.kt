package com.yorunuito.operamusic.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class BackupRestoreManager(
    private val context: Context,
    private val paths: OperaPaths,
    private val db: OperaDatabase,
    private val repository: LibraryRepository,
) {
    private val _progress = MutableStateFlow(BackupProgress())
    val progress: StateFlow<BackupProgress> = _progress
    private val busy = AtomicBoolean(false)

    suspend fun importBackup(uri: Uri): RestoreSummary = withContext(Dispatchers.IO) {
        if (!busy.compareAndSet(false, true)) {
            throw IllegalStateException("Another backup or restore is already in progress.")
        }
        val tmpZip = File(paths.dataDir, ".restore-${System.currentTimeMillis()}.zip")
        val incomingDb = File(paths.dataDir, ".restore-incoming-${UUID.randomUUID()}.db")
        try {
            _progress.value = BackupProgress(active = true, phase = "reading", message = "Reading backup archive…")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpZip).use { out -> input.copyTo(out) }
            } ?: throw IllegalStateException("Could not open selected backup file.")

            val zipFile = ZipFile(tmpZip)
            val manifest: BackupManifest
            try {
                val manifestEntry = zipFile.getEntry("manifest.json")
                    ?: throw IllegalArgumentException("This zip is not an Opera Music backup (manifest.json missing).")
                val manifestText = zipFile.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
                manifest = parseManifest(manifestText)

                // Validate all entry paths (zip-slip protection) & extract library.db
                var dbFound = false
                val entries = zipFile.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!BackupPathRemapper.isSafeZipEntry(entry.name)) {
                        throw IllegalArgumentException("Backup contains unsafe file path: ${entry.name}")
                    }
                    if (!entry.isDirectory && entry.name.replace('\\', '/') == "library.db") {
                        zipFile.getInputStream(entry).use { input ->
                            FileOutputStream(incomingDb).use { out -> input.copyTo(out) }
                        }
                        dbFound = true
                    }
                }
                if (!dbFound || !incomingDb.exists() || incomingDb.length() == 0L) {
                    throw IllegalArgumentException("Backup does not contain a valid library.db.")
                }

                // Probe incoming DB before touching live database
                probeDatabase(incomingDb)

                // Swap DB atomically with .before-restore rollback safety net under OperaDatabase lock
                _progress.value = BackupProgress(active = true, phase = "swapping", message = "Installing database…")
                val restorePoint = File(paths.dataDir, "library.db.before-restore")
                val remappedCount: Int = db.replaceDatabase {
                    var replaced = false
                    try {
                        for (suffix in listOf("", "-wal", "-shm")) {
                            File("${restorePoint.absolutePath}$suffix").delete()
                            val src = File("${paths.dbFile.absolutePath}$suffix")
                            if (src.exists()) {
                                src.copyTo(File("${restorePoint.absolutePath}$suffix"), overwrite = true)
                            }
                        }
                        replaced = true
                        for (suffix in listOf("", "-wal", "-shm")) {
                            File("${paths.dbFile.absolutePath}$suffix").delete()
                        }
                        if (!incomingDb.renameTo(paths.dbFile)) {
                            incomingDb.copyTo(paths.dbFile, overwrite = true)
                            incomingDb.delete()
                        }
                        db.open()
                        remapDatabasePaths(manifest)
                    } catch (t: Throwable) {
                        db.close()
                        if (replaced) {
                            for (suffix in listOf("", "-wal", "-shm")) {
                                val live = File("${paths.dbFile.absolutePath}$suffix")
                                live.delete()
                                val bak = File("${restorePoint.absolutePath}$suffix")
                                if (bak.exists()) bak.copyTo(live, overwrite = true)
                            }
                        }
                        throw t
                    }
                }

                // Extract payload files (covers, downloads, external/, internal/)
                val totalEntries = zipFile.size()
                var processed = 0
                var coversCount = 0
                var downloadsCount = 0
                val failed = mutableListOf<String>()
                _progress.value = BackupProgress(
                    active = true,
                    phase = "extracting",
                    processed = 0,
                    total = totalEntries,
                    message = "Extracting covers and songs…",
                )

                val payloadEntries = zipFile.entries()
                while (payloadEntries.hasMoreElements()) {
                    val entry = payloadEntries.nextElement()
                    processed++
                    if (entry.isDirectory) continue
                    val rel = entry.name.replace('\\', '/')
                    val dest = BackupPathRemapper.resolveZipDestination(rel, manifest, paths.dataDir)
                        ?: continue
                    try {
                        dest.parentFile?.mkdirs()
                        val tmpOut = File(dest.parentFile, ".restore-${UUID.randomUUID()}.tmp")
                        zipFile.getInputStream(entry).use { input ->
                            FileOutputStream(tmpOut).use { out -> input.copyTo(out) }
                        }
                        if (dest.exists()) dest.delete()
                        if (!tmpOut.renameTo(dest)) {
                            tmpOut.copyTo(dest, overwrite = true)
                            tmpOut.delete()
                        }
                        if (rel.startsWith("covers/")) coversCount++
                        else downloadsCount++
                    } catch (_: Throwable) {
                        failed += rel
                    }
                    if (processed % 15 == 0 || processed == totalEntries) {
                        _progress.value = BackupProgress(
                            active = true,
                            phase = "extracting",
                            processed = processed,
                            total = totalEntries,
                            message = "Extracting ($processed / $totalEntries)…",
                        )
                    }
                }

                for (ext in manifest.external) {
                    File(paths.dataDir, OperaPaths.sanitizeName(ext.asName)).mkdirs()
                }

                val songsCount = repository.countSongs()
                val foldersCount = repository.listAppFolders().size
                val note = if (failed.isNotEmpty()) {
                    "${failed.size} file(s) could not be extracted (${failed.take(3).joinToString()})."
                } else null

                RestoreSummary(
                    songs = songsCount,
                    folders = foldersCount,
                    covers = coversCount,
                    downloads = downloadsCount,
                    remapped = remappedCount,
                    external = manifest.external.size,
                    note = note,
                )
            } finally {
                try {
                    zipFile.close()
                } catch (_: Throwable) {
                }
            }
        } finally {
            tmpZip.delete()
            for (suffix in listOf("", "-wal", "-shm")) {
                File("${incomingDb.absolutePath}$suffix").delete()
            }
            _progress.value = BackupProgress(active = false)
            busy.set(false)
        }
    }

    suspend fun exportBackup(destUri: Uri, scopedFolderIds: List<Long>? = null): String =
        withContext(Dispatchers.IO) {
            if (!busy.compareAndSet(false, true)) {
                throw IllegalStateException("Another backup or restore is already in progress.")
            }
            val snapshotDb = File(paths.dataDir, ".export-${System.currentTimeMillis()}.db")
            try {
                _progress.value = BackupProgress(active = true, phase = "preparing", message = "Creating database snapshot…")
                db.vacuumInto(snapshotDb)

                val scopeFilter = if (!scopedFolderIds.isNullOrEmpty()) {
                    applyScope(snapshotDb, scopedFolderIds)
                } else null

                val filesToZip = collectPayloadFiles(snapshotDb, scopeFilter)
                val manifestJson = buildExportManifestJson(filesToZip.internalDirs, filesToZip.externalSources)

                context.contentResolver.openOutputStream(destUri)?.use { rawOut ->
                    ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                        zos.putNextEntry(ZipEntry("manifest.json"))
                        zos.write(manifestJson.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()

                        zos.putNextEntry(ZipEntry("library.db"))
                        BufferedInputStream(FileInputStream(snapshotDb)).use { it.copyTo(zos) }
                        zos.closeEntry()

                        val total = filesToZip.entries.size
                        filesToZip.entries.forEachIndexed { idx, (zipRel, file) ->
                            zos.putNextEntry(ZipEntry(zipRel))
                            BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos) }
                            zos.closeEntry()
                            if ((idx + 1) % 10 == 0 || idx + 1 == total) {
                                _progress.value = BackupProgress(
                                    active = true,
                                    phase = "streaming",
                                    processed = idx + 1,
                                    total = total,
                                    message = "Archiving (${idx + 1} / $total)…",
                                )
                            }
                        }
                    }
                } ?: throw IllegalStateException("Could not open destination for backup.")

                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                "opera-music-backup-$dateStr.zip"
            } finally {
                snapshotDb.delete()
                _progress.value = BackupProgress(active = false)
                busy.set(false)
            }
        }

    private fun parseManifest(raw: String): BackupManifest {
        val obj = JSONObject(raw)
        val app = obj.optString("app", "")
        if (app != "opera-music") {
            throw IllegalArgumentException("This zip is not an Opera Music backup.")
        }
        val internal = mutableListOf<String>()
        obj.optJSONArray("internal")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotEmpty() && !s.startsWith(".") && !s.split('/').contains("..")) {
                    internal += s
                }
            }
        }
        val external = mutableListOf<ExternalSource>()
        obj.optJSONArray("external")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val from = item.optString("from", "")
                val asName = item.optString("as", "")
                if (from.isNotEmpty() && asName.isNotEmpty()) {
                    external += ExternalSource(from, asName)
                }
            }
        }
        return BackupManifest(
            app = app,
            format = obj.optInt("format", 1),
            dataDir = obj.optString("dataDir", "").takeIf { it.isNotEmpty() },
            internal = internal,
            external = external,
        )
    }

    private fun probeDatabase(dbFile: File) {
        val probe = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val tables = mutableSetOf<String>()
            probe.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) tables += c.getString(0)
            }
            for (req in listOf("songs", "app_folders", "music_folders", "settings")) {
                if (!tables.contains(req)) {
                    throw IllegalArgumentException("Backup database is missing required table: $req")
                }
            }
        } finally {
            probe.close()
        }
    }

    private fun remapDatabasePaths(manifest: BackupManifest): Int {
        val mappings = BackupPathRemapper.buildMappings(manifest, paths.dataDir.absolutePath)
        var remapped = 0
        db.inTransaction { database ->
            // Remap songs.file_path + normalize songs.cover_path backslashes
            val songUpdates = mutableListOf<Triple<Long, String, String?>>()
            database.rawQuery("SELECT id, file_path, cover_path FROM songs", null).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val filePath = c.getString(1)
                    val coverPath = c.getString(2)
                    val newPath = BackupPathRemapper.claim(filePath, mappings) ?: filePath
                    val newCover = BackupPathRemapper.normalizeRelativeCoverPath(coverPath)
                    if (newPath != filePath || newCover != coverPath) {
                        songUpdates += Triple(id, newPath, newCover)
                    }
                }
            }
            val seenPaths = mutableSetOf<String>()
            database.rawQuery("SELECT file_path FROM songs", null).use { c ->
                while (c.moveToNext()) seenPaths += c.getString(0)
            }
            for ((id, nextPath, nextCover) in songUpdates) {
                database.rawQuery("SELECT file_path FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
                    if (c.moveToFirst()) {
                        val oldPath = c.getString(0)
                        val finalPath = if (nextPath != oldPath && !seenPaths.contains(nextPath)) {
                            seenPaths.remove(oldPath)
                            seenPaths.add(nextPath)
                            remapped++
                            nextPath
                        } else oldPath
                        database.execSQL(
                            "UPDATE songs SET file_path = ?, cover_path = ? WHERE id = ?",
                            arrayOf<Any?>(finalPath, nextCover, id),
                        )
                    }
                }
            }

            // Normalize app_folders.cover_path backslashes
            val folderCovers = mutableListOf<Pair<Long, String>>()
            database.rawQuery("SELECT id, cover_path FROM app_folders WHERE cover_path IS NOT NULL", null).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val cp = c.getString(1)
                    val norm = BackupPathRemapper.normalizeRelativeCoverPath(cp)
                    if (norm != null && norm != cp) folderCovers += id to norm
                }
            }
            for ((id, norm) in folderCovers) {
                database.execSQL("UPDATE app_folders SET cover_path = ? WHERE id = ?", arrayOf<Any?>(norm, id))
            }

            // Remap music_folders.path
            val mfUpdates = mutableListOf<Pair<Long, String>>()
            database.rawQuery("SELECT id, path FROM music_folders", null).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val p = c.getString(1)
                    val next = BackupPathRemapper.claim(p, mappings)
                    if (next != null && next != p) mfUpdates += id to next
                }
            }
            for ((id, next) in mfUpdates) {
                database.execSQL("UPDATE music_folders SET path = ? WHERE id = ?", arrayOf<Any?>(next, id))
            }

            // Remap settings.scanDir
            database.rawQuery("SELECT value FROM settings WHERE key = 'scanDir'", null).use { c ->
                if (c.moveToFirst()) {
                    val cur = c.getString(0)
                    val next = BackupPathRemapper.claim(cur, mappings)
                    if (next != null && next != cur) {
                        database.execSQL("UPDATE settings SET value = ? WHERE key = 'scanDir'", arrayOf(next))
                    }
                }
            }
        }
        return remapped
    }

    private data class ScopeFilter(
        val files: Set<String>,
        val covers: Set<String>,
    )

    private fun applyScope(snapshotDb: File, folderIds: List<Long>): ScopeFilter {
        val snap = SQLiteDatabase.openDatabase(snapshotDb.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            val parents = mutableMapOf<Long, Long?>()
            snap.rawQuery("SELECT id, parent_id FROM app_folders", null).use { c ->
                while (c.moveToNext()) {
                    parents[c.getLong(0)] = if (c.isNull(1)) null else c.getLong(1)
                }
            }
            val known = folderIds.filter { parents.containsKey(it) }
            if (known.isEmpty()) throw IllegalArgumentException("Selected folders do not exist.")
            val tree = mutableSetOf<Long>()
            fun walkDown(id: Long, depth: Int = 0) {
                if (depth > 64 || !tree.add(id)) return
                parents.filterValues { it == id }.keys.forEach { walkDown(it, depth + 1) }
            }
            known.forEach { walkDown(it) }
            val keep = tree.toMutableSet()
            for (id in tree) {
                var cur = parents[id]
                var hops = 0
                while (cur != null && hops < 64) {
                    keep += cur
                    cur = parents[cur]
                    hops++
                }
            }
            val treeSql = tree.joinToString(",")
            val keepSql = keep.joinToString(",")
            snap.execSQL("DELETE FROM songs WHERE app_folder_id IS NULL OR app_folder_id NOT IN ($treeSql)")
            snap.execSQL("DELETE FROM app_folders WHERE id NOT IN ($keepSql)")
            snap.execSQL("DELETE FROM music_folders WHERE id NOT IN (SELECT DISTINCT folder_id FROM songs WHERE folder_id IS NOT NULL)")

            val files = mutableSetOf<String>()
            snap.rawQuery("SELECT file_path FROM songs", null).use { c ->
                while (c.moveToNext()) files += c.getString(0)
            }
            val covers = mutableSetOf<String>()
            for (sql in listOf(
                "SELECT cover_path FROM songs WHERE cover_path IS NOT NULL",
                "SELECT cover_path FROM app_folders WHERE cover_path IS NOT NULL",
            )) {
                snap.rawQuery(sql, null).use { c ->
                    while (c.moveToNext()) {
                        covers += c.getString(0).replace('\\', '/').substringAfterLast('/')
                    }
                }
            }
            return ScopeFilter(files, covers)
        } finally {
            snap.close()
        }
    }

    private data class PayloadCollection(
        val entries: List<Pair<String, File>>,
        val internalDirs: List<String>,
        val externalSources: List<ExternalSource>,
    )

    private fun collectPayloadFiles(snapshotDb: File, scope: ScopeFilter?): PayloadCollection {
        val entries = mutableListOf<Pair<String, File>>()
        val seenZipEntries = mutableSetOf<String>()
        val internalDirs = mutableListOf<String>()

        paths.coversDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".") && (scope == null || scope.covers.contains(f.name))) {
                val z = "covers/${f.name}"
                if (seenZipEntries.add(z)) entries += z to f
            }
        }
        paths.downloadsDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".") && (scope == null || scope.files.contains(f.absolutePath))) {
                val z = "downloads/${f.name}"
                if (seenZipEntries.add(z)) entries += z to f
            }
        }
        val base = paths.dataDir.canonicalFile
        paths.dataDir.listFiles()?.forEach { sub ->
            if (!sub.isDirectory || sub.name.startsWith(".")) return@forEach
            val name = sub.name
            if (name == "covers" || name == "downloads") return@forEach
            internalDirs += name
            sub.walkTopDown().maxDepth(16).forEach { f ->
                if (f.isFile && !f.name.startsWith(".") && (scope == null || scope.files.contains(f.absolutePath))) {
                    val rel = f.canonicalFile.relativeTo(base).path.replace('\\', '/')
                    if (seenZipEntries.add(rel)) entries += rel to f
                }
            }
        }

        // Also package real external audio files (e.g. /storage/emulated/0/Music/...)
        // under external/<FolderName>/ so Android -> Windows backups preserve scanned files.
        val externalMap = linkedMapOf<String, String>()
        val usedExtNames = OperaPaths.RESERVED_NAMES.map { it.lowercase() }.toMutableSet()
        val snap = SQLiteDatabase.openDatabase(snapshotDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            snap.rawQuery("SELECT file_path FROM songs", null).use { c ->
                while (c.moveToNext()) {
                    val fp = c.getString(0) ?: continue
                    if (fp.startsWith("content://")) continue
                    if (scope != null && !scope.files.contains(fp)) continue
                    val file = File(fp)
                    if (!file.exists() || !file.isFile) continue
                    if (OperaPaths.isInside(file, paths.dataDir)) continue
                    val parent = file.parentFile ?: continue
                    val parentAbs = parent.absolutePath
                    val asName = externalMap.getOrPut(parentAbs) {
                        var candidate = OperaPaths.sanitizeName(parent.name)
                        var n = 2
                        while (!usedExtNames.add(candidate.lowercase())) {
                            candidate = "${OperaPaths.sanitizeName(parent.name)}_$n"
                            n++
                        }
                        candidate
                    }
                    val z = "external/$asName/${file.name}"
                    if (seenZipEntries.add(z)) entries += z to file
                }
            }
        } finally {
            snap.close()
        }

        val externalSources = externalMap.map { (from, asName) -> ExternalSource(from, asName) }
        return PayloadCollection(entries, internalDirs, externalSources)
    }

    private fun buildExportManifestJson(
        internalDirs: List<String>,
        externalSources: List<ExternalSource>,
    ): String {
        val obj = JSONObject()
        obj.put("app", "opera-music")
        obj.put("format", 2)
        obj.put("dataDir", paths.dataDir.absolutePath)
        obj.put("internal", JSONArray(internalDirs))
        val extArr = JSONArray()
        for (ext in externalSources) {
            extArr.put(JSONObject().apply {
                put("from", ext.from)
                put("as", ext.asName)
            })
        }
        obj.put("external", extArr)
        return obj.toString(2)
    }
}
