package com.rockzz.music.data.innertube

import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import com.rockzz.music.domain.model.Track
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object InnerTubeParser {

    fun parseHomeSections(root: JsonObject): List<HomeSection> {
        val sections = mutableListOf<HomeSection>()
        val sectionList = root
            .obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.obj()
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return emptyList()

        for (item in sectionList) {
            val obj = item.obj() ?: continue
            obj.obj("musicCarouselShelfRenderer")?.let { carousel ->
                val title = carousel.obj("header")
                    ?.obj("musicCarouselShelfBasicHeaderRenderer")
                    ?.obj("title")
                    ?.runsText()
                    ?.takeIf { it.isNotBlank() } ?: "Discover"

                val tracks = mutableListOf<Track>()
                val collections = mutableListOf<MediaCollection>()

                for (content in carousel.arr("contents").orEmpty()) {
                    val contentObj = content.obj() ?: continue
                    contentObj.obj("musicResponsiveListItemRenderer")?.let { renderer ->
                        parseResponsiveItemAsTrack(renderer)?.let(tracks::add)
                    }
                    contentObj.obj("musicTwoRowItemRenderer")?.let { renderer ->
                        val watchId = renderer.obj("navigationEndpoint")
                            ?.obj("watchEndpoint")
                            ?.str("videoId")
                        if (!watchId.isNullOrBlank()) {
                            parseTwoRowAsTrack(renderer, watchId)?.let(tracks::add)
                        } else {
                            parseTwoRowAsCollection(renderer)?.let(collections::add)
                        }
                    }
                }

                if (tracks.isNotEmpty() || collections.isNotEmpty()) {
                    sections.add(HomeSection(title = title, tracks = tracks, collections = collections))
                }
            }

            obj.obj("musicShelfRenderer")?.let { shelf ->
                val title = shelf.obj("title")?.runsText()?.takeIf { it.isNotBlank() } ?: "Tracks"
                val tracks = shelf.arr("contents").orEmpty().mapNotNull { content ->
                    content.obj()?.obj("musicResponsiveListItemRenderer")?.let {
                        parseResponsiveItemAsTrack(it)
                    }
                }
                if (tracks.isNotEmpty()) {
                    sections.add(HomeSection(title = title, tracks = tracks))
                }
            }
        }
        return sections
    }

    fun parseSearchResults(root: JsonObject): SearchResults {
        val tracks = mutableListOf<Track>()
        val collections = mutableListOf<MediaCollection>()

        val tabs = root
            .obj("contents")
            ?.obj("tabbedSearchResultsRenderer")
            ?.arr("tabs")
            ?: return SearchResults()

        val sectionContents = tabs.firstOrNull()?.obj()
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return SearchResults()

        for (section in sectionContents) {
            val shelf = section.obj()?.obj("musicShelfRenderer") ?: continue
            for (content in shelf.arr("contents").orEmpty()) {
                val renderer = content.obj()?.obj("musicResponsiveListItemRenderer") ?: continue
                val track = parseResponsiveItemAsTrack(renderer)
                if (track != null) {
                    tracks.add(track)
                } else {
                    parseResponsiveItemAsCollection(renderer)?.let(collections::add)
                }
            }
        }

        return SearchResults(tracks = tracks, collections = collections)
    }

    fun parseCollectionDetail(browseId: String, root: JsonObject): CollectionDetail {
        val twoColumn = root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
        val headerObj = twoColumn
            ?.arr("tabs")?.firstOrNull()?.obj()
            ?.obj("tabRenderer")?.obj("content")
            ?.obj("sectionListRenderer")?.arr("contents")?.firstOrNull()?.obj()
            ?.obj("musicResponsiveHeaderRenderer")
            ?: root.obj("header")?.obj("musicDetailHeaderRenderer")

        val title = headerObj?.obj("title")?.runsText().orEmpty().ifBlank { "Playlist" }
        val subtitle = headerObj?.obj("subtitle")?.runsText().orEmpty()
        val headerThumb = headerObj?.obj("thumbnail")?.extractThumbnail().orEmpty()

        val tracks = mutableListOf<Track>()
        val secondaryContents = twoColumn
            ?.obj("secondaryContents")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: root.obj("contents")
                ?.obj("singleColumnBrowseResultsRenderer")
                ?.arr("tabs")?.firstOrNull()?.obj()
                ?.obj("tabRenderer")?.obj("content")
                ?.obj("sectionListRenderer")?.arr("contents")
            ?: JsonArray(emptyList())

        for (section in secondaryContents) {
            val sectionObj = section.obj() ?: continue
            val items = sectionObj.obj("musicPlaylistShelfRenderer")?.arr("contents")
                ?: sectionObj.obj("musicShelfRenderer")?.arr("contents")
                ?: continue

            for (item in items) {
                val renderer = item.obj()?.obj("musicResponsiveListItemRenderer") ?: continue
                parseResponsiveItemAsTrack(renderer, fallbackThumbnail = headerThumb, fallbackAlbum = title)
                    ?.let(tracks::add)
            }
        }

        return CollectionDetail(
            id = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = headerThumb.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
            tracks = tracks
        )
    }

    fun parsePlayerResponse(
        videoId: String,
        root: JsonObject,
        nowEpochMs: Long = System.currentTimeMillis(),
        userAgent: String = ""
    ): Result<StreamInfo> {
        val playability = root.obj("playabilityStatus")
        val status = playability?.str("status")
        if (status != "OK") {
            val reason = playability?.str("reason")
                ?: playability?.obj("errorScreen")?.obj("playerErrorMessageRenderer")?.obj("reason")?.runsText()
                ?: "Playback unavailable ($status)"
            return Result.failure(IllegalStateException(reason))
        }

        val adaptiveFormats = root.obj("streamingData")?.arr("adaptiveFormats").orEmpty()
        val audioCandidates = adaptiveFormats.mapNotNull { el ->
            val fmt = el.obj() ?: return@mapNotNull null
            val mimeType = fmt.str("mimeType").orEmpty()
            val url = fmt.str("url")
            if (!mimeType.startsWith("audio/") || url.isNullOrBlank()) return@mapNotNull null
            val bitrate = fmt.int("bitrate") ?: 0
            val itag = fmt.int("itag") ?: 0
            AudioCandidate(url = url, mimeType = mimeType, bitrate = bitrate, itag = itag)
        }

        val best = audioCandidates
            .sortedWith(
                compareByDescending<AudioCandidate> { it.mimeType.contains("mp4a") || it.mimeType.contains("opus") }
                    .thenByDescending { it.bitrate }
            )
            .firstOrNull()
            ?: return Result.failure(
                IllegalStateException("No direct audio stream found (ciphered or unsupported format)")
            )

        val expireSec = Regex("[?&]expire=(\\d+)").find(best.url)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val expiresAtMs = if (expireSec != null) expireSec * 1000L else nowEpochMs + DEFAULT_STREAM_TTL_MS

        return Result.success(
            StreamInfo(
                videoId = videoId,
                url = best.url,
                mimeType = best.mimeType,
                bitrate = best.bitrate,
                expiresAtEpochMs = expiresAtMs,
                userAgent = userAgent
            )
        )
    }

    private fun parseResponsiveItemAsTrack(
        renderer: JsonObject,
        fallbackThumbnail: String = "",
        fallbackAlbum: String? = null
    ): Track? {
        val videoId = renderer.obj("playlistItemData")?.str("videoId")
            ?: renderer.obj("overlay")
                ?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")
                ?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")
                ?.obj("watchEndpoint")
                ?.str("videoId")
            ?: renderer.arr("flexColumns")
                ?.firstOrNull()?.obj()
                ?.obj("musicResponsiveListItemFlexColumnRenderer")
                ?.obj("text")?.arr("runs")
                ?.firstOrNull()?.obj()
                ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: return null

        val flexColumns = renderer.arr("flexColumns").orEmpty()
        val title = flexColumns.getOrNull(0)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")?.runsText().orEmpty()
        if (title.isBlank()) return null

        val metaParts = flexColumns.getOrNull(1)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")?.runsParts().orEmpty()
            .filter { it != " • " && it != "•" && it.isNotBlank() }

        val durationPart = metaParts.lastOrNull { isDurationString(it) }
        val durationMs = durationPart?.let(::parseDurationMs) ?: 0L
        val nonDurationParts = metaParts.filterNot { isDurationString(it) || isMediaTypeLabel(it) }

        val artist = nonDurationParts.firstOrNull().orEmpty().ifBlank { "Unknown Artist" }
        val album = nonDurationParts.getOrNull(1) ?: fallbackAlbum

        val thumb = renderer.obj("thumbnail")?.extractThumbnail().orEmpty().ifBlank { fallbackThumbnail }

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            thumbnailUrl = thumb
        )
    }

    private fun parseResponsiveItemAsCollection(renderer: JsonObject): MediaCollection? {
        val nav = renderer.obj("navigationEndpoint")?.obj("browseEndpoint") ?: return null
        val browseId = nav.str("browseId") ?: return null
        val flexColumns = renderer.arr("flexColumns").orEmpty()
        val title = flexColumns.getOrNull(0)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")?.runsText().orEmpty()
        if (title.isBlank()) return null

        val subtitle = flexColumns.getOrNull(1)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")?.runsText().orEmpty()
        val thumb = renderer.obj("thumbnail")?.extractThumbnail().orEmpty()
        val type = when {
            browseId.startsWith("MPRE") || subtitle.contains("Album", ignoreCase = true) -> CollectionType.ALBUM
            browseId.startsWith("UC") -> CollectionType.ARTIST
            else -> CollectionType.PLAYLIST
        }

        return MediaCollection(
            id = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb,
            type = type
        )
    }

    private fun parseTwoRowAsTrack(renderer: JsonObject, videoId: String): Track? {
        val title = renderer.obj("title")?.runsText().orEmpty()
        if (title.isBlank()) return null
        val subtitle = renderer.obj("subtitle")?.runsParts().orEmpty()
            .filter { it != " • " && it != "•" && it.isNotBlank() }
            .filterNot(::isMediaTypeLabel)
            .joinToString(", ")
            .ifBlank { "Unknown Artist" }
        val thumb = renderer.obj("thumbnailRenderer")?.extractThumbnail().orEmpty()
        return Track(
            id = videoId,
            title = title,
            artist = subtitle,
            thumbnailUrl = thumb
        )
    }

    private fun parseTwoRowAsCollection(renderer: JsonObject): MediaCollection? {
        val browseId = renderer.obj("navigationEndpoint")
            ?.obj("browseEndpoint")
            ?.str("browseId")
            ?: return null
        val title = renderer.obj("title")?.runsText().orEmpty()
        if (title.isBlank()) return null
        val subtitle = renderer.obj("subtitle")?.runsText().orEmpty()
        val thumb = renderer.obj("thumbnailRenderer")?.extractThumbnail().orEmpty()
        val type = when {
            browseId.startsWith("MPRE") || subtitle.contains("Album", ignoreCase = true) -> CollectionType.ALBUM
            browseId.startsWith("UC") -> CollectionType.ARTIST
            else -> CollectionType.PLAYLIST
        }
        return MediaCollection(
            id = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb,
            type = type
        )
    }

    internal fun parseDurationMs(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 0L
        }
    }

    private fun isDurationString(text: String): Boolean =
        Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$").matches(text.trim())

    private fun isMediaTypeLabel(text: String): Boolean {
        val t = text.trim()
        return t.equals("Song", ignoreCase = true) ||
            t.equals("Video", ignoreCase = true) ||
            t.equals("Single", ignoreCase = true) ||
            t.equals("Album", ignoreCase = true) ||
            t.equals("EP", ignoreCase = true)
    }

    private fun JsonObject.extractThumbnail(): String {
        val url = obj("musicThumbnailRenderer")
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.lastOrNull()?.obj()
            ?.str("url")
            ?: obj("croppedSquareThumbnailRenderer")
                ?.obj("thumbnail")
                ?.arr("thumbnails")
                ?.lastOrNull()?.obj()
                ?.str("url")
            ?: arr("thumbnails")
                ?.lastOrNull()?.obj()
                ?.str("url")
            ?: return ""

        return url.replace(Regex("=w\\d+-h\\d+"), "=w544-h544")
    }

    private fun JsonObject.runsText(): String =
        arr("runs").orEmpty().mapNotNull { it.obj()?.str("text") }.joinToString("")

    private fun JsonObject.runsParts(): List<String> =
        arr("runs").orEmpty().mapNotNull { it.obj()?.str("text") }

    private fun JsonElement.obj(): JsonObject? = this as? JsonObject
    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

    private data class AudioCandidate(
        val url: String,
        val mimeType: String,
        val bitrate: Int,
        val itag: Int
    )

    private const val DEFAULT_STREAM_TTL_MS = 5 * 60 * 60 * 1000L
}
