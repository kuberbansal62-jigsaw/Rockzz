package com.rockzz.music.data.offline

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import com.rockzz.music.data.MusicRepository
import com.rockzz.music.data.local.OfflinePreferences
import com.rockzz.music.data.lyrics.LyricsRepository
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.OfflineTrack
import com.rockzz.music.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineDownloadManager @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val offlineStorage: OfflineStorage,
    private val offlinePreferences: OfflinePreferences,
    private val musicRepository: MusicRepository,
    private val lyricsRepository: LyricsRepository,
    private val simpleCache: SimpleCache
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val offlineTracks: Flow<List<OfflineTrack>> = offlinePreferences.offlineTracks
    val maxStorageMb: Flow<Int> = offlinePreferences.maxStorageMb

    val offlineDisplayTracks: Flow<List<Track>> = offlineTracks.map { entries ->
        entries.map { entry ->
            val localArt = offlineStorage.findExistingArtworkFile(entry.track.id)
            if (localArt != null) {
                entry.track.copy(thumbnailUrl = localArt.toURI().toString())
            } else {
                entry.track
            }
        }
    }

    private val _downloadStates = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadState>> = _downloadStates.asStateFlow()

    private val _downloadsBytes = MutableStateFlow(0L)
    val downloadsBytes: StateFlow<Long> = _downloadsBytes.asStateFlow()

    private val _smartCacheBytes = MutableStateFlow(0L)
    val smartCacheBytes: StateFlow<Long> = _smartCacheBytes.asStateFlow()

    init {
        scope.launch {
            refreshStorageMetrics()
        }
    }

    @OptIn(UnstableApi::class)
    fun refreshStorageMetrics() {
        _downloadsBytes.value = offlineStorage.totalDownloadsBytes()
        _smartCacheBytes.value = runCatching { simpleCache.cacheSpace }.getOrDefault(0L)
    }

    fun startDownload(track: Track) {
        if (_downloadStates.value[track.id] is DownloadState.Downloading) return
        if (offlineStorage.findExistingAudioFile(track.id) != null) {
            _downloadStates.update { it + (track.id to DownloadState.Downloaded) }
            return
        }

        scope.launch {
            _downloadStates.update { it + (track.id to DownloadState.Downloading(0f)) }

            val result = runCatching {
                val maxBytes = offlinePreferences.getMaxStorageMb().toLong() * 1024L * 1024L
                val usedBytes = offlineStorage.totalDownloadsBytes()
                check(usedBytes < maxBytes) {
                    "Offline storage limit reached (${formatBytes(maxBytes)}). Increase limit or delete downloads."
                }

                val streamInfo = musicRepository.resolveStream(track.id).getOrThrow()
                val ext = when {
                    streamInfo.mimeType.contains("webm", ignoreCase = true) -> "webm"
                    streamInfo.mimeType.contains("mp4", ignoreCase = true) -> "m4a"
                    else -> "audio"
                }

                val partFile = offlineStorage.tempAudioFileFor(track.id)
                val targetFile = offlineStorage.audioFileFor(track.id, ext)

                downloadAudioFile(
                    url = streamInfo.url,
                    userAgent = streamInfo.userAgent,
                    partFile = partFile,
                    onProgress = { progress ->
                        _downloadStates.update {
                            it + (track.id to DownloadState.Downloading(progress))
                        }
                    }
                )

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                val savedArtworkName = downloadArtworkIfPossible(track)
                val lyrics = lyricsRepository.getLyrics(track).getOrNull()
                val hasLyrics = lyrics != null && lyrics.lines.isNotEmpty()
                if (hasLyrics && lyrics != null) {
                    offlineStorage.saveLyrics(track.id, lyrics)
                }

                val totalEntryBytes = targetFile.length() +
                    (offlineStorage.findExistingArtworkFile(track.id)?.length() ?: 0L) +
                    (offlineStorage.lyricsFileFor(track.id).takeIf { it.exists() }?.length() ?: 0L)

                offlinePreferences.upsertOfflineTrack(
                    OfflineTrack(
                        track = track,
                        audioFileName = targetFile.name,
                        artworkFileName = savedArtworkName,
                        hasLyrics = hasLyrics,
                        sizeBytes = totalEntryBytes,
                        downloadedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }

            if (result.isSuccess) {
                _downloadStates.update { it + (track.id to DownloadState.Downloaded) }
            } else {
                offlineStorage.tempAudioFileFor(track.id).delete()
                val msg = result.exceptionOrNull()?.message ?: "Download failed"
                _downloadStates.update { it + (track.id to DownloadState.Failed(msg)) }
            }
            refreshStorageMetrics()
        }
    }

    fun deleteDownload(videoId: String) {
        scope.launch {
            offlineStorage.deleteTrackFiles(videoId)
            offlinePreferences.removeOfflineTrack(videoId)
            _downloadStates.update { it - videoId }
            refreshStorageMetrics()
        }
    }

    fun clearAllDownloads() {
        scope.launch {
            offlineStorage.clearAllDownloads()
            offlinePreferences.clearOfflineTracks()
            _downloadStates.value = emptyMap()
            refreshStorageMetrics()
        }
    }

    @OptIn(UnstableApi::class)
    fun clearSmartCache() {
        scope.launch {
            runCatching {
                simpleCache.keys.toList().forEach { key ->
                    simpleCache.removeResource(key)
                }
            }
            refreshStorageMetrics()
        }
    }

    fun setMaxStorageMb(mb: Int) {
        scope.launch {
            offlinePreferences.setMaxStorageMb(mb)
        }
    }

    private suspend fun downloadAudioFile(
        url: String,
        userAgent: String,
        partFile: File,
        onProgress: (Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        val requestBuilder = Request.Builder().url(url)
        if (userAgent.isNotBlank()) {
            requestBuilder.header("User-Agent", userAgent)
        }
        val response = okHttpClient.newCall(requestBuilder.build()).execute()
        response.use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Download HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty audio response")
            val contentLength = body.contentLength()
            var readTotal = 0L
            var lastEmitted = -1

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        if (contentLength > 0L) {
                            val pct = ((readTotal * 100L) / contentLength).toInt().coerceIn(0, 100)
                            if (pct != lastEmitted) {
                                lastEmitted = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }
    }

    private fun downloadArtworkIfPossible(track: Track): String {
        if (track.thumbnailUrl.isBlank() || !track.thumbnailUrl.startsWith("http")) return ""
        return runCatching {
            val req = Request.Builder().url(track.thumbnailUrl).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val bytes = resp.body?.bytes() ?: return@use ""
                val file = offlineStorage.artworkFileFor(track.id)
                file.writeBytes(bytes)
                file.name
            }
        }.getOrDefault("")
    }
}
