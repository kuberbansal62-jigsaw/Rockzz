package com.rockzz.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.rockzz.music.MainActivity
import com.rockzz.music.data.MusicRepository
import com.rockzz.music.data.offline.OfflineStorage
import com.rockzz.music.domain.model.Track
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@AndroidEntryPoint
class RockzzPlaybackService : MediaSessionService() {

    @Inject
    lateinit var musicRepository: MusicRepository

    @Inject
    lateinit var equalizerManager: EqualizerManager

    @Inject
    lateinit var okHttpClient: OkHttpClient

    @Inject
    lateinit var offlineStorage: OfflineStorage

    @Inject
    lateinit var simpleCache: SimpleCache

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private val retried403Ids: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())
    private val lastClientByTrack = ConcurrentHashMap<String, String>()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        // Share the exact same IPv4-first OkHttpClient as InnerTubeClient,
        // backed by Media3 SimpleCache for smart streaming caching and
        // DefaultDataSource so explicitly downloaded file:// tracks play offline.
        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        val cacheFactory = CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(okHttpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        val dataSourceFactory = DefaultDataSource.Factory(this, cacheFactory)

        val resolvingFactory = ResolvingDataSource.Factory(dataSourceFactory) { dataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == SCHEME_ROCKZZ && uri.host == HOST_TRACK) {
                val videoId = uri.lastPathSegment
                    ?: throw IOException("Missing video ID in $uri")

                // Prefer local offline download (zero network needed)
                val offlineFile = offlineStorage.findExistingAudioFile(videoId)
                if (offlineFile != null) {
                    dataSpec.buildUpon()
                        .setUri(Uri.fromFile(offlineFile))
                        .build()
                } else {
                    val streamInfo = try {
                        runBlocking { musicRepository.resolveStream(videoId).getOrThrow() }
                    } catch (e: IOException) {
                        throw e
                    } catch (e: Exception) {
                        throw IOException(e.message ?: "Failed to resolve stream for $videoId", e)
                    }
                    if (streamInfo.clientName.isNotBlank()) {
                        lastClientByTrack[videoId] = streamInfo.clientName
                    }
                    val builder = dataSpec.buildUpon()
                        .setUri(Uri.parse(streamInfo.url))
                        .setKey(videoId)
                    if (streamInfo.userAgent.isNotBlank()) {
                        builder.setHttpRequestHeaders(mapOf("User-Agent" to streamInfo.userAgent))
                    }
                    builder.build()
                }
            } else {
                dataSpec
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET && player.audioSessionId != 0) {
            equalizerManager.attachToSession(player.audioSessionId)
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    equalizerManager.attachToSession(audioSessionId)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val track = mediaItem?.toTrackOrNull() ?: return
                serviceScope.launch {
                    musicRepository.recordRecent(track)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val currentId = player.currentMediaItem?.mediaId
                    if (!currentId.isNullOrBlank()) {
                        retried403Ids.remove(currentId)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val httpErr = findHttpError(error)
                val currentId = player.currentMediaItem?.mediaId
                if (httpErr != null && httpErr.responseCode == 403 && !currentId.isNullOrBlank()) {
                    if (retried403Ids.add(currentId)) {
                        val resumePos = player.currentPosition.coerceAtLeast(0L)
                        serviceScope.launch {
                            musicRepository.resolveStream(currentId, forceRefresh = true)
                            withContext(Dispatchers.Main) {
                                if (player.currentMediaItem?.mediaId == currentId) {
                                    player.seekTo(resumePos)
                                    player.prepare()
                                    player.play()
                                }
                            }
                        }
                    }
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun findHttpError(error: Throwable?): HttpDataSource.InvalidResponseCodeException? {
        var cur: Throwable? = error
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is HttpDataSource.InvalidResponseCodeException) return cur
            cur = cur.cause
            depth++
        }
        return null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        equalizerManager.releaseEffects()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val SCHEME_ROCKZZ = "rockzz"
        const val HOST_TRACK = "track"

        fun buildTrackUri(videoId: String): Uri =
            Uri.Builder().scheme(SCHEME_ROCKZZ).authority(HOST_TRACK).appendPath(videoId).build()
    }
}

internal fun MediaItem.toTrackOrNull(): Track? {
    val id = mediaId.takeIf { it.isNotBlank() } ?: return null
    val meta = mediaMetadata
    return Track(
        id = id,
        title = meta.title?.toString().orEmpty().ifBlank { "Unknown Title" },
        artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
        album = meta.albumTitle?.toString(),
        durationMs = meta.extras?.getLong("durationMs") ?: 0L,
        thumbnailUrl = meta.artworkUri?.toString().orEmpty()
    )
}
