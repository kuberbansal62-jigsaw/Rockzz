package com.rockzz.music.data.offline

import android.content.Context
import com.rockzz.music.domain.model.LyricsResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    val offlineDir: File by lazy {
        File(context.filesDir, "offline").apply { mkdirs() }
    }

    fun sanitizeId(videoId: String): String =
        videoId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun audioFileFor(videoId: String, extension: String): File =
        File(offlineDir, "${sanitizeId(videoId)}.$extension")

    fun tempAudioFileFor(videoId: String): File =
        File(offlineDir, "${sanitizeId(videoId)}.part")

    fun findExistingAudioFile(videoId: String): File? {
        val safe = sanitizeId(videoId)
        val candidates = listOf("m4a", "webm", "audio")
        return candidates
            .map { File(offlineDir, "$safe.$it") }
            .firstOrNull { it.exists() && it.length() > 0L }
    }

    fun artworkFileFor(videoId: String): File =
        File(offlineDir, "${sanitizeId(videoId)}.img")

    fun findExistingArtworkFile(videoId: String): File? {
        val f = artworkFileFor(videoId)
        return f.takeIf { it.exists() && it.length() > 0L }
    }

    fun lyricsFileFor(videoId: String): File =
        File(offlineDir, "${sanitizeId(videoId)}.lyrics.json")

    fun saveLyrics(videoId: String, lyrics: LyricsResult) {
        if (lyrics.lines.isEmpty()) return
        runCatching {
            lyricsFileFor(videoId).writeText(json.encodeToString(lyrics))
        }
    }

    fun readLyrics(videoId: String): LyricsResult? {
        val file = lyricsFileFor(videoId)
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            json.decodeFromString<LyricsResult>(file.readText())
        }.getOrNull()?.takeIf { it.lines.isNotEmpty() }
    }

    fun deleteTrackFiles(videoId: String) {
        val safe = sanitizeId(videoId)
        offlineDir.listFiles { file ->
            file.name.startsWith("$safe.")
        }?.forEach { it.delete() }
    }

    fun totalDownloadsBytes(): Long =
        offlineDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L

    fun clearAllDownloads() {
        offlineDir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format("%.2f GB", mb / 1024.0)
    } else {
        String.format("%.1f MB", mb)
    }
}
