package com.rockzz.music.data.innertube

import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InnerTubeClient @Inject constructor(
    private val httpClient: HttpClient,
    private val json: Json
) {
    private data class ClientProfile(
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val osName: String? = null,
        val osVersion: String? = null,
        val host: String = MUSIC_BASE_URL
    )

    private val webRemix = ClientProfile(
        clientName = "WEB_REMIX",
        clientVersion = "1.20250401.01.00",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36",
        host = MUSIC_BASE_URL
    )

    private val playerProfiles = listOf(
        ClientProfile(
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.16.53",
            userAgent = "com.google.android.apps.youtube.music/7.16.53 (Linux; U; Android 14) gzip",
            osName = "Android",
            osVersion = "14",
            host = MUSIC_BASE_URL
        ),
        ClientProfile(
            clientName = "IOS_MUSIC",
            clientVersion = "7.16",
            userAgent = "com.google.ios.youtubemusic/7.16 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)",
            osName = "iOS",
            osVersion = "17.5.1.21F90",
            host = MUSIC_BASE_URL
        ),
        ClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            osName = "Android",
            osVersion = "12L",
            host = YOUTUBE_BASE_URL
        ),
        ClientProfile(
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            osName = "Android",
            osVersion = "14",
            host = YOUTUBE_BASE_URL
        )
    )

    suspend fun fetchHomeSections(): Result<List<HomeSection>> = runCatching {
        val body = buildJsonObject {
            putContext(webRemix)
            put("browseId", "FEmusic_home")
        }
        val root = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, body)
        InnerTubeParser.parseHomeSections(root)
    }

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResults> = runCatching {
        val body = buildJsonObject {
            putContext(webRemix)
            put("query", query)
            filter.params?.let { put("params", it) }
        }
        val root = postJson("${webRemix.host}/search?prettyPrint=false", webRemix, body)
        InnerTubeParser.parseSearchResults(root)
    }

    suspend fun fetchCollectionDetail(browseId: String): Result<CollectionDetail> = runCatching {
        val body = buildJsonObject {
            putContext(webRemix)
            put("browseId", browseId)
        }
        val root = postJson("${webRemix.host}/browse?prettyPrint=false", webRemix, body)
        InnerTubeParser.parseCollectionDetail(browseId, root)
    }

    suspend fun resolveAudioStream(videoId: String): Result<StreamInfo> {
        var lastError: Throwable? = null
        for (profile in playerProfiles) {
            val attempt = runCatching {
                val body = buildJsonObject {
                    putContext(profile)
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }
                val root = postJson("${profile.host}/player?prettyPrint=false", profile, body)
                InnerTubeParser.parsePlayerResponse(videoId, root).getOrThrow()
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(
            lastError ?: IllegalStateException("Unable to resolve audio stream for $videoId")
        )
    }

    private suspend fun postJson(
        url: String,
        profile: ClientProfile,
        payload: JsonObject
    ): JsonObject {
        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.UserAgent, profile.userAgent)
            header("X-YouTube-Client-Name", clientNameId(profile.clientName))
            header("X-YouTube-Client-Version", profile.clientVersion)
            header(HttpHeaders.Origin, "https://music.youtube.com")
            header(HttpHeaders.Referrer, "https://music.youtube.com/")
            setBody(payload.toString())
        }
        val raw = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw IllegalStateException("InnerTube HTTP ${response.status.value}: ${raw.take(200)}")
        }
        return json.parseToJsonElement(raw) as? JsonObject
            ?: throw IllegalStateException("Unexpected InnerTube response format")
    }

    private fun kotlinx.serialization.json.JsonObjectBuilder.putContext(profile: ClientProfile) {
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
            }
        }
    }

    private fun clientNameId(name: String): String = when (name) {
        "WEB_REMIX" -> "67"
        "ANDROID_MUSIC" -> "21"
        "IOS_MUSIC" -> "26"
        "ANDROID_VR" -> "28"
        "ANDROID" -> "3"
        else -> "1"
    }

    companion object {
        private const val MUSIC_BASE_URL = "https://music.youtube.com/youtubei/v1"
        private const val YOUTUBE_BASE_URL = "https://www.youtube.com/youtubei/v1"
    }
}
