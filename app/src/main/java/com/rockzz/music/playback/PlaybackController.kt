package com.rockzz.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.rockzz.music.domain.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null
)

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var progressJob: Job? = null

    init {
        scope.launch {
            connect()
        }
    }

    private suspend fun connect() {
        val token = SessionToken(context, ComponentName(context, RockzzPlaybackService::class.java))
        val mc = runCatching {
            MediaController.Builder(context, token).buildAsync().await()
        }.getOrNull() ?: return

        controller = mc
        mc.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                syncState(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = error.cause?.message ?: error.message ?: "Playback failed"
                    )
                }
            }
        })
        syncState(mc)
        startProgressTicker()
    }

    private suspend fun ensureController(): MediaController? {
        controller?.let { return it }
        connect()
        return controller
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        scope.launch {
            val mc = ensureController() ?: return@launch
            val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track)
            val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            val items = effectiveQueue.map { it.toMediaItem() }
            _state.update { it.copy(errorMessage = null, isBuffering = true) }
            mc.setMediaItems(items, startIndex, 0L)
            mc.prepare()
            mc.play()
        }
    }

    fun addToQueue(track: Track) {
        scope.launch {
            val mc = ensureController() ?: return@launch
            mc.addMediaItem(track.toMediaItem())
            if (mc.playbackState == Player.STATE_IDLE) {
                mc.prepare()
            }
            syncState(mc)
        }
    }

    fun playNext(track: Track) {
        scope.launch {
            val mc = ensureController() ?: return@launch
            val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
            mc.addMediaItem(insertIndex, track.toMediaItem())
            if (mc.playbackState == Player.STATE_IDLE) {
                mc.prepare()
            }
            syncState(mc)
        }
    }

    fun playPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
                mc.prepare()
            }
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            mc.play()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            mc.play()
        } else {
            mc.seekTo(0L)
        }
    }

    fun skipToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncState(mc)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncState(mc)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                controller?.let { mc ->
                    if (mc.isPlaying || mc.playbackState == Player.STATE_BUFFERING) {
                        val trackDur = mc.currentMediaItem?.toTrackOrNull()?.durationMs ?: 0L
                        val reportedDur = mc.duration.takeIf { it > 0 } ?: trackDur
                        _state.update {
                            it.copy(
                                positionMs = mc.currentPosition.coerceAtLeast(0L),
                                durationMs = reportedDur.coerceAtLeast(0L)
                            )
                        }
                    }
                }
                delay(400L)
            }
        }
    }

    private fun syncState(player: Player) {
        val queue = (0 until player.mediaItemCount).mapNotNull { idx ->
            player.getMediaItemAt(idx).toTrackOrNull()
        }
        val currentIdx = player.currentMediaItemIndex
        val currentTrack = player.currentMediaItem?.toTrackOrNull()
        val reportedDuration = player.duration.takeIf { it > 0 }
            ?: currentTrack?.durationMs
            ?: 0L

        _state.update { prev ->
            prev.copy(
                currentTrack = currentTrack,
                queue = queue,
                currentIndex = currentIdx,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = reportedDuration.coerceAtLeast(0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode
            )
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putLong("durationMs", durationMs)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(thumbnailUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(RockzzPlaybackService.buildTrackUri(id))
            .setMediaMetadata(metadata)
            .build()
    }
}
