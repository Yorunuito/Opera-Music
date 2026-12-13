package com.yorunuito.operamusic.downloader

import com.yorunuito.operamusic.data.ResolvedCollection
import com.yorunuito.operamusic.data.ResolvedTrack
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object LinkResolver {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    private val SPOTIFY_RE = Regex(
        """open\.spotify\.com/(?:intl-[a-z]{2}(?:-[A-Z]{2})?/)?(?:user/[^/]+/)?(track|album|playlist)/([A-Za-z0-9]+)|spotify:(track|album|playlist):([A-Za-z0-9]+)""",
    )
    private val DEEZER_RE = Regex(
        """deezer\.com/(?:[a-z]{2}/)?(track|album|playlist)/(\d+)""",
    )
    private val APPLE_ID_RE = Regex("""music\.apple\.com/.+?[?&]i=(\d+)|music\.apple\.com/[^/]+/(?:album|playlist)/[^/]+/(?:id)?(\d+)""")
    private val NEXT_DATA_RE = Regex(
        """<script id="__NEXT_DATA__" type="application/json"[^>]*>(.+?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL),
    )
    private val SHORT_LINK_HOST_RE = Regex(
        """^https?://(?:spotify\.link|spoti\.fi|deezer\.page\.link|dzr\.page\.link)/""",
        RegexOption.IGNORE_CASE,
    )

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseSpotifyUrl(url: String): Pair<String, String>? {
        val m = SPOTIFY_RE.find(url.trim()) ?: return null
        val kind = m.groupValues[1].ifEmpty { m.groupValues[3] }
        val id = m.groupValues[2].ifEmpty { m.groupValues[4] }
        return if (kind.isNotEmpty() && id.isNotEmpty()) kind to id else null
    }

    fun parseDeezerUrl(url: String): Pair<String, String>? {
        val m = DEEZER_RE.find(url.trim()) ?: return null
        val kind = m.groupValues[1]
        val id = m.groupValues[2]
        return if (kind.isNotEmpty() && id.isNotEmpty()) kind to id else null
    }

    fun parseAppleMusicId(url: String): Pair<Boolean, String>? {
        val m = APPLE_ID_RE.find(url.trim()) ?: return null
        val trackId = m.groupValues[1]
        val albumId = m.groupValues[2]
        return when {
            trackId.isNotEmpty() -> true to trackId
            albumId.isNotEmpty() -> false to albumId
            else -> null
        }
    }

    fun isHttpUrl(input: String): Boolean {
        val t = input.trim().lowercase()
        return t.startsWith("http://") || t.startsWith("https://")
    }

    fun expandShortUrlIfNeeded(input: String): String {
        val trimmed = input.trim()
        if (!SHORT_LINK_HOST_RE.containsMatchIn(trimmed)) return trimmed
        return try {
            val req = Request.Builder().url(trimmed).header("User-Agent", USER_AGENT).build()
            http.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        } catch (_: Throwable) {
            trimmed
        }
    }

    fun resolveSpotify(kind: String, id: String, sourceUrl: String): ResolvedCollection {
        val embedUrl = "https://open.spotify.com/embed/$kind/$id"
        val html = fetchText(embedUrl)
        val match = NEXT_DATA_RE.find(html)
            ?: throw IllegalStateException("Could not read Spotify embed metadata.")
        val root = JSONObject(match.groupValues[1])
        val entity = root.optJSONObject("props")
            ?.optJSONObject("pageProps")
            ?.optJSONObject("state")
            ?.optJSONObject("data")
            ?.optJSONObject("entity")
            ?: throw IllegalStateException("Spotify embed metadata structure changed.")

        val coverUrl = extractSpotifyCover(entity)
        val title = entity.optString("title", entity.optString("name", "Spotify $kind"))

        if (kind == "track") {
            val artists = extractArtists(entity.optJSONArray("artists"))
            val durMs = entity.optLong("duration", 0L)
            val query = listOf(artists, title).filter { it.isNotBlank() }.joinToString(" - ")
            val track = ResolvedTrack(
                id = id,
                title = title,
                artist = artists,
                durationSec = if (durMs > 0) durMs / 1000.0 else null,
                coverUrl = coverUrl,
                queryUrl = "ytsearch1:$query",
            )
            return ResolvedCollection(
                kind = "track",
                title = title,
                owner = artists,
                coverUrl = coverUrl,
                sourceUrl = sourceUrl,
                tracks = listOf(track),
            )
        }

        val trackList = entity.optJSONArray("trackList")
        val tracks = mutableListOf<ResolvedTrack>()
        val seenIds = mutableSetOf<String>()
        if (trackList != null) {
            for (i in 0 until trackList.length()) {
                val item = trackList.optJSONObject(i) ?: continue
                val tTitle = item.optString("title", "Track ${i + 1}")
                val tArtist = item.optString("subtitle", "")
                val tDur = item.optLong("duration", 0L)
                val uri = item.optString("uri", "")
                val baseId = uri.substringAfterLast(':').ifEmpty { "${id}_$i" }
                val tid = if (seenIds.add(baseId)) baseId else "${baseId}_$i"
                val query = listOf(tArtist, tTitle).filter { it.isNotBlank() }.joinToString(" - ")
                tracks += ResolvedTrack(
                    id = tid,
                    title = tTitle,
                    artist = tArtist,
                    album = title,
                    durationSec = if (tDur > 0) tDur / 1000.0 else null,
                    coverUrl = coverUrl,
                    queryUrl = "ytsearch1:$query",
                )
            }
        }
        val owner = entity.optString("subtitle", "")
        return ResolvedCollection(
            kind = kind,
            title = title,
            owner = owner,
            coverUrl = coverUrl,
            sourceUrl = sourceUrl,
            tracks = tracks,
        )
    }

    fun resolveDeezer(kind: String, id: String, sourceUrl: String): ResolvedCollection {
        val jsonText = fetchText("https://api.deezer.com/$kind/$id")
        val obj = JSONObject(jsonText)
        if (obj.has("error")) {
            throw IllegalStateException(obj.getJSONObject("error").optString("message", "Deezer error"))
        }
        if (kind == "track") {
            val title = obj.optString("title", "Track")
            val artist = obj.optJSONObject("artist")?.optString("name", "") ?: ""
            val albumObj = obj.optJSONObject("album")
            val album = albumObj?.optString("title", "") ?: ""
            val cover = albumObj?.optString("cover_xl")?.ifEmpty { albumObj.optString("cover_big", "") }
            val dur = obj.optDouble("duration", 0.0).takeIf { it > 0 }
            val query = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" - ")
            return ResolvedCollection(
                kind = "track",
                title = title,
                owner = artist,
                coverUrl = cover,
                sourceUrl = sourceUrl,
                tracks = listOf(
                    ResolvedTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = dur,
                        coverUrl = cover,
                        queryUrl = "ytsearch1:$query",
                    ),
                ),
            )
        }
        val title = obj.optString("title", "Deezer $kind")
        val cover = obj.optString("cover_xl").ifEmpty { obj.optString("picture_xl", "") }.ifEmpty { null }
        val owner = obj.optJSONObject("artist")?.optString("name")
            ?: obj.optJSONObject("creator")?.optString("name")
            ?: ""
        val arr = obj.optJSONObject("tracks")?.optJSONArray("data")
        val tracks = mutableListOf<ResolvedTrack>()
        val seenIds = mutableSetOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val tTitle = t.optString("title", "Track ${i + 1}")
                val tArtist = t.optJSONObject("artist")?.optString("name", "") ?: ""
                val tCover = t.optJSONObject("album")?.optString("cover_big")?.ifEmpty { cover } ?: cover
                val tDur = t.optDouble("duration", 0.0).takeIf { it > 0 }
                val baseId = t.optString("id", "${id}_$i")
                val tid = if (seenIds.add(baseId)) baseId else "${baseId}_$i"
                val query = listOf(tArtist, tTitle).filter { it.isNotBlank() }.joinToString(" - ")
                tracks += ResolvedTrack(
                    id = tid,
                    title = tTitle,
                    artist = tArtist,
                    album = title,
                    durationSec = tDur,
                    coverUrl = tCover,
                    queryUrl = "ytsearch1:$query",
                )
            }
        }
        return ResolvedCollection(kind = kind, title = title, owner = owner, coverUrl = cover, sourceUrl = sourceUrl, tracks = tracks)
    }

    fun resolveAppleMusic(id: String, isTrack: Boolean, sourceUrl: String): ResolvedCollection {
        val jsonText = fetchText("https://itunes.apple.com/lookup?id=$id&entity=song")
        val root = JSONObject(jsonText)
        val results = root.optJSONArray("results")
            ?: throw IllegalStateException("Apple Music item not found.")
        if (results.length() == 0) throw IllegalStateException("Apple Music item not found.")

        val first = results.getJSONObject(0)
        val colTitle = first.optString("collectionName", first.optString("trackName", "Apple Music"))
        val colArtist = first.optString("artistName", "")
        val colCover = first.optString("artworkUrl100", "").replace("100x100bb", "600x600bb").ifEmpty { null }

        val tracks = mutableListOf<ResolvedTrack>()
        val seenIds = mutableSetOf<String>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            if (item.optString("wrapperType") != "track") continue
            val tTitle = item.optString("trackName", "Track")
            val tArtist = item.optString("artistName", colArtist)
            val tAlbum = item.optString("collectionName", colTitle)
            val tDur = item.optLong("trackTimeMillis", 0L).takeIf { it > 0 }?.let { it / 1000.0 }
            val tCover = item.optString("artworkUrl100", "").replace("100x100bb", "600x600bb").ifEmpty { colCover }
            val baseId = item.optString("trackId", "${id}_$i")
            val tid = if (seenIds.add(baseId)) baseId else "${baseId}_$i"
            val query = listOf(tArtist, tTitle).filter { it.isNotBlank() }.joinToString(" - ")
            tracks += ResolvedTrack(
                id = tid,
                title = tTitle,
                artist = tArtist,
                album = tAlbum,
                durationSec = tDur,
                coverUrl = tCover,
                queryUrl = "ytsearch1:$query",
            )
            if (isTrack) break
        }
        return ResolvedCollection(
            kind = if (isTrack || tracks.size <= 1) "track" else "album",
            title = if (isTrack && tracks.isNotEmpty()) tracks[0].title else colTitle,
            owner = colArtist,
            coverUrl = colCover,
            sourceUrl = sourceUrl,
            tracks = tracks,
        )
    }

    fun downloadBytes(url: String, maxBytes: Long = 10L * 1024L * 1024L): ByteArray? = try {
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body ?: return@use null
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) return@use null
            val bytes = body.bytes()
            if (bytes.size > maxBytes) null else bytes
        }
    } catch (_: Throwable) {
        null
    }

    private fun fetchText(url: String): String {
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} from $url")
            }
            return resp.body?.string() ?: throw IllegalStateException("Empty response from $url")
        }
    }

    private fun extractSpotifyCover(entity: JSONObject): String? {
        val sources = entity.optJSONObject("coverArt")?.optJSONArray("sources")
        if (sources != null && sources.length() > 0) {
            var bestUrl: String? = null
            var bestWidth = -1
            for (i in 0 until sources.length()) {
                val s = sources.optJSONObject(i) ?: continue
                val w = s.optInt("width", 0)
                if (w >= bestWidth) {
                    bestWidth = w
                    bestUrl = s.optString("url", "").ifEmpty { null }
                }
            }
            if (bestUrl != null) return bestUrl
        }
        val images = entity.optJSONObject("visualIdentity")?.optJSONArray("image")
        if (images != null && images.length() > 0) {
            return images.optJSONObject(0)?.optString("url", "")?.ifEmpty { null }
        }
        return null
    }

    private fun extractArtists(arr: org.json.JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        val names = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val n = arr.optJSONObject(i)?.optString("name", "") ?: ""
            if (n.isNotEmpty()) names += n
        }
        return names.joinToString(", ")
    }
}
