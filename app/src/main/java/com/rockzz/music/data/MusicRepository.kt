package com.rockzz.music.data

import com.rockzz.music.data.innertube.InnerTubeClient
import com.rockzz.music.data.local.LibraryPreferences
import com.rockzz.music.domain.model.CollectionDetail
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.SearchResults
import com.rockzz.music.domain.model.StreamInfo
import com.rockzz.music.domain.model.Track
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    private val innerTubeClient: InnerTubeClient,
    private val libraryPreferences: LibraryPreferences
) {
    private val streamCache = ConcurrentHashMap<String, StreamInfo>()

    val likedTracks: Flow<List<Track>> = libraryPreferences.likedTracks
    val recentTracks: Flow<List<Track>> = libraryPreferences.recentTracks

    suspend fun getHomeSections(): Result<List<HomeSection>> =
        innerTubeClient.fetchHomeSections()

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResults> =
        innerTubeClient.search(query, filter)

    suspend fun getCollectionDetail(browseId: String): Result<CollectionDetail> =
        innerTubeClient.fetchCollectionDetail(browseId)

    suspend fun resolveStream(videoId: String): Result<StreamInfo> {
        val now = System.currentTimeMillis()
        val cached = streamCache[videoId]
        if (cached != null && cached.expiresAtEpochMs - 60_000L > now) {
            return Result.success(cached)
        }
        return innerTubeClient.resolveAudioStream(videoId).onSuccess { info ->
            streamCache[videoId] = info
        }
    }

    suspend fun toggleLike(track: Track) = libraryPreferences.toggleLike(track)

    suspend fun recordRecent(track: Track) = libraryPreferences.addRecent(track)
}
