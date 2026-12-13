package com.yorunuito.operamusic.data

data class Song(
    val id: Long,
    val filePath: String,
    val fileName: String,
    val folderId: Long?,
    val displayTitle: String,
    val titleOverride: String?,
    val artist: String,
    val artistOverride: String?,
    val album: String,
    val albumOverride: String?,
    val track: Int?,
    val duration: Double?,
    val mime: String?,
    val sizeBytes: Long,
    val favorite: Int,
    val appFolderId: Long?,
    val coverPath: String?,
    val coverModified: Long,
    val coverVideo: Int,
    val sortOrder: Int,
    val contentHash: String?,
    val fileMtime: Long,
    val playCount: Int,
    val lastPlayedAt: Long,
    val coverChecked: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

data class AppFolder(
    val id: Long,
    val name: String,
    val parentId: Long?,
    val coverPath: String?,
    val coverModified: Long,
    val coverVideo: Int,
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val songCount: Int = 0,
    val totalSongCount: Int = 0,
)

data class FolderNode(
    val folder: AppFolder,
    val children: List<FolderNode>,
)

data class MusicFolder(
    val id: Long,
    val name: String,
    val path: String,
    val createdAt: Long,
)

enum class ThemeMode(val wire: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromWire(value: String?): ThemeMode =
            entries.firstOrNull { it.wire == value } ?: SYSTEM
    }
}

enum class RepeatMode(val wire: String) {
    OFF("off"),
    ALL("all"),
    ONE("one"),
    ;

    companion object {
        fun fromWire(value: String?): RepeatMode =
            entries.firstOrNull { it.wire == value } ?: OFF
    }
}

enum class SongOrder {
    MANUAL,
    RECENT,
    PLAYED,
    PLAYS,
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val volume: Float = 1.0f,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val gamingMode: Boolean = false,
    val scanDir: String = "",
)

data class ExternalSource(
    val from: String,
    val asName: String,
)

data class BackupManifest(
    val app: String,
    val format: Int = 2,
    val dataDir: String? = null,
    val internal: List<String> = emptyList(),
    val external: List<ExternalSource> = emptyList(),
)

data class RestoreSummary(
    val songs: Int,
    val folders: Int,
    val covers: Int,
    val downloads: Int,
    val remapped: Int,
    val external: Int,
    val note: String? = null,
)

data class BackupProgress(
    val active: Boolean = false,
    val phase: String = "",
    val processed: Int = 0,
    val total: Int = 0,
    val message: String = "",
)

data class ScanProgress(
    val active: Boolean = false,
    val scanned: Int = 0,
    val added: Int = 0,
    val updated: Int = 0,
    val duplicates: Int = 0,
    val failed: Int = 0,
    val currentFile: String = "",
)

data class ResolvedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Double? = null,
    val coverUrl: String? = null,
    val queryUrl: String,
    val selected: Boolean = true,
)

data class ResolvedCollection(
    val kind: String,
    val title: String,
    val owner: String = "",
    val coverUrl: String? = null,
    val sourceUrl: String,
    val tracks: List<ResolvedTrack>,
)

enum class EngineStatus {
    INITIALIZING,
    READY,
    ERROR,
}

data class DownloadState(
    val engineStatus: EngineStatus = EngineStatus.INITIALIZING,
    val engineMessage: String = "Preparing bundled Python + yt-dlp + FFmpeg…",
    val active: Boolean = false,
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentTitle: String = "",
    val progressPercent: Float = 0f,
    val statusLine: String = "",
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val error: String? = null,
)
