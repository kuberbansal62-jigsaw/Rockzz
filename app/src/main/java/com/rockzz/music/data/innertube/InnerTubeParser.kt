package com.rockzz.music.data.innertube

import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import kotlinx.serialization.json.booleanOrNull
import java.security.MessageDigest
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
            val sectionObj = section.obj() ?: continue

            sectionObj.obj("musicCardShelfRenderer")?.let { card ->
                parseCardShelfAsResult(card, tracks, collections)
            }

            val shelf = sectionObj.obj("musicShelfRenderer") ?: continue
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

        return SearchResults(
            tracks = tracks.distinctBy { it.id },
            collections = collections.distinctBy { it.id }
        )
    }

    private fun parseCardShelfAsResult(
        card: JsonObject,
        tracks: MutableList<Track>,
        collections: MutableList<MediaCollection>
    ) {
        val titleObj = card.obj("title")
        val title = titleObj?.textValue().orEmpty()
        if (title.isBlank()) return
        val subtitle = card.obj("subtitle")?.textValue().orEmpty()
        val thumb = card.obj("thumbnail")?.extractThumbnail().orEmpty()

        val navEndpoint = card.obj("onTap")
            ?: titleObj?.arr("runs")?.firstOrNull()?.obj()?.obj("navigationEndpoint")
        val videoId = navEndpoint?.obj("watchEndpoint")?.str("videoId")
        if (!videoId.isNullOrBlank()) {
            tracks.add(
                Track(
                    id = videoId,
                    title = title,
                    artist = subtitle.ifBlank { "Unknown Artist" },
                    thumbnailUrl = thumb
                )
            )
            return
        }

        val browseEndpoint = navEndpoint?.obj("browseEndpoint") ?: return
        val browseId = browseEndpoint.str("browseId") ?: return
        val type = resolveCollectionType(browseId, subtitle, browseEndpoint)
        collections.add(
            MediaCollection(
                id = browseId,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumb,
                type = type
            )
        )
    }

    fun parseCollectionDetail(browseId: String, root: JsonObject): CollectionDetail {
        val twoColumn = root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
        val immersiveHeader = root.obj("header")?.obj("musicImmersiveHeaderRenderer")
        val visualHeader = root.obj("header")?.obj("musicVisualHeaderRenderer")
        val headerObj = twoColumn
            ?.arr("tabs")?.firstOrNull()?.obj()
            ?.obj("tabRenderer")?.obj("content")
            ?.obj("sectionListRenderer")?.arr("contents")?.firstOrNull()?.obj()
            ?.obj("musicResponsiveHeaderRenderer")
            ?: immersiveHeader
            ?: visualHeader
            ?: root.obj("header")?.obj("musicDetailHeaderRenderer")

        val isArtist = immersiveHeader != null || visualHeader != null || browseId.startsWith("UC")
        val title = headerObj?.obj("title")?.textValue().orEmpty().ifBlank { "Playlist" }
        val subtitle = headerObj?.obj("monthlyListenerCount")?.textValue()
            ?.takeIf { it.isNotBlank() }
            ?: headerObj?.obj("subtitle")?.textValue().orEmpty()
        val headerThumb = headerObj?.obj("foregroundThumbnail")?.extractThumbnail()
            ?.takeIf { it.isNotBlank() }
            ?: headerObj?.obj("thumbnail")?.extractThumbnail().orEmpty()

        val tracks = mutableListOf<Track>()
        val extraSections = mutableListOf<HomeSection>()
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

            sectionObj.obj("musicCarouselShelfRenderer")?.let { carousel ->
                val sectionTitle = carousel.obj("header")
                    ?.obj("musicCarouselShelfBasicHeaderRenderer")
                    ?.obj("title")
                    ?.textValue()
                    ?.takeIf { it.isNotBlank() }
                    ?: "More"
                val sectionTracks = mutableListOf<Track>()
                val sectionCollections = mutableListOf<MediaCollection>()
                for (content in carousel.arr("contents").orEmpty()) {
                    val renderer = content.obj()?.obj("musicTwoRowItemRenderer") ?: continue
                    val watchId = renderer.obj("navigationEndpoint")
                        ?.obj("watchEndpoint")
                        ?.str("videoId")
                    if (!watchId.isNullOrBlank()) {
                        parseTwoRowAsTrack(renderer, watchId)?.let(sectionTracks::add)
                    } else {
                        parseTwoRowAsCollection(renderer)?.let(sectionCollections::add)
                    }
                }
                if (sectionTracks.isNotEmpty() || sectionCollections.isNotEmpty()) {
                    extraSections.add(
                        HomeSection(
                            title = sectionTitle,
                            tracks = sectionTracks,
                            collections = sectionCollections
                        )
                    )
                }
            }

            val items = sectionObj.obj("musicPlaylistShelfRenderer")?.arr("contents")
                ?: sectionObj.obj("musicShelfRenderer")?.arr("contents")
                ?: continue

            for (item in items) {
                val renderer = item.obj()?.obj("musicResponsiveListItemRenderer") ?: continue
                parseResponsiveItemAsTrack(
                    renderer,
                    fallbackThumbnail = headerThumb,
                    fallbackAlbum = if (isArtist) null else title
                )?.let(tracks::add)
            }
        }

        return CollectionDetail(
            id = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = headerThumb.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
            tracks = tracks,
            sections = extraSections,
            isArtist = isArtist
        )
    }

    fun parsePlayerResponse(
        videoId: String,
        root: JsonObject,
        nowEpochMs: Long = System.currentTimeMillis(),
        userAgent: String = "",
        clientName: String = ""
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
                userAgent = userAgent,
                clientName = clientName
            )
        )
    }

    fun parseAccountMenu(
        root: JsonObject,
        cookie: String,
        pageId: String = ""
    ): YouTubeAccount? {
        val actions = root.arr("actions") ?: return null
        for (action in actions) {
            val header = action.obj()
                ?.obj("openPopupAction")
                ?.obj("popup")
                ?.obj("multiPageMenuRenderer")
                ?.obj("header")
                ?.obj("activeAccountHeaderRenderer")
                ?: continue

            val name = header.obj("accountName")?.textValue().orEmpty().ifBlank { "YouTube Music" }
            val handle = header.obj("channelHandle")?.textValue().orEmpty()
            val avatar = header.obj("accountPhoto")
                ?.arr("thumbnails")
                ?.lastOrNull()?.obj()
                ?.str("url")
                .orEmpty()

            return YouTubeAccount(
                name = name,
                handle = handle,
                avatarUrl = avatar,
                cookie = cookie,
                pageId = pageId
            )
        }
        return null
    }

    fun parseAccountsList(root: JsonObject): List<YouTubeProfileOption> {
        val results = mutableListOf<YouTubeProfileOption>()
        collectAccountItems(root, results)
        return results.distinctBy { "${it.pageId}|${it.name}|${it.handle}" }
    }

    private fun collectAccountItems(element: JsonElement, out: MutableList<YouTubeProfileOption>) {
        when (element) {
            is JsonArray -> element.forEach { collectAccountItems(it, out) }
            is JsonObject -> {
                val renderer = element.obj("accountItemRenderer") ?: element.obj("accountItem")
                if (renderer != null) {
                    parseAccountItem(renderer)?.let(out::add)
                }
                element.values.forEach { child ->
                    if (child is JsonObject || child is JsonArray) {
                        collectAccountItems(child, out)
                    }
                }
            }
            else -> Unit
        }
    }

    private fun parseAccountItem(renderer: JsonObject): YouTubeProfileOption? {
        val name = renderer.obj("accountName")?.textValue().orEmpty()
        if (name.isBlank()) return null

        val handle = renderer.obj("channelHandle")?.textValue()
            ?.takeIf { it.isNotBlank() }
            ?: renderer.obj("accountByline")?.textValue().orEmpty()

        val avatar = renderer.obj("accountPhoto")
            ?.arr("thumbnails")
            ?.lastOrNull()?.obj()
            ?.str("url")
            .orEmpty()

        val isSelected = (renderer["isSelected"] as? JsonPrimitive)?.booleanOrNull ?: false

        val tokens = renderer.obj("serviceEndpoint")
            ?.obj("selectActiveIdentityEndpoint")
            ?.arr("supportedTokens")
            .orEmpty()

        var pageId = ""
        for (token in tokens) {
            val pid = token.obj()?.obj("pageIdToken")?.str("pageId")
            if (!pid.isNullOrBlank()) {
                pageId = pid
                break
            }
        }

        return YouTubeProfileOption(
            name = name,
            handle = handle,
            avatarUrl = avatar,
            pageId = pageId,
            isSelected = isSelected
        )
    }

    fun parseLibraryPlaylists(root: JsonObject): List<MediaCollection> {
        val collections = mutableListOf<MediaCollection>()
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

        for (section in sectionList) {
            val sectionObj = section.obj() ?: continue
            val gridItems = sectionObj.obj("gridRenderer")?.arr("items")
            if (gridItems != null) {
                for (item in gridItems) {
                    item.obj()?.obj("musicTwoRowItemRenderer")?.let { renderer ->
                        parseTwoRowAsCollection(renderer)?.let(collections::add)
                    }
                }
            }
            val shelfItems = sectionObj.obj("musicShelfRenderer")?.arr("contents")
            if (shelfItems != null) {
                for (item in shelfItems) {
                    val itemObj = item.obj() ?: continue
                    itemObj.obj("musicResponsiveListItemRenderer")?.let { renderer ->
                        parseResponsiveItemAsCollection(renderer)?.let(collections::add)
                    }
                }
            }
        }
        return collections
    }

    fun computeSapiSidHash(
        cookie: String,
        origin: String = "https://music.youtube.com",
        timestampSeconds: Long = System.currentTimeMillis() / 1000L
    ): String? {
        val cookieMap = cookie.split(";")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
            }
            .toMap()

        val sapisid = cookieMap["SAPISID"]
            ?: cookieMap["__Secure-3PAPISID"]
            ?: cookieMap["__Secure-1PAPISID"]
            ?: return null

        val input = "$timestampSeconds $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestampSeconds}_$hex"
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
        val type = resolveCollectionType(browseId, subtitle, nav)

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
        val browseEndpoint = renderer.obj("navigationEndpoint")?.obj("browseEndpoint") ?: return null
        val browseId = browseEndpoint.str("browseId") ?: return null
        val title = renderer.obj("title")?.textValue().orEmpty()
        if (title.isBlank()) return null
        val subtitle = renderer.obj("subtitle")?.textValue().orEmpty()
        val thumb = renderer.obj("thumbnailRenderer")?.extractThumbnail().orEmpty()
        val type = resolveCollectionType(browseId, subtitle, browseEndpoint)
        return MediaCollection(
            id = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb,
            type = type
        )
    }

    private fun resolveCollectionType(
        browseId: String,
        subtitle: String,
        browseEndpoint: JsonObject
    ): CollectionType {
        val pageType = browseEndpoint.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")
            ?.str("pageType")
        return when {
            pageType == "MUSIC_PAGE_TYPE_ARTIST" || browseId.startsWith("UC") ||
                subtitle.startsWith("Artist", ignoreCase = true) -> CollectionType.ARTIST
            pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPRE") ||
                subtitle.contains("Album", ignoreCase = true) ||
                subtitle.contains("Single", ignoreCase = true) ||
                Regex("\\bEP\\b", RegexOption.IGNORE_CASE).containsMatchIn(subtitle) -> CollectionType.ALBUM
            else -> CollectionType.PLAYLIST
        }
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

    private fun JsonObject.textValue(): String =
        str("simpleText")?.takeIf { it.isNotBlank() } ?: runsText()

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
