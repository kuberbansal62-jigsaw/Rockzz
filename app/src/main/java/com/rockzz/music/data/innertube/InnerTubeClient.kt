package com.rockzz.music.data.innertube

import com.rockzz.music.data.local.AccountPreferences
import com.rockzz.music.data.lyrics.LyricsParser
import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.LyricLine
import com.rockzz.music.domain.model.LyricsResult
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class InnerTubeClient @Inject constructor(
    private val httpClient: HttpClient,
    private val json: Json,
    private val accountPreferences: AccountPreferences
) {
    private data class ClientProfile(
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val osName: String? = null,
        val osVersion: String? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val platform: String? = null,
        val host: String = MUSIC_BASE_URL,
        val useApiFormatV2: Boolean = false,
        val needsVisitorData: Boolean = false
    )

    private data class MusicAuth(
        val cookie: String? = null,
        val pageId: String? = null
    )

    private val webRemix = ClientProfile(
        clientName = "WEB_REMIX",
        clientVersion = "1.20260804.16.00",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36",
        host = MUSIC_BASE_URL
    )

    private val visionOsProfile = ClientProfile(
        clientName = "VISIONOS",
        clientVersion = "1.04",
        userAgent = "com.google.visionos.youtube/1.04(RealityDevice17,1; U; CPU visionOS 26_6_0 like Mac OS X; ${Locale.getDefault().country.ifBlank { "US" }})",
        osName = "visionOS",
        osVersion = "26.6.0.23O770",
        deviceMake = "Apple",
        deviceModel = "RealityDevice17,1",
        platform = "MOBILE",
        host = GAPIS_BASE_URL,
        useApiFormatV2 = true,
        needsVisitorData = true
    )

    private val playerProfiles = listOf(
        visionOsProfile,
        ClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            osName = "Android",
            osVersion = "12L",
            host = YOUTUBE_BASE_URL,
            needsVisitorData = true
        ),
        ClientProfile(
            clientName = "IOS",
            clientVersion = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_1 like Mac OS X)",
            osName = "iOS",
            osVersion = "18.3.1.22D72",
            host = YOUTUBE_BASE_URL,
            needsVisitorData = true
        ),
        ClientProfile(
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            osName = "Android",
            osVersion = "14",
            host = YOUTUBE_BASE_URL,
            needsVisitorData = true
        )
    )

    private val visitorMutex = Mutex()
    private val visitorCache = mutableMapOf<String, Pair<String, Long>>()

    suspend fun fetchHomeSections(): Result<List<HomeSection>> = runCatching {
        val auth = currentMusicAuth()
        val body = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("browseId", "FEmusic_home")
        }
        val root = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, body, auth)
        InnerTubeParser.parseHomeSections(root)
    }

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResults> = runCatching {
        val auth = currentMusicAuth()
        val body = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("query", query)
            filter.params?.let { put("params", it) }
        }
        val root = postJson("${webRemix.host}/search?prettyPrint=false", webRemix, body, auth)
        InnerTubeParser.parseSearchResults(root)
    }

    suspend fun fetchCollectionDetail(browseId: String): Result<CollectionDetail> = runCatching {
        val auth = currentMusicAuth()
        val body = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("browseId", browseId)
        }
        val root = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, body, auth)
        InnerTubeParser.parseCollectionDetail(browseId, root)
    }

    suspend fun fetchAvailableProfiles(cookieOverride: String? = null): Result<List<YouTubeProfileOption>> =
        runCatching {
            val saved = accountPreferences.getAccount()
            val cookie = cookieOverride ?: saved.cookie.takeIf { it.isNotBlank() }
                ?: return@runCatching emptyList()
            val auth = MusicAuth(cookie = cookie, pageId = saved.pageId.takeIf { it.isNotBlank() })
            val body = buildJsonObject {
                putContext(webRemix)
                put("callType", "ACCOUNT_MENU")
            }
            val root = postJson(
                url = "${webRemix.host}/account/accounts_list?prettyPrint=false",
                profile = webRemix,
                payload = body,
                auth = auth
            )
            InnerTubeParser.parseAccountsList(root)
        }

    suspend fun fetchAccountInfo(cookie: String, pageId: String = ""): Result<YouTubeAccount> =
        runCatching {
            val effectivePageId = pageId.takeIf { it.isNotBlank() }
            val auth = MusicAuth(cookie = cookie, pageId = effectivePageId)
            val body = buildJsonObject {
                putContext(webRemix, pageId = effectivePageId)
            }
            val root = postJson(
                url = "${webRemix.host}/account/account_menu?prettyPrint=false",
                profile = webRemix,
                payload = body,
                auth = auth
            )
            InnerTubeParser.parseAccountMenu(root, cookie, pageId)
                ?: YouTubeAccount(name = "YouTube Music", cookie = cookie, pageId = pageId)
        }

    suspend fun fetchLibraryPlaylists(): Result<List<MediaCollection>> = runCatching {
        val auth = currentMusicAuth()
        val body = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("browseId", "FEmusic_liked_playlists")
        }
        val root = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, body, auth)
        val parsed = InnerTubeParser.parseLibraryPlaylists(root)
        val likedMusic = MediaCollection(
            id = "VLLM",
            title = "Liked Music",
            subtitle = "YouTube Music",
            thumbnailUrl = "",
            type = CollectionType.PLAYLIST
        )
        if (parsed.any { it.id == "VLLM" || it.id == "LM" }) {
            parsed
        } else {
            listOf(likedMusic) + parsed
        }
    }

    suspend fun fetchYouTubeLyrics(videoId: String): Result<LyricsResult> = runCatching {
        val auth = currentMusicAuth()
        val nextBody = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("videoId", videoId)
        }
        val nextRoot = postJson("${webRemix.host}/next?prettyPrint=false", webRemix, nextBody, auth)
        val browseId = findLyricsBrowseId(nextRoot)
            ?: return@runCatching LyricsResult()

        val browseBody = buildJsonObject {
            putContext(webRemix, pageId = auth.pageId)
            put("browseId", browseId)
        }
        val browseRoot = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, browseBody, auth)
        parseYouTubeLyricsBrowse(browseRoot)
    }

    private fun findLyricsBrowseId(root: JsonObject): String? {
        val tabs = ((root["contents"] as? JsonObject)
            ?.get("singleColumnMusicWatchNextResultsRenderer") as? JsonObject)
            ?.let { it["tabbedRenderer"] as? JsonObject }
            ?.let { it["watchNextTabbedResultsRenderer"] as? JsonObject }
            ?.get("tabs") as? JsonArray
            ?: return null

        for (tab in tabs) {
            val renderer = (tab as? JsonObject)?.get("tabRenderer") as? JsonObject ?: continue
            val endpoint = renderer["endpoint"] as? JsonObject
            val browseId = (endpoint?.get("browseEndpoint") as? JsonObject)
                ?.get("browseId")
                ?.let { (it as? JsonPrimitive)?.contentOrNull }
            val title = (renderer["title"] as? JsonPrimitive)?.contentOrNull
            if (!browseId.isNullOrBlank() &&
                (title.equals("Lyrics", ignoreCase = true) || browseId.startsWith("MPLY"))
            ) {
                return browseId
            }
        }
        return null
    }

    private fun parseYouTubeLyricsBrowse(root: JsonObject): LyricsResult {
        val timedRenderer = findObjectByKey(root, "musicTimedLyricsRenderer")
        if (timedRenderer != null) {
            val timedData = timedRenderer["timedLyricsData"] as? JsonArray
            val lines = timedData.orEmpty().mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val text = (obj["lyricLine"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                val startMs = (obj["cueRange"] as? JsonObject)
                    ?.get("startTimeMilliseconds")
                    ?.let { (it as? JsonPrimitive)?.longOrNull }
                    ?: return@mapNotNull null
                if (text.isBlank()) null else LyricLine(timeMs = startMs, text = text)
            }
            if (lines.isNotEmpty()) {
                return LyricsResult(
                    lines = LyricsParser.distributeWordTimings(lines),
                    isSynced = true,
                    source = "YouTube Music"
                )
            }
        }

        val descRenderer = findObjectByKey(root, "musicDescriptionShelfRenderer")
        val runs = (descRenderer?.get("description") as? JsonObject)?.get("runs") as? JsonArray
        val plain = runs.orEmpty()
            .mapNotNull { ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull }
            .joinToString("")
        val lines = plain.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { LyricLine(timeMs = -1L, text = it) }
        return if (lines.isNotEmpty()) {
            LyricsResult(lines = lines, isSynced = false, source = "YouTube Music")
        } else {
            LyricsResult()
        }
    }

    private fun findObjectByKey(element: JsonElement, targetKey: String): JsonObject? {
        return when (element) {
            is JsonArray -> element.firstNotNullOfOrNull { findObjectByKey(it, targetKey) }
            is JsonObject -> {
                (element[targetKey] as? JsonObject)?.let { return it }
                element.values.firstNotNullOfOrNull { child ->
                    if (child is JsonObject || child is JsonArray) findObjectByKey(child, targetKey) else null
                }
            }
            else -> null
        }
    }

    suspend fun invalidateVisitorData() {
        visitorMutex.withLock {
            visitorCache.clear()
        }
    }

    suspend fun resolveAudioStream(
        videoId: String,
        forceFreshVisitor: Boolean = false
    ): Result<StreamInfo> {
        if (forceFreshVisitor) {
            invalidateVisitorData()
        }
        var lastError: Throwable? = null
        for (profile in playerProfiles) {
            val attempt = tryResolveWithProfile(profile, videoId, allowRetryWithFreshVisitor = !forceFreshVisitor)
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(
            lastError ?: IllegalStateException("Unable to resolve audio stream for $videoId")
        )
    }

    private suspend fun tryResolveWithProfile(
        profile: ClientProfile,
        videoId: String,
        allowRetryWithFreshVisitor: Boolean
    ): Result<StreamInfo> {
        val attempt = runCatching {
            val visitorData = if (profile.needsVisitorData) {
                getOrFetchVisitorData(profile)
            } else {
                null
            }
            val cpn = generateCpn()
            val body = buildJsonObject {
                putContext(profile, visitorData = visitorData)
                put("videoId", videoId)
                put("cpn", cpn)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
            }
            val tParam = generateTParameter()
            val url = "${profile.host}/player?prettyPrint=false&t=$tParam&id=$videoId"
            val root = postJson(url, profile, body, visitorId = visitorData)
            InnerTubeParser.parsePlayerResponse(
                videoId = videoId,
                root = root,
                userAgent = profile.userAgent,
                clientName = profile.clientName
            ).getOrThrow()
        }
        if (attempt.isSuccess) return attempt

        if (allowRetryWithFreshVisitor && profile.needsVisitorData) {
            visitorMutex.withLock { visitorCache.remove(profile.clientName) }
            return tryResolveWithProfile(profile, videoId, allowRetryWithFreshVisitor = false)
        }
        return attempt
    }

    private suspend fun currentMusicAuth(): MusicAuth {
        val acc = accountPreferences.getAccount()
        return MusicAuth(
            cookie = acc.cookie.takeIf { it.isNotBlank() },
            pageId = acc.pageId.takeIf { it.isNotBlank() }
        )
    }

    private suspend fun getOrFetchVisitorData(profile: ClientProfile): String? {
        return visitorMutex.withLock {
            val now = System.currentTimeMillis()
            visitorCache[profile.clientName]?.let { (existing, fetchedAt) ->
                if (now - fetchedAt < VISITOR_TTL_MS) return@withLock existing
            }
            val body = buildJsonObject {
                putContext(profile, visitorData = null)
            }
            val resp = runCatching {
                postJson("$YOUTUBE_BASE_URL/visitor_id?prettyPrint=false", profile, body)
            }.getOrNull()
            val vd = (resp?.get("responseContext") as? JsonObject)
                ?.get("visitorData")
                ?.let { (it as? JsonPrimitive)?.contentOrNull }
            if (!vd.isNullOrBlank()) {
                visitorCache[profile.clientName] = vd to System.currentTimeMillis()
            }
            vd
        }
    }

    private suspend fun postJson(
        url: String,
        profile: ClientProfile,
        payload: JsonObject,
        auth: MusicAuth = MusicAuth(),
        visitorId: String? = null
    ): JsonObject {
        val activeCookie = if (profile.host == MUSIC_BASE_URL) auth.cookie else null
        val activePageId = if (profile.host == MUSIC_BASE_URL) auth.pageId else null
        val authHeader = activeCookie?.let { InnerTubeParser.computeSapiSidHash(it) }

        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.UserAgent, profile.userAgent)
            if (profile.useApiFormatV2) {
                header("X-Goog-Api-Format-Version", "2")
            } else {
                header("X-YouTube-Client-Name", clientNameId(profile.clientName))
                header("X-YouTube-Client-Version", profile.clientVersion)
            }
            if (!visitorId.isNullOrBlank()) {
                header("X-Goog-Visitor-Id", visitorId)
            }
            if (profile.host == MUSIC_BASE_URL) {
                header(HttpHeaders.Origin, "https://music.youtube.com")
                header(HttpHeaders.Referrer, "https://music.youtube.com/")
                header("X-Origin", "https://music.youtube.com")
            }
            if (!activeCookie.isNullOrBlank()) {
                header(HttpHeaders.Cookie, activeCookie)
                if (!authHeader.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, authHeader)
                }
                header("X-Goog-AuthUser", "0")
                if (!activePageId.isNullOrBlank()) {
                    header("X-Goog-PageId", activePageId)
                }
            }
            setBody(payload.toString())
        }
        val raw = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw IllegalStateException("InnerTube HTTP ${response.status.value}: ${raw.take(200)}")
        }
        return json.parseToJsonElement(raw) as? JsonObject
            ?: throw IllegalStateException("Unexpected InnerTube response format")
    }

    private fun kotlinx.serialization.json.JsonObjectBuilder.putContext(
        profile: ClientProfile,
        visitorData: String? = null,
        pageId: String? = null
    ) {
        val locale = Locale.getDefault()
        val hl = locale.language.ifBlank { "en" }
        val gl = locale.country.ifBlank { "US" }
        putJsonObject("context") {
            putJsonObject("client") {
                put("clientName", profile.clientName)
                put("clientVersion", profile.clientVersion)
                put("hl", hl)
                put("gl", gl)
                profile.osName?.let { put("osName", it) }
                profile.osVersion?.let { put("osVersion", it) }
                profile.deviceMake?.let { put("deviceMake", it) }
                profile.deviceModel?.let { put("deviceModel", it) }
                profile.platform?.let { put("platform", it) }
                visitorData?.takeIf { it.isNotBlank() }?.let { put("visitorData", it) }
            }
            if (!pageId.isNullOrBlank()) {
                putJsonObject("user") {
                    put("onBehalfOfUser", pageId)
                }
            }
        }
    }

    private fun generateCpn(): String = randomToken(16)

    private fun generateTParameter(): String = randomToken(12)

    private fun randomToken(length: Int): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
        return buildString(length) {
            repeat(length) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    private fun clientNameId(name: String): String = when (name) {
        "WEB_REMIX" -> "67"
        "VISIONOS" -> "101"
        "ANDROID_MUSIC" -> "21"
        "IOS_MUSIC" -> "26"
        "IOS" -> "5"
        "ANDROID_VR" -> "28"
        "ANDROID" -> "3"
        else -> "1"
    }

    companion object {
        private const val MUSIC_BASE_URL = "https://music.youtube.com/youtubei/v1"
        private const val YOUTUBE_BASE_URL = "https://www.youtube.com/youtubei/v1"
        private const val GAPIS_BASE_URL = "https://youtubei.googleapis.com/youtubei/v1"
        private const val VISITOR_TTL_MS = 60 * 60 * 1000L
    }
}
