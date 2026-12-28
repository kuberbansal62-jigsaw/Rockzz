package com.rockzz.music.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String = "",
    val browseId: String? = null
)

data class MediaCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val type: CollectionType
)

enum class CollectionType {
    ALBUM,
    PLAYLIST,
    ARTIST
}

data class HomeSection(
    val title: String,
    val tracks: List<Track> = emptyList(),
    val collections: List<MediaCollection> = emptyList()
)

data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val collections: List<MediaCollection> = emptyList()
)

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAMQBBAJEAoQBQ%3D%3D"),
    PLAYLISTS("Playlists", "EgWKAQIoAWoKEAMQBBAJEAoQBQ%3D%3D")
}

data class CollectionDetail(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val tracks: List<Track>
)

data class StreamInfo(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val expiresAtEpochMs: Long,
    val userAgent: String = ""
)

@Serializable
data class YouTubeAccount(
    val name: String = "",
    val handle: String = "",
    val avatarUrl: String = "",
    val cookie: String = "",
    val pageId: String = ""
) {
    val isSignedIn: Boolean
        get() = cookie.isNotBlank()
}

data class YouTubeProfileOption(
    val name: String,
    val handle: String,
    val avatarUrl: String,
    val pageId: String,
    val isSelected: Boolean
)
