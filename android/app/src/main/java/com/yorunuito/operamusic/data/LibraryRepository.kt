package com.yorunuito.operamusic.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File

class LibraryRepository(
    private val db: OperaDatabase,
    private val paths: OperaPaths,
) {
    fun listSongs(
        search: String? = null,
        favoriteOnly: Boolean = false,
        appFolderId: Long? = null,
        unorganizedOnly: Boolean = false,
        order: SongOrder = SongOrder.MANUAL,
        limit: Int? = null,
        offset: Int = 0,
    ): List<Song> = db.withDb { database ->
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (!search.isNullOrBlank()) {
            val like = "%${search.trim()}%"
            where += "(display_title LIKE ? OR artist LIKE ? OR album LIKE ?)"
            args += like
            args += like
            args += like
        }
        if (favoriteOnly) {
            where += "favorite = 1"
        }
        if (unorganizedOnly) {
            where += "app_folder_id IS NULL"
        } else if (appFolderId != null) {
            where += "app_folder_id = ?"
            args += appFolderId.toString()
        }
        when (order) {
            SongOrder.PLAYED -> where += "last_played_at > 0"
            SongOrder.PLAYS -> where += "play_count > 0"
            else -> {}
        }

        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        val orderSql = when (order) {
            SongOrder.RECENT -> "ORDER BY created_at DESC, id DESC"
            SongOrder.PLAYED -> "ORDER BY last_played_at DESC, id DESC"
            SongOrder.PLAYS -> "ORDER BY play_count DESC, last_played_at DESC, id DESC"
            SongOrder.MANUAL -> "ORDER BY sort_order ASC, id ASC"
        }
        val limitSql = if (limit != null) "LIMIT $limit OFFSET $offset" else ""
        val sql = "SELECT * FROM songs $whereSql $orderSql $limitSql"
        database.rawQuery(sql, args.toTypedArray()).use { c ->
            val out = ArrayList<Song>(c.count.coerceAtLeast(0))
            while (c.moveToNext()) out += readSong(c)
            out
        }
    }

    fun countSongs(): Int = db.withDb { database ->
        database.rawQuery("SELECT COUNT(*) FROM songs", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun getSong(id: Long): Song? = db.withDb { database ->
        database.rawQuery("SELECT * FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) readSong(c) else null
        }
    }

    fun findSongByPathOrHash(filePath: String, contentHash: String?): Song? = db.withDb { database ->
        database.rawQuery("SELECT * FROM songs WHERE file_path = ?", arrayOf(filePath)).use { c ->
            if (c.moveToFirst()) return@withDb readSong(c)
        }
        if (!contentHash.isNullOrBlank()) {
            database.rawQuery("SELECT * FROM songs WHERE content_hash = ? LIMIT 1", arrayOf(contentHash)).use { c ->
                if (c.moveToFirst()) return@withDb readSong(c)
            }
        }
        null
    }

    fun insertSong(
        filePath: String,
        fileName: String,
        folderId: Long?,
        displayTitle: String,
        artist: String,
        album: String,
        duration: Double?,
        mime: String?,
        sizeBytes: Long,
        appFolderId: Long?,
        coverPath: String?,
        coverVideo: Int = 0,
        contentHash: String?,
        fileMtime: Long,
    ): Long = db.inTransaction { database ->
        val now = System.currentTimeMillis()
        val nextSort = database.rawQuery(
            "SELECT COALESCE(MAX(sort_order), 0) + 1 FROM songs",
            null,
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 1 }

        val cv = ContentValues().apply {
            put("file_path", filePath)
            put("file_name", fileName)
            if (folderId != null) put("folder_id", folderId) else putNull("folder_id")
            put("display_title", displayTitle)
            put("artist", artist)
            put("album", album)
            if (duration != null) put("duration", duration) else putNull("duration")
            if (mime != null) put("mime", mime) else putNull("mime")
            put("size_bytes", sizeBytes)
            put("favorite", 0)
            if (appFolderId != null) put("app_folder_id", appFolderId) else putNull("app_folder_id")
            if (coverPath != null) put("cover_path", coverPath) else putNull("cover_path")
            put("cover_modified", if (coverPath != null) now else 0L)
            put("cover_video", coverVideo)
            put("sort_order", nextSort)
            if (contentHash != null) put("content_hash", contentHash) else putNull("content_hash")
            put("file_mtime", fileMtime)
            put("play_count", 0)
            put("last_played_at", 0L)
            put("cover_checked", 1)
            put("created_at", now)
            put("updated_at", now)
        }
        database.insertOrThrow("songs", null, cv)
    }

    fun updateSongMetadata(
        id: Long,
        displayTitle: String,
        artist: String,
        album: String,
        appFolderId: Long?,
    ): Song? = db.inTransaction { database ->
        val now = System.currentTimeMillis()
        val cleanTitle = displayTitle.trim().ifEmpty { "Untitled" }
        val cleanArtist = artist.trim()
        val cleanAlbum = album.trim()
        val cv = ContentValues().apply {
            put("display_title", cleanTitle)
            put("title_override", cleanTitle)
            put("artist", cleanArtist)
            put("artist_override", cleanArtist)
            put("album", cleanAlbum)
            put("album_override", cleanAlbum)
            if (appFolderId != null) put("app_folder_id", appFolderId) else putNull("app_folder_id")
            put("updated_at", now)
        }
        database.update("songs", cv, "id = ?", arrayOf(id.toString()))
        database.rawQuery("SELECT * FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) readSong(c) else null
        }
    }

    fun toggleFavorite(id: Long): Song? = db.inTransaction { database ->
        val cur = database.rawQuery("SELECT favorite FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) c.getInt(0) else return@inTransaction null
        }
        val next = if (cur == 1) 0 else 1
        val cv = ContentValues().apply {
            put("favorite", next)
            put("updated_at", System.currentTimeMillis())
        }
        database.update("songs", cv, "id = ?", arrayOf(id.toString()))
        database.rawQuery("SELECT * FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) readSong(c) else null
        }
    }

    fun recordPlay(id: Long) = db.inTransaction { database ->
        val now = System.currentTimeMillis()
        database.execSQL(
            "UPDATE songs SET play_count = play_count + 1, last_played_at = ? WHERE id = ?",
            arrayOf(now, id),
        )
    }

    fun moveSong(songId: Long, appFolderId: Long?): Song? = db.inTransaction { database ->
        val cv = ContentValues().apply {
            if (appFolderId != null) put("app_folder_id", appFolderId) else putNull("app_folder_id")
            put("updated_at", System.currentTimeMillis())
        }
        database.update("songs", cv, "id = ?", arrayOf(songId.toString()))
        database.rawQuery("SELECT * FROM songs WHERE id = ?", arrayOf(songId.toString())).use { c ->
            if (c.moveToFirst()) readSong(c) else null
        }
    }

    fun deleteSong(id: Long) = db.inTransaction { database ->
        val song = database.rawQuery("SELECT cover_path FROM songs WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
        database.delete("songs", "id = ?", arrayOf(id.toString()))
        if (!song.isNullOrBlank()) {
            paths.resolveCoverFile(song)?.delete()
        }
    }

    fun saveSongCover(songId: Long, bytes: ByteArray, ext: String, isVideo: Boolean = false): String {
        val now = System.currentTimeMillis()
        val rel = "covers/song-$songId-$now.$ext"
        val dest = File(paths.dataDir, rel).apply { parentFile?.mkdirs() }
        dest.writeBytes(bytes)
        db.inTransaction { database ->
            val old = database.rawQuery("SELECT cover_path FROM songs WHERE id = ?", arrayOf(songId.toString())).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            val cv = ContentValues().apply {
                put("cover_path", rel)
                put("cover_modified", now)
                put("cover_video", if (isVideo) 1 else 0)
                put("cover_checked", 1)
                put("updated_at", now)
            }
            database.update("songs", cv, "id = ?", arrayOf(songId.toString()))
            if (!old.isNullOrBlank() && old != rel) {
                paths.resolveCoverFile(old)?.delete()
            }
        }
        return rel
    }

    fun saveFolderCover(folderId: Long, bytes: ByteArray, ext: String, isVideo: Boolean = false): String {
        val now = System.currentTimeMillis()
        val rel = "covers/folder-$folderId-$now.$ext"
        val dest = File(paths.dataDir, rel).apply { parentFile?.mkdirs() }
        dest.writeBytes(bytes)
        db.inTransaction { database ->
            val old = database.rawQuery("SELECT cover_path FROM app_folders WHERE id = ?", arrayOf(folderId.toString())).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            val cv = ContentValues().apply {
                put("cover_path", rel)
                put("cover_modified", now)
                put("cover_video", if (isVideo) 1 else 0)
                put("updated_at", now)
            }
            database.update("app_folders", cv, "id = ?", arrayOf(folderId.toString()))
            if (!old.isNullOrBlank() && old != rel) {
                paths.resolveCoverFile(old)?.delete()
            }
        }
        return rel
    }

    fun listAppFolders(): List<AppFolder> = db.withDb { database ->
        val raw = mutableListOf<AppFolder>()
        val directCounts = mutableMapOf<Long, Int>()
        database.rawQuery(
            "SELECT app_folder_id, COUNT(*) FROM songs WHERE app_folder_id IS NOT NULL GROUP BY app_folder_id",
            null,
        ).use { c ->
            while (c.moveToNext()) directCounts[c.getLong(0)] = c.getInt(1)
        }
        database.rawQuery(
            "SELECT id, name, parent_id, cover_path, cover_modified, cover_video, position, created_at, updated_at FROM app_folders ORDER BY position ASC, id ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                raw += AppFolder(
                    id = id,
                    name = c.getString(1),
                    parentId = if (c.isNull(2)) null else c.getLong(2),
                    coverPath = c.getString(3),
                    coverModified = c.getLong(4),
                    coverVideo = c.getInt(5),
                    position = c.getInt(6),
                    createdAt = c.getLong(7),
                    updatedAt = c.getLong(8),
                    songCount = directCounts[id] ?: 0,
                )
            }
        }
        val childrenByParent = raw.groupBy { it.parentId }
        val totals = mutableMapOf<Long, Int>()
        val visiting = mutableSetOf<Long>()
        fun totalFor(id: Long, depth: Int = 0): Int {
            totals[id]?.let { return it }
            if (depth > 32 || !visiting.add(id)) return 0
            val direct = directCounts[id] ?: 0
            val sum = direct + (childrenByParent[id]?.sumOf { totalFor(it.id, depth + 1) } ?: 0)
            visiting.remove(id)
            totals[id] = sum
            return sum
        }
        raw.map { it.copy(totalSongCount = totalFor(it.id)) }
    }

    fun getFolderTree(): List<FolderNode> {
        val all = listAppFolders()
        val byParent = all.groupBy { it.parentId }
        val visited = mutableSetOf<Long>()
        fun build(parentId: Long?): List<FolderNode> =
            (byParent[parentId] ?: emptyList()).mapNotNull { folder ->
                if (!visited.add(folder.id)) null
                else FolderNode(folder, build(folder.id))
            }
        return build(null)
    }

    fun getFolderCollages(ids: List<Long>): Map<Long, List<Song>> = db.withDb { database ->
        if (ids.isEmpty()) return@withDb emptyMap()
        val allFolders = listAppFolders()
        val byParent = allFolders.groupBy { it.parentId }
        fun subtreeIds(rootId: Long): List<Long> {
            val out = mutableListOf<Long>()
            val queue = ArrayDeque<Long>()
            val seen = mutableSetOf<Long>()
            queue.add(rootId)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                if (!seen.add(cur)) continue
                out += cur
                byParent[cur]?.forEach { queue.add(it.id) }
            }
            return out
        }
        val result = mutableMapOf<Long, List<Song>>()
        for (fid in ids) {
            val sub = subtreeIds(fid).distinct()
            val collected = mutableListOf<Song>()
            for (chunk in sub.chunked(500)) {
                val placeholders = chunk.joinToString(",") { "?" }
                val sql = "SELECT * FROM songs WHERE app_folder_id IN ($placeholders) AND cover_path IS NOT NULL ORDER BY updated_at DESC LIMIT 4"
                database.rawQuery(sql, chunk.map { it.toString() }.toTypedArray()).use { c ->
                    while (c.moveToNext()) collected += readSong(c)
                }
            }
            result[fid] = collected.sortedByDescending { it.updatedAt }.take(4)
        }
        result
    }

    fun createAppFolder(name: String, parentId: Long? = null): AppFolder = db.inTransaction { database ->
        val now = System.currentTimeMillis()
        val clean = name.trim().ifEmpty { "New Folder" }
        val pos = database.rawQuery(
            "SELECT COALESCE(MAX(position), 0) + 1 FROM app_folders",
            null,
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 1 }
        val cv = ContentValues().apply {
            put("name", clean)
            if (parentId != null) put("parent_id", parentId) else putNull("parent_id")
            put("position", pos)
            put("created_at", now)
            put("updated_at", now)
        }
        val id = database.insertOrThrow("app_folders", null, cv)
        AppFolder(
            id = id,
            name = clean,
            parentId = parentId,
            coverPath = null,
            coverModified = 0L,
            coverVideo = 0,
            position = pos,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun getOrCreateDownloadsFolder(): AppFolder = db.withDb { database ->
        database.rawQuery(
            "SELECT id FROM app_folders WHERE LOWER(name) = 'downloads' AND parent_id IS NULL LIMIT 1",
            null,
        ).use { c ->
            if (c.moveToFirst()) {
                val id = c.getLong(0)
                return@withDb listAppFolders().first { it.id == id }
            }
        }
        createAppFolder("Downloads", null)
    }

    fun renameAppFolder(id: Long, name: String) = db.inTransaction { database ->
        val clean = name.trim().ifEmpty { return@inTransaction }
        val cv = ContentValues().apply {
            put("name", clean)
            put("updated_at", System.currentTimeMillis())
        }
        database.update("app_folders", cv, "id = ?", arrayOf(id.toString()))
    }

    fun deleteAppFolder(id: Long) = db.inTransaction { database ->
        database.delete("app_folders", "id = ?", arrayOf(id.toString()))
    }

    fun reorderAppFolders(ids: List<Long>) {
        if (ids.isEmpty()) return
        db.inTransaction { database ->
            val now = System.currentTimeMillis()
            ids.forEachIndexed { idx, id ->
                database.execSQL(
                    "UPDATE app_folders SET position = ?, updated_at = ? WHERE id = ?",
                    arrayOf<Any?>(idx + 1, now, id),
                )
            }
        }
    }

    fun reorderSongs(ids: List<Long>) {
        if (ids.isEmpty()) return
        db.inTransaction { database ->
            val now = System.currentTimeMillis()
            ids.forEachIndexed { idx, id ->
                database.execSQL(
                    "UPDATE songs SET sort_order = ?, updated_at = ? WHERE id = ?",
                    arrayOf<Any?>(idx + 1, now, id),
                )
            }
        }
    }

    fun listMusicFolders(): List<MusicFolder> = db.withDb { database ->
        database.rawQuery("SELECT id, name, path, created_at FROM music_folders ORDER BY id ASC", null).use { c ->
            val out = mutableListOf<MusicFolder>()
            while (c.moveToNext()) {
                out += MusicFolder(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3))
            }
            out
        }
    }

    fun ensureMusicFolder(name: String, folderPath: String): Long = db.inTransaction { database ->
        database.rawQuery("SELECT id FROM music_folders WHERE path = ? LIMIT 1", arrayOf(folderPath)).use { c ->
            if (c.moveToFirst()) return@inTransaction c.getLong(0)
        }
        val cv = ContentValues().apply {
            put("name", name)
            put("path", folderPath)
            put("created_at", System.currentTimeMillis())
        }
        database.insertOrThrow("music_folders", null, cv)
    }

    fun removeMusicFolder(id: Long) = db.inTransaction { database ->
        database.delete("music_folders", "id = ?", arrayOf(id.toString()))
    }

    fun getSettings(): AppSettings = db.withDb { database ->
        val map = mutableMapOf<String, String>()
        database.rawQuery("SELECT key, value FROM settings", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
        }
        AppSettings(
            theme = ThemeMode.fromWire(map["theme"]),
            volume = map["volume"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1.0f,
            shuffle = map["shuffle"] == "1" || map["shuffle"] == "true",
            repeatMode = RepeatMode.fromWire(map["repeatMode"]),
            gamingMode = map["gamingMode"] == "1" || map["gamingMode"] == "true",
            scanDir = map["scanDir"] ?: "",
        )
    }

    fun updateSettings(patch: AppSettings) = db.inTransaction { database ->
        fun put(k: String, v: String) {
            val cv = ContentValues().apply {
                put("key", k)
                put("value", v)
            }
            database.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        put("theme", patch.theme.wire)
        put("volume", patch.volume.coerceIn(0f, 1f).toString())
        put("shuffle", if (patch.shuffle) "1" else "0")
        put("repeatMode", patch.repeatMode.wire)
        put("gamingMode", if (patch.gamingMode) "1" else "0")
        put("scanDir", patch.scanDir)
    }

    fun getSetting(key: String): String? = db.withDb { database ->
        database.rawQuery("SELECT value FROM settings WHERE key = ? LIMIT 1", arrayOf(key)).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun setSetting(key: String, value: String) = db.inTransaction { database ->
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        database.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun readSong(c: Cursor): Song {
        fun str(col: String): String? {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getString(idx) else null
        }
        fun intVal(col: String, def: Int = 0): Int {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getInt(idx) else def
        }
        fun longVal(col: String, def: Long = 0L): Long {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else def
        }
        fun dblVal(col: String): Double? {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getDouble(idx) else null
        }
        fun nullableLong(col: String): Long? {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
        }
        fun nullableInt(col: String): Int? {
            val idx = c.getColumnIndex(col)
            return if (idx >= 0 && !c.isNull(idx)) c.getInt(idx) else null
        }

        return Song(
            id = longVal("id"),
            filePath = str("file_path") ?: "",
            fileName = str("file_name") ?: "",
            folderId = nullableLong("folder_id"),
            displayTitle = str("display_title") ?: "Untitled",
            titleOverride = str("title_override"),
            artist = str("artist") ?: "",
            artistOverride = str("artist_override"),
            album = str("album") ?: "",
            albumOverride = str("album_override"),
            track = nullableInt("track"),
            duration = dblVal("duration"),
            mime = str("mime"),
            sizeBytes = longVal("size_bytes"),
            favorite = intVal("favorite"),
            appFolderId = nullableLong("app_folder_id"),
            coverPath = str("cover_path"),
            coverModified = longVal("cover_modified"),
            coverVideo = intVal("cover_video"),
            sortOrder = intVal("sort_order"),
            contentHash = str("content_hash"),
            fileMtime = longVal("file_mtime"),
            playCount = intVal("play_count"),
            lastPlayedAt = longVal("last_played_at"),
            coverChecked = intVal("cover_checked"),
            createdAt = longVal("created_at"),
            updatedAt = longVal("updated_at"),
        )
    }
}
