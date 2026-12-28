package com.rockzz.music.data.lyrics

import com.rockzz.music.domain.model.LyricLine
import com.rockzz.music.domain.model.LyricsResult

object LyricsParser {

    private val TIME_TAG_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")

    fun parseLrc(raw: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        for (rawLine in raw.lines()) {
            val matches = TIME_TAG_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) continue

            val text = rawLine.replace(TIME_TAG_REGEX, "").trim()
            if (text.isBlank()) continue

            for (m in matches) {
                val minutes = m.groupValues[1].toLongOrNull() ?: continue
                val seconds = m.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = m.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val timeMs = (minutes * 60_000L) + (seconds * 1_000L) + millis
                result.add(LyricLine(timeMs = timeMs, text = text))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    fun fromPlainText(raw: String, source: String): LyricsResult {
        val lines = raw.lines()
            .map { it.replace(TIME_TAG_REGEX, "").trim() }
            .filter { it.isNotBlank() }
            .map { LyricLine(timeMs = -1L, text = it) }
        return LyricsResult(lines = lines, isSynced = false, source = source)
    }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var active = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                active = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return active
    }

    fun cleanTitle(title: String): String {
        return title
            .replace(Regex("\\((official|lyric|audio|video|hd|4k|visualizer)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[(official|lyric|audio|video|hd|4k|visualizer)[^\\]]*\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+(feat\\.|ft\\.)\\s+.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun cleanArtist(artist: String): String {
        return artist
            .replace(" - Topic", "", ignoreCase = true)
            .split(",", "&", "feat.", "ft.", "x ")
            .firstOrNull()
            .orEmpty()
            .trim()
            .ifBlank { artist.trim() }
    }
}
