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
    ARTISTS("Artists", "EgWKAQIgAWoKEAMQBBAJEAoQBQ%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAMQBBAJEAoQBQ%3D%3D"),
    PLAYLISTS("Playlists", "EgWKAQIoAWoKEAMQBBAJEAoQBQ%3D%3D")
}

data class CollectionDetail(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val tracks: List<Track>,
    val sections: List<HomeSection> = emptyList(),
    val isArtist: Boolean = false
)

data class StreamInfo(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val expiresAtEpochMs: Long,
    val userAgent: String = "",
    val clientName: String = ""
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

@Serializable
data class LyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList()
)

@Serializable
data class LyricsResult(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val source: String = ""
)

@Serializable
data class OfflineTrack(
    val track: Track,
    val audioFileName: String,
    val artworkFileName: String = "",
    val hasLyrics: Boolean = false,
    val sizeBytes: Long = 0L,
    val downloadedAtEpochMs: Long = 0L
)

sealed interface DownloadState {
    data object NotDownloaded : DownloadState
    data class Downloading(val progress: Float) : DownloadState
    data object Downloaded : DownloadState
    data class Failed(val message: String) : DownloadState
}
