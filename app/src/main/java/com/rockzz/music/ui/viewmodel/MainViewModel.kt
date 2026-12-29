package com.rockzz.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rockzz.music.data.MusicRepository
import com.rockzz.music.data.local.OfflinePreferences
import com.rockzz.music.data.lyrics.LyricsRepository
import com.rockzz.music.data.offline.OfflineDownloadManager
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.EqualizerState
import com.rockzz.music.domain.model.LyricsResult
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import com.rockzz.music.playback.EqualizerManager
import com.rockzz.music.playback.PlaybackController
import com.rockzz.music.playback.PlaybackUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LyricsUiState(
    val trackId: String? = null,
    val isLoading: Boolean = false,
    val result: LyricsResult = LyricsResult(),
    val artistImageUrl: String = "",
    val error: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val playbackController: PlaybackController,
    private val equalizerManager: EqualizerManager,
    private val musicRepository: MusicRepository,
    private val lyricsRepository: LyricsRepository,
    private val offlineDownloadManager: OfflineDownloadManager
) : ViewModel() {

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val equalizerState: StateFlow<EqualizerState> = equalizerManager.state

    val likedTracks: StateFlow<List<Track>> = musicRepository.likedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentTracks: StateFlow<List<Track>> = musicRepository.recentTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val offlineTracks: StateFlow<List<Track>> = offlineDownloadManager.offlineDisplayTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val offlineTrackIds: StateFlow<Set<String>> = offlineDownloadManager.offlineDisplayTracks
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadStates: StateFlow<Map<String, DownloadState>> = offlineDownloadManager.downloadStates
    val downloadsBytes: StateFlow<Long> = offlineDownloadManager.downloadsBytes
    val smartCacheBytes: StateFlow<Long> = offlineDownloadManager.smartCacheBytes

    val maxOfflineStorageMb: StateFlow<Int> = offlineDownloadManager.maxStorageMb
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            OfflinePreferences.DEFAULT_MAX_STORAGE_MB
        )

    val account: StateFlow<YouTubeAccount> = musicRepository.account
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YouTubeAccount())

    private val _availableProfiles = MutableStateFlow<List<YouTubeProfileOption>>(emptyList())
    val availableProfiles: StateFlow<List<YouTubeProfileOption>> = _availableProfiles.asStateFlow()

    private val _ytPlaylists = MutableStateFlow<List<MediaCollection>>(emptyList())
    val ytPlaylists: StateFlow<List<MediaCollection>> = _ytPlaylists.asStateFlow()

    private val _isLoadingYtPlaylists = MutableStateFlow(false)
    val isLoadingYtPlaylists: StateFlow<Boolean> = _isLoadingYtPlaylists.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _pendingSearchQuery = MutableStateFlow<String?>(null)
    val pendingSearchQuery: StateFlow<String?> = _pendingSearchQuery.asStateFlow()

    fun requestSearch(query: String) {
        _pendingSearchQuery.value = query
    }

    fun consumePendingSearch(): String? {
        val current = _pendingSearchQuery.value
        _pendingSearchQuery.value = null
        return current
    }

    init {
        viewModelScope.launch {
            musicRepository.account.collectLatest { acc ->
                if (acc.isSignedIn) {
                    refreshAvailableProfiles()
                    refreshYouTubePlaylists()
                } else {
                    _availableProfiles.value = emptyList()
                    _ytPlaylists.value = emptyList()
                }
            }
        }
        viewModelScope.launch {
            playbackController.state
                .map { it.currentTrack }
                .distinctUntilChangedBy { it?.id }
                .collectLatest { track ->
                    if (track == null) {
                        _lyricsState.value = LyricsUiState()
                    } else {
                        loadLyricsForTrack(track)
                    }
                }
        }
    }

    fun downloadTrack(track: Track) = offlineDownloadManager.startDownload(track)

    fun deleteDownload(videoId: String) = offlineDownloadManager.deleteDownload(videoId)

    fun clearAllDownloads() = offlineDownloadManager.clearAllDownloads()

    fun clearSmartCache() = offlineDownloadManager.clearSmartCache()

    fun refreshStorageMetrics() = offlineDownloadManager.refreshStorageMetrics()

    fun setMaxOfflineStorageMb(mb: Int) = offlineDownloadManager.setMaxStorageMb(mb)

    fun downloadStateFor(trackId: String): DownloadState {
        downloadStates.value[trackId]?.let { return it }
        return if (trackId in offlineTrackIds.value) {
            DownloadState.Downloaded
        } else {
            DownloadState.NotDownloaded
        }
    }

    fun retryLyrics() {
        val track = playbackState.value.currentTrack ?: return
        viewModelScope.launch {
            loadLyricsForTrack(track)
        }
    }

    private suspend fun loadLyricsForTrack(track: Track) {
        _lyricsState.value = LyricsUiState(trackId = track.id, isLoading = true)
        viewModelScope.launch {
            val artistImg = runCatching { musicRepository.getArtistImageUrl(track.artist) }.getOrDefault("")
            if (_lyricsState.value.trackId == track.id && artistImg.isNotBlank()) {
                _lyricsState.value = _lyricsState.value.copy(artistImageUrl = artistImg)
            }
        }
        lyricsRepository.getLyrics(track)
            .onSuccess { res ->
                _lyricsState.value = _lyricsState.value.copy(
                    trackId = track.id,
                    isLoading = false,
                    result = res,
                    error = null
                )
            }
            .onFailure { err ->
                _lyricsState.value = _lyricsState.value.copy(
                    trackId = track.id,
                    isLoading = false,
                    error = err.message ?: "Unable to fetch lyrics"
                )
            }
    }

    fun signInWithCookie(cookie: String, pageId: String = "", onComplete: () -> Unit) {
        viewModelScope.launch {
            musicRepository.signInWithCookie(cookie, pageId)
            refreshAvailableProfiles()
            onComplete()
        }
    }

    fun switchProfile(profile: YouTubeProfileOption, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            musicRepository.switchProfile(profile)
            refreshAvailableProfiles()
            refreshYouTubePlaylists()
            onComplete()
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            musicRepository.signOut()
            _availableProfiles.value = emptyList()
            _ytPlaylists.value = emptyList()
            onComplete()
        }
    }

    fun refreshAvailableProfiles() {
        viewModelScope.launch {
            musicRepository.getAvailableProfiles()
                .onSuccess { profiles -> _availableProfiles.value = profiles }
        }
    }

    fun refreshYouTubePlaylists() {
        viewModelScope.launch {
            _isLoadingYtPlaylists.value = true
            musicRepository.getYouTubeLibraryPlaylists()
                .onSuccess { list -> _ytPlaylists.value = list }
            _isLoadingYtPlaylists.value = false
        }
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) =
        playbackController.playTrack(track, queue)

    fun addToQueue(track: Track) = playbackController.addToQueue(track)

    fun playNext(track: Track) = playbackController.playNext(track)

    fun playPause() = playbackController.playPause()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun skipNext() = playbackController.skipNext()

    fun skipPrevious() = playbackController.skipPrevious()

    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun clearPlaybackError() = playbackController.clearError()

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            musicRepository.toggleLike(track)
        }
    }

    fun setEqEnabled(enabled: Boolean) = equalizerManager.setEnabled(enabled)

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) =
        equalizerManager.setBandLevel(bandIndex, levelMb)

    fun selectEqPreset(presetIndex: Int) = equalizerManager.selectPreset(presetIndex)

    fun setBassBoost(strength: Int) = equalizerManager.setBassBoost(strength)

    fun setVirtualizer(strength: Int) = equalizerManager.setVirtualizer(strength)
}
