package com.rockzz.music.data

import com.rockzz.music.data.innertube.InnerTubeClient
import com.rockzz.music.data.local.AccountPreferences
import com.rockzz.music.data.local.LibraryPreferences
import com.rockzz.music.data.lyrics.LyricsParser
import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    private val innerTubeClient: InnerTubeClient,
    private val libraryPreferences: LibraryPreferences,
    private val accountPreferences: AccountPreferences
) {
    private val streamCache = ConcurrentHashMap<String, StreamInfo>()
    private val artistImageCache = ConcurrentHashMap<String, String>()

    val likedTracks: Flow<List<Track>> = libraryPreferences.likedTracks
    val recentTracks: Flow<List<Track>> = libraryPreferences.recentTracks
    val account: Flow<YouTubeAccount> = accountPreferences.account

    suspend fun getHomeSections(): Result<List<HomeSection>> =
        innerTubeClient.fetchHomeSections()

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResults> =
        innerTubeClient.search(query, filter)

    suspend fun getCollectionDetail(browseId: String): Result<CollectionDetail> =
        innerTubeClient.fetchCollectionDetail(browseId)

    suspend fun getArtistImageUrl(artistName: String): String {
        val clean = LyricsParser.cleanArtist(artistName)
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true)) return ""
        artistImageCache[clean]?.let { return it }
        val url = innerTubeClient.search(clean, SearchFilter.ARTISTS)
            .getOrNull()
            ?.collections
            ?.firstOrNull { it.type == CollectionType.ARTIST && it.thumbnailUrl.isNotBlank() }
            ?.thumbnailUrl
            ?.replace(Regex("=w\\d+-h\\d+"), "=w1080-h1080")
            .orEmpty()
        if (url.isNotBlank()) {
            artistImageCache[clean] = url
        }
        return url
    }

    suspend fun getYouTubeLibraryPlaylists(): Result<List<MediaCollection>> =
        innerTubeClient.fetchLibraryPlaylists()

    suspend fun getAvailableProfiles(): Result<List<YouTubeProfileOption>> =
        innerTubeClient.fetchAvailableProfiles()

    suspend fun signInWithCookie(cookie: String, pageId: String = ""): Result<YouTubeAccount> {
        val profiles = innerTubeClient.fetchAvailableProfiles(cookie).getOrDefault(emptyList())
        val effectivePageId = pageId.ifBlank {
            profiles.firstOrNull { it.isSelected }?.pageId.orEmpty()
        }
        return innerTubeClient.fetchAccountInfo(cookie, effectivePageId).onSuccess { account ->
            accountPreferences.saveAccount(account)
        }
    }

    suspend fun switchProfile(profile: YouTubeProfileOption): Result<YouTubeAccount> = runCatching {
        val current = accountPreferences.getAccount()
        check(current.cookie.isNotBlank()) { "Not signed in" }
        val updated = innerTubeClient.fetchAccountInfo(current.cookie, profile.pageId)
            .getOrElse {
                current.copy(
                    name = profile.name,
                    handle = profile.handle,
                    avatarUrl = profile.avatarUrl.ifBlank { current.avatarUrl },
                    pageId = profile.pageId
                )
            }
        accountPreferences.saveAccount(updated)
        updated
    }

    suspend fun signOut() {
        accountPreferences.clearAccount()
    }

    suspend fun resolveStream(
        videoId: String,
        forceRefresh: Boolean = false
    ): Result<StreamInfo> {
        if (forceRefresh) {
            streamCache.remove(videoId)
            innerTubeClient.invalidateVisitorData()
        } else {
            val now = System.currentTimeMillis()
            val cached = streamCache[videoId]
            if (cached != null && cached.expiresAtEpochMs - 60_000L > now) {
                return Result.success(cached)
            }
        }
        return innerTubeClient.resolveAudioStream(
            videoId = videoId,
            forceFreshVisitor = forceRefresh
        ).onSuccess { info ->
            streamCache[videoId] = info
        }
    }

    suspend fun toggleLike(track: Track) = libraryPreferences.toggleLike(track)

    suspend fun recordRecent(track: Track) = libraryPreferences.addRecent(track)
}
