package com.yorunuito.operamusic

import com.yorunuito.operamusic.data.BackupManifest
import com.yorunuito.operamusic.data.BackupPathRemapper
import com.yorunuito.operamusic.data.ExternalSource
import com.yorunuito.operamusic.data.LocalScanner
import com.yorunuito.operamusic.data.OperaPaths
import com.yorunuito.operamusic.downloader.CookieHelper
import com.yorunuito.operamusic.downloader.LinkResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OperaAndroidUnitTest {
    @Test
    fun windowsBackupPathsRemapCleanlyToAndroid() {
        val manifest = BackupManifest(
            app = "opera-music",
            format = 2,
            dataDir = "C:\\Users\\test\\Documents\\Opera Music",
            internal = listOf("downloads"),
            external = listOf(
                ExternalSource("C:\\Users\\test\\Desktop\\NetMeli\\Mo", "Mo"),
            ),
        )
        val targetData = "/data/user/0/com.yorunuito.operamusic/files/opera_data"
        val mappings = BackupPathRemapper.buildMappings(manifest, targetData)

        val internalSong = BackupPathRemapper.claim(
            "c:\\Users\\Test\\Documents\\Opera Music\\downloads\\BROKEN AND COLD.m4a",
            mappings,
        )
        assertEquals("$targetData/downloads/BROKEN AND COLD.m4a", internalSong)

        val externalSong = BackupPathRemapper.claim(
            "C:\\Users\\test\\Desktop\\NetMeli\\Mo\\Epic\\track.mp3",
            mappings,
        )
        assertEquals("$targetData/Mo/Epic/track.mp3", externalSong)

        assertEquals(
            "covers/song-42-1700000.jpg",
            BackupPathRemapper.normalizeRelativeCoverPath("covers\\song-42-1700000.jpg"),
        )
    }

    @Test
    fun zipSlipPathsAreRejected() {
        assertFalse(BackupPathRemapper.isSafeZipEntry("../../etc/passwd"))
        assertFalse(BackupPathRemapper.isSafeZipEntry("covers/../../evil.mp3"))
        assertFalse(BackupPathRemapper.isSafeZipEntry("C:\\Windows\\System32\\cmd.exe"))
        assertTrue(BackupPathRemapper.isSafeZipEntry("covers/song-1.jpg"))
        assertTrue(BackupPathRemapper.isSafeZipEntry("external/Mo/song.mp3"))

        val manifest = BackupManifest(app = "opera-music", format = 2, internal = listOf("music"))
        val dest = BackupPathRemapper.resolveZipDestination(
            "external/Mo/Sub/track.mp3",
            manifest,
            File("/tmp/opera_data"),
        )
        assertNotNull(dest)
        assertTrue(dest!!.path.replace('\\', '/').endsWith("/opera_data/Mo/Sub/track.mp3"))
    }

    @Test
    fun linkResolverParsesSpotifyDeezerApple() {
        assertEquals(
            "track" to "4uLU6hMCjMI75M1A2tKUQC",
            LinkResolver.parseSpotifyUrl("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=123"),
        )
        assertEquals(
            "playlist" to "37i9dQZF1DXcBWIGoYBM5M",
            LinkResolver.parseSpotifyUrl("spotify:playlist:37i9dQZF1DXcBWIGoYBM5M"),
        )
        assertEquals(
            "album" to "302127",
            LinkResolver.parseDeezerUrl("https://www.deezer.com/en/album/302127"),
        )
        assertEquals(
            true to "1440857781",
            LinkResolver.parseAppleMusicId("https://music.apple.com/us/album/thriller/269572838?i=1440857781"),
        )
        assertNull(LinkResolver.parseSpotifyUrl("https://example.com/music"))
        assertEquals("music", OperaPaths.sanitizeName("..."))
        assertEquals("My_Track", OperaPaths.sanitizeName("My:Track"))
    }

    @Test
    fun androidExternalPathsAndReservedNamesHandledSafely() {
        val manifest = BackupManifest(
            app = "opera-music",
            format = 2,
            dataDir = "/data/user/0/com.yorunuito.operamusic/files/opera_data",
            internal = listOf("imported"),
            external = listOf(
                ExternalSource("/storage/emulated/0/Music/Favorites", "Favorites"),
            ),
        )
        val winTarget = "C:/Users/test/Documents/Opera Music"
        val mappings = BackupPathRemapper.buildMappings(manifest, winTarget)

        val remapped = BackupPathRemapper.claim(
            "/storage/emulated/0/Music/Favorites/song.flac",
            mappings,
        )
        assertEquals("$winTarget/Favorites/song.flac", remapped)

        // Reserved folder names under external/ must be skipped safely
        val reservedDest = BackupPathRemapper.resolveZipDestination(
            "external/covers/evil.jpg",
            manifest,
            File("/tmp/opera_data"),
        )
        assertNull(reservedDest)
    }

    @Test
    fun cookieHelperBuildsNetscapeFormatAndDetectsSignInErrors() {
        val netscape = CookieHelper.buildNetscapeCookies(
            mapOf(
                ".youtube.com" to "PREF=f4=4000000; SAPISID=abc123/xyz; PREF=duplicate",
                ".google.com" to "SID=sid_val; __Secure-3PAPISID=papisid_val",
            ),
        )
        assertTrue(netscape.startsWith("# Netscape HTTP Cookie File"))
        assertTrue(netscape.contains(".youtube.com\tTRUE\t/\tTRUE\t2147483647\tSAPISID\tabc123/xyz"))
        assertTrue(CookieHelper.hasSignedInYoutubeCookies(netscape))
        assertFalse(CookieHelper.hasSignedInYoutubeCookies(".youtube.com\tTRUE\t/\tTRUE\t2147483647\tVISITOR_INFO1_LIVE\tabc"))
        assertTrue(CookieHelper.isYoutubeSignInRequiredError("ERROR: [youtube] Bk2Y3d_KqOc: Sign in to confirm you're not a bot."))
        assertFalse(CookieHelper.isYoutubeSignInRequiredError("HTTP 404 Not Found"))
    }

    @Test
    fun extendedWindowsPrefixAndMimeAndImageSniffingWork() {
        val manifest = BackupManifest(
            app = "opera-music",
            format = 2,
            dataDir = """\\?\C:\Users\test\Documents\Opera Music\""",
            internal = listOf("downloads"),
            external = listOf(
                ExternalSource("""\\?\D:\Music\Persian\Pop""", "Pop"),
            ),
        )
        val targetData = "/data/user/0/com.yorunuito.operamusic/files/opera_data"
        val mappings = BackupPathRemapper.buildMappings(manifest, targetData)

        assertEquals(
            "$targetData/downloads/song.m4a",
            BackupPathRemapper.claim("""\\?\c:\users\test\documents\opera music\downloads\song.m4a""", mappings),
        )
        assertEquals(
            "$targetData/Pop/Sub/track.flac",
            BackupPathRemapper.claim("""\\?\d:\music\persian\pop\Sub\track.flac""", mappings),
        )

        assertEquals("audio/mpeg", OperaPaths.mimeForExtension("MP3"))
        assertEquals("audio/flac", OperaPaths.mimeForExtension(".flac"))
        assertEquals("audio/ogg", OperaPaths.mimeForExtension("opus"))
        assertEquals("audio/mp4", OperaPaths.mimeForExtension("m4a"))
        assertTrue(OperaPaths.isAudioFileName("Track.FLAC"))
        assertFalse(OperaPaths.isAudioFileName("cover.jpg"))

        assertEquals("png", LocalScanner.sniffImageExt(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)))
        assertEquals("gif", LocalScanner.sniffImageExt(byteArrayOf(0x47, 0x49, 0x46, 0x38)))
        assertEquals("webp", LocalScanner.sniffImageExt(byteArrayOf(0x52, 0x49, 0x46, 0x46, 0, 0, 0, 0, 0x57, 0x45, 0x42, 0x50)))
        assertEquals("jpg", LocalScanner.sniffImageExt(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())))

        assertTrue(LinkResolver.isHttpUrl("https://youtube.com/watch?v=123"))
        assertFalse(LinkResolver.isHttpUrl("spotify:track:123"))
        assertFalse(LinkResolver.isHttpUrl("some search query"))
        assertEquals(
            "album" to "4aawyAB9vmqN3uQ7FjRGTy",
            LinkResolver.parseSpotifyUrl("https://open.spotify.com/intl-fa/user/someone/album/4aawyAB9vmqN3uQ7FjRGTy"),
        )
        assertEquals(
            false to "269572838",
            LinkResolver.parseAppleMusicId("https://music.apple.com/us/album/thriller/269572838"),
        )
    }
}
