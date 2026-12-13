package com.yorunuito.operamusic.data

import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Manages the Opera Music SQLite database (`opera_data/library.db`) using the
 * exact same schema as the Windows desktop server (`server/src/db.ts`) so
 * backups and restores are 100% compatible in both directions.
 */
class OperaDatabase(private val paths: OperaPaths) {
    private val lock = Any()
    private var db: SQLiteDatabase? = null

    fun open(): SQLiteDatabase = synchronized(lock) {
        db?.takeIf { it.isOpen }?.let { return it }
        paths.dataDir.mkdirs()
        paths.coversDir.mkdirs()
        val opened = SQLiteDatabase.openOrCreateDatabase(paths.dbFile, null)
        try {
            try {
                opened.enableWriteAheadLogging()
            } catch (_: Throwable) {
            }
            try {
                opened.setForeignKeyConstraintsEnabled(true)
            } catch (_: Throwable) {
            }
            migrate(opened)
        } catch (t: Throwable) {
            opened.close()
            throw t
        }
        db = opened
        opened
    }

    fun get(): SQLiteDatabase = open()

    fun close() = synchronized(lock) {
        try {
            db?.close()
        } catch (_: Throwable) {
        } finally {
            db = null
        }
    }

    /**
     * Atomically closes the SQLite handle, runs [swapBlock] while holding [lock]
     * so no other thread can reopen `library.db` mid-swap, and reopens + migrates.
     */
    fun <T> replaceDatabase(swapBlock: () -> T): T = synchronized(lock) {
        try {
            db?.close()
        } catch (_: Throwable) {
        } finally {
            db = null
        }
        val result = swapBlock()
        open()
        result
    }

    fun <T> withDb(block: (SQLiteDatabase) -> T): T = synchronized(lock) {
        block(open())
    }

    fun <T> inTransaction(block: (SQLiteDatabase) -> T): T = synchronized(lock) {
        val database = open()
        database.beginTransaction()
        try {
            val result = block(database)
            database.setTransactionSuccessful()
            result
        } finally {
            database.endTransaction()
        }
    }

    fun applyPerformanceProfile(gamingMode: Boolean) = synchronized(lock) {
        val database = open()
        try {
            if (gamingMode) {
                database.rawQuery("PRAGMA cache_size = -512", null).use { it.moveToFirst() }
                database.rawQuery("PRAGMA shrink_memory", null).use { it.moveToFirst() }
            } else {
                database.rawQuery("PRAGMA cache_size = -4000", null).use { it.moveToFirst() }
            }
        } catch (_: Throwable) {
        }
    }

    fun vacuumInto(destFile: File) = synchronized(lock) {
        val database = open()
        destFile.parentFile?.mkdirs()
        if (destFile.exists()) destFile.delete()
        val escaped = destFile.absolutePath.replace("'", "''")
        try {
            database.execSQL("VACUUM INTO '$escaped'")
        } catch (_: Throwable) {
            // Fallback for Android 8–10 (SQLite < 3.27) where VACUUM INTO is unavailable
            try {
                database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            } catch (_: Throwable) {
            }
            paths.dbFile.copyTo(destFile, overwrite = true)
        }
    }

    companion object {
        fun migrate(database: SQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS settings (
                    key   TEXT PRIMARY KEY,
                    value TEXT NOT NULL
                );
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS music_folders (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    name       TEXT NOT NULL,
                    path       TEXT NOT NULL UNIQUE,
                    created_at INTEGER NOT NULL
                );
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS app_folders (
                    id             INTEGER PRIMARY KEY AUTOINCREMENT,
                    name           TEXT NOT NULL,
                    parent_id      INTEGER REFERENCES app_folders(id) ON DELETE CASCADE,
                    cover_path     TEXT,
                    cover_modified INTEGER NOT NULL DEFAULT 0,
                    cover_video    INTEGER NOT NULL DEFAULT 0,
                    position       INTEGER NOT NULL DEFAULT 0,
                    created_at     INTEGER NOT NULL,
                    updated_at     INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS songs (
                    id             INTEGER PRIMARY KEY AUTOINCREMENT,
                    file_path      TEXT NOT NULL UNIQUE,
                    file_name      TEXT NOT NULL,
                    folder_id      INTEGER REFERENCES music_folders(id) ON DELETE SET NULL,
                    display_title  TEXT NOT NULL,
                    title_override TEXT,
                    artist         TEXT NOT NULL DEFAULT '',
                    album          TEXT NOT NULL DEFAULT '',
                    track          INTEGER,
                    duration       REAL,
                    mime           TEXT,
                    size_bytes     INTEGER NOT NULL DEFAULT 0,
                    favorite       INTEGER NOT NULL DEFAULT 0,
                    app_folder_id  INTEGER REFERENCES app_folders(id) ON DELETE SET NULL,
                    cover_path     TEXT,
                    cover_modified INTEGER NOT NULL DEFAULT 0,
                    cover_video    INTEGER NOT NULL DEFAULT 0,
                    sort_order     INTEGER NOT NULL DEFAULT 0,
                    content_hash   TEXT,
                    created_at     INTEGER NOT NULL,
                    updated_at     INTEGER NOT NULL
                );
                """.trimIndent(),
            )

            ensureColumn(database, "app_folders", "cover_path", "TEXT")
            ensureColumn(database, "app_folders", "cover_modified", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "app_folders", "cover_video", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "app_folders", "position", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "app_folders", "updated_at", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "cover_video", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "sort_order", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "content_hash", "TEXT")
            ensureColumn(database, "songs", "artist_override", "TEXT")
            ensureColumn(database, "songs", "album_override", "TEXT")
            ensureColumn(database, "songs", "file_mtime", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "play_count", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "last_played_at", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(database, "songs", "cover_checked", "INTEGER NOT NULL DEFAULT 0")

            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_title ON songs(display_title);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_favorite ON songs(favorite);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_app_folder ON songs(app_folder_id);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_hash ON songs(content_hash);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_played ON songs(last_played_at);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_songs_plays ON songs(play_count);")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_app_folders_parent ON app_folders(parent_id);")
        }

        private fun ensureColumn(
            database: SQLiteDatabase,
            table: String,
            column: String,
            definition: String,
        ) {
            val cols = mutableSetOf<String>()
            database.rawQuery("PRAGMA table_info($table)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0) cols += c.getString(nameIdx)
                }
            }
            if (!cols.contains(column)) {
                database.execSQL("ALTER TABLE $table ADD COLUMN $column $definition;")
            }
        }
    }
}
