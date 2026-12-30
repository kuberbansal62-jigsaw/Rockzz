package com.rockzz.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rockzz.music.data.MusicRepository
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val topPicks: List<Track> = emptyList(),
    val albumsAndSingles: List<MediaCollection> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val error: String? = null
)

internal data class HomeContentResult(
    val topPicks: List<Track>,
    val albumsAndSingles: List<MediaCollection>,
    val remainingSections: List<HomeSection>
)

internal object HomeContentBuilder {
    private val TOP_PICK_TITLES = listOf("top pick", "quick pick", "pick for you", "recommended")
    private val ALBUM_SECTION_TITLES = listOf("album", "single", "new release")

    fun build(
        homeSections: List<HomeSection>,
        fallbackTracks: List<Track>,
        fallbackAlbums: List<MediaCollection>,
        maxTopPicks: Int = 16,
        maxAlbums: Int = 16
    ): HomeContentResult {
        val promotedTopSection = homeSections.firstOrNull { section ->
            section.tracks.isNotEmpty() &&
                TOP_PICK_TITLES.any { kw -> section.title.contains(kw, ignoreCase = true) }
        } ?: homeSections.firstOrNull { it.tracks.isNotEmpty() }

        val topPicks = buildList {
            promotedTopSection?.tracks?.let(::addAll)
            if (size < maxTopPicks) {
                addAll(fallbackTracks)
            }
        }
            .distinctBy { it.id }
            .take(maxTopPicks)

        val homeAlbums = homeSections
            .flatMap { section ->
                val isAlbumShelf = ALBUM_SECTION_TITLES.any { kw ->
                    section.title.contains(kw, ignoreCase = true)
                }
                section.collections.filter { col ->
                    col.type == CollectionType.ALBUM || (isAlbumShelf && col.type != CollectionType.ARTIST)
                }
            }

        val albumsAndSingles = (homeAlbums + fallbackAlbums.filter { it.type != CollectionType.ARTIST })
            .distinctBy { it.id }
            .take(maxAlbums)

        val remainingSections = homeSections.filterNot { section ->
            val isPromotedTrackShelf = section === promotedTopSection && section.collections.isEmpty()
            val isDuplicateAlbumShelf = section.tracks.isEmpty() &&
                section.collections.isNotEmpty() &&
                ALBUM_SECTION_TITLES.any { kw -> section.title.contains(kw, ignoreCase = true) } &&
                section.collections.all { col -> albumsAndSingles.any { it.id == col.id } }
            isPromotedTrackShelf || isDuplicateAlbumShelf
        }

        return HomeContentResult(
            topPicks = topPicks,
            albumsAndSingles = albumsAndSingles,
            remainingSections = remainingSections
        )
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadHome()
    }

    fun loadHome() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val (homeRes, fallbackSongsRes, fallbackAlbumsRes) = coroutineScope {
                val homeDeferred = async { musicRepository.getHomeSections() }
                val songsDeferred = async { musicRepository.search("top hits songs", SearchFilter.SONGS) }
                val albumsDeferred = async { musicRepository.search("new albums singles", SearchFilter.ALBUMS) }
                Triple(homeDeferred.await(), songsDeferred.await(), albumsDeferred.await())
            }

            val homeSections = homeRes.getOrDefault(emptyList())
            val fallbackTracks = fallbackSongsRes.getOrNull()?.tracks.orEmpty()
            val fallbackAlbums = fallbackAlbumsRes.getOrNull()?.collections.orEmpty()

            val built = HomeContentBuilder.build(
                homeSections = homeSections,
                fallbackTracks = fallbackTracks,
                fallbackAlbums = fallbackAlbums
            )

            val hasAnyContent = built.topPicks.isNotEmpty() ||
                built.albumsAndSingles.isNotEmpty() ||
                built.remainingSections.isNotEmpty()

            if (hasAnyContent) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        topPicks = built.topPicks,
                        albumsAndSingles = built.albumsAndSingles,
                        sections = built.remainingSections,
                        error = null
                    )
                }
            } else {
                val err = homeRes.exceptionOrNull()
                    ?: fallbackSongsRes.exceptionOrNull()
                    ?: fallbackAlbumsRes.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = err?.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "${err?.let { it::class.simpleName } ?: "NetworkError"}: Failed to load YouTube Music feed"
                    )
                }
            }
        }
    }
}
