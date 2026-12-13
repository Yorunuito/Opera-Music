package com.yorunuito.operamusic

import android.app.Application
import com.yorunuito.operamusic.data.BackupRestoreManager
import com.yorunuito.operamusic.data.LibraryRepository
import com.yorunuito.operamusic.data.LocalScanner
import com.yorunuito.operamusic.data.OperaDatabase
import com.yorunuito.operamusic.data.OperaPaths
import com.yorunuito.operamusic.downloader.DownloadManager
import com.yorunuito.operamusic.player.PlayerController
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.PrintWriter
import java.io.Writer

class OperaMusicApp : Application() {
    private val appErrHandler = CoroutineExceptionHandler { _, t ->
        errorEvents.tryEmit(t.message ?: t::class.java.simpleName)
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + appErrHandler)

    lateinit var paths: OperaPaths
        private set
    lateinit var database: OperaDatabase
        private set
    lateinit var repository: LibraryRepository
        private set
    lateinit var scanner: LocalScanner
        private set
    lateinit var backupManager: BackupRestoreManager
        private set
    lateinit var player: PlayerController
        private set
    lateinit var downloadManager: DownloadManager
        private set

    val historyEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val libraryEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    var startupError: Throwable? = null
        private set

    fun lastCrashFile(): File = File(filesDir, "opera_data/last_crash.txt")

    override fun onCreate() {
        super.onCreate()
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val f = lastCrashFile()
                f.parentFile?.mkdirs()
                val sb = StringBuilder()
                val maxChars = 16_000
                val boundedWriter = object : Writer() {
                    override fun write(cbuf: CharArray, off: Int, len: Int) {
                        val remaining = maxChars - sb.length
                        if (remaining > 0) sb.append(cbuf, off, minOf(len, remaining))
                    }
                    override fun flush() {}
                    override fun close() {}
                }
                PrintWriter(boundedWriter).use { pw ->
                    pw.println("VersionCode: ${BuildConfig.VERSION_CODE}")
                    pw.println("Thread: ${thread.name}")
                    throwable.printStackTrace(pw)
                }
                f.writeText(sb.toString())
            } catch (_: Throwable) {
            }
            prevHandler?.uncaughtException(thread, throwable)
        }
        try {
            paths = OperaPaths(this)
            database = OperaDatabase(paths)
            database.open()
            repository = LibraryRepository(database, paths)
            scanner = LocalScanner(this, paths, repository)
            backupManager = BackupRestoreManager(this, paths, database, repository)
            player = PlayerController(
                context = this,
                paths = paths,
                repository = repository,
                onHistoryUpdated = { historyEvents.tryEmit(Unit) },
                onError = { msg -> errorEvents.tryEmit(msg) },
            )
            downloadManager = DownloadManager(
                context = this,
                paths = paths,
                repository = repository,
                onLibraryChanged = { libraryEvents.tryEmit(Unit) },
            )
            appScope.launch {
                downloadManager.initEngineAsync()
            }
        } catch (t: Throwable) {
            startupError = t
        }
    }
}
