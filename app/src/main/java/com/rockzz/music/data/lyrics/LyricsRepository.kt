package com.rockzz.music.data.lyrics

import com.rockzz.music.data.innertube.InnerTubeClient
import com.rockzz.music.data.offline.OfflineStorage
import com.rockzz.music.domain.model.LyricsResult
import com.rockzz.music.domain.model.Track
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class LyricsRepository @Inject constructor(
    private val httpClient: HttpClient,
    private val json: Json,
    private val innerTubeClient: InnerTubeClient,
    private val offlineStorage: OfflineStorage
) {
    private val cache = ConcurrentHashMap<String, LyricsResult>()

    suspend fun getLyrics(track: Track): Result<LyricsResult> {
        cache[track.id]?.let { return Result.success(it) }

        offlineStorage.readLyrics(track.id)?.let { offline ->
            cache[track.id] = offline
            return Result.success(offline)
        }

        val cleanTitle = LyricsParser.cleanTitle(track.title)
        val cleanArtist = LyricsParser.cleanArtist(track.artist)

        val lrcDirect = runCatching {
            fetchLrcLibGet(cleanTitle, cleanArtist, track.durationMs)
        }.getOrNull()
        if (lrcDirect != null && lrcDirect.isSynced) {
            cache[track.id] = lrcDirect
            return Result.success(lrcDirect)
        }

        val lrcSearch = runCatching {
            fetchLrcLibSearch(cleanTitle, cleanArtist, track.durationMs)
        }.getOrNull()
        if (lrcSearch != null && lrcSearch.isSynced) {
            cache[track.id] = lrcSearch
            return Result.success(lrcSearch)
        }

        val ytLyrics = innerTubeClient.fetchYouTubeLyrics(track.id).getOrNull()
        if (ytLyrics != null && ytLyrics.lines.isNotEmpty()) {
            cache[track.id] = ytLyrics
            return Result.success(ytLyrics)
        }

        val fallbackPlain = lrcDirect ?: lrcSearch
        if (fallbackPlain != null && fallbackPlain.lines.isNotEmpty()) {
            cache[track.id] = fallbackPlain
            return Result.success(fallbackPlain)
        }

        return Result.success(LyricsResult())
    }

    private suspend fun fetchLrcLibGet(
        title: String,
        artist: String,
        durationMs: Long
    ): LyricsResult? {
        if (title.isBlank() || artist.isBlank()) return null
        val resp = httpClient.get("https://lrclib.net/api/get") {
            header(HttpHeaders.UserAgent, LRCLIB_USER_AGENT)
            parameter("track_name", title)
            parameter("artist_name", artist)
            if (durationMs > 0L) {
                parameter("duration", (durationMs / 1000L).toInt())
            }
        }
        if (!resp.status.isSuccess()) return null
        val obj = json.parseToJsonElement(resp.bodyAsText()) as? JsonObject ?: return null
        return parseLrcLibItem(obj)
    }

    private suspend fun fetchLrcLibSearch(
        title: String,
        artist: String,
        durationMs: Long
    ): LyricsResult? {
        val query = "$title $artist".trim()
        if (query.isBlank()) return null
        val resp = httpClient.get("https://lrclib.net/api/search") {
            header(HttpHeaders.UserAgent, LRCLIB_USER_AGENT)
            parameter("q", query)
        }
        if (!resp.status.isSuccess()) return null
        val arr = json.parseToJsonElement(resp.bodyAsText()) as? JsonArray ?: return null
        val candidates = arr.mapNotNull { it as? JsonObject }
        if (candidates.isEmpty()) return null

        val targetSec = if (durationMs > 0L) durationMs / 1000.0 else null
        val sorted = candidates.sortedWith(
            compareByDescending<JsonObject> { !(it["syncedLyrics"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank() }
                .thenBy { item ->
                    val dur = (item["duration"] as? JsonPrimitive)?.doubleOrNull
                    if (targetSec != null && dur != null) abs(dur - targetSec) else 0.0
                }
        )
        return sorted.firstNotNullOfOrNull(::parseLrcLibItem)
    }

    private fun parseLrcLibItem(obj: JsonObject): LyricsResult? {
        val synced = (obj["syncedLyrics"] as? JsonPrimitive)?.contentOrNull
        if (!synced.isNullOrBlank()) {
            val lines = LyricsParser.parseLrc(synced)
            if (lines.isNotEmpty()) {
                return LyricsResult(lines = lines, isSynced = true, source = "LRCLIB")
            }
        }
        val plain = (obj["plainLyrics"] as? JsonPrimitive)?.contentOrNull
        if (!plain.isNullOrBlank()) {
            val result = LyricsParser.fromPlainText(plain, source = "LRCLIB")
            if (result.lines.isNotEmpty()) return result
        }
        return null
    }

    companion object {
        private const val LRCLIB_USER_AGENT = "Rockzz/1.0 (Android Music Player)"
    }
}
