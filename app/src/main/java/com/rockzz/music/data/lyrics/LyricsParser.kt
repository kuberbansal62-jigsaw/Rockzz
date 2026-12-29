package com.rockzz.music.data.lyrics

import com.rockzz.music.domain.model.LyricLine
import com.rockzz.music.domain.model.LyricWord
import com.rockzz.music.domain.model.LyricsResult

object LyricsParser {

    private val TIME_TAG_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
    private val WORD_TAG_REGEX = Regex("<(\\d{1,3}):(\\d{2})(?:\\.(\\d{1,3}))?>([^<\\n]*)")

    fun parseLrc(raw: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        for (rawLine in raw.lines()) {
            val matches = TIME_TAG_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) continue

            val strippedLineTags = rawLine.replace(TIME_TAG_REGEX, "").trim()
            if (strippedLineTags.isBlank()) continue

            val wordMatches = WORD_TAG_REGEX.findAll(strippedLineTags).toList()
            val plainText = strippedLineTags.replace(Regex("<\\d{1,3}:\\d{2}(?:\\.\\d{1,3})?>"), "").trim()
            if (plainText.isBlank()) continue

            for (m in matches) {
                val timeMs = parseTimeTag(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: continue
                val explicitWords = if (wordMatches.isNotEmpty()) {
                    parseExplicitWords(wordMatches)
                } else {
                    emptyList()
                }
                result.add(
                    LyricLine(
                        timeMs = timeMs,
                        text = plainText,
                        words = explicitWords
                    )
                )
            }
        }
        return distributeWordTimings(result.sortedBy { it.timeMs })
    }

    fun distributeWordTimings(lines: List<LyricLine>): List<LyricLine> {
        if (lines.isEmpty()) return emptyList()
        return lines.mapIndexed { idx, line ->
            if (line.words.isNotEmpty() || line.timeMs < 0L) {
                line
            } else {
                val nextTime = lines.getOrNull(idx + 1)?.timeMs
                val rawDuration = if (nextTime != null && nextTime > line.timeMs) {
                    nextTime - line.timeMs
                } else {
                    DEFAULT_LAST_LINE_DURATION_MS
                }
                val durationMs = rawDuration.coerceIn(MIN_LINE_DURATION_MS, MAX_LINE_DURATION_MS)
                line.copy(words = splitIntoTimedWords(line.text, line.timeMs, durationMs))
            }
        }
    }

    internal fun splitIntoTimedWords(
        text: String,
        lineStartMs: Long,
        lineDurationMs: Long
    ): List<LyricWord> {
        val tokens = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val weights = tokens.map { it.length.coerceAtLeast(1) }
        val totalWeight = weights.sum().coerceAtLeast(1)

        val words = mutableListOf<LyricWord>()
        var cursor = lineStartMs
        for (i in tokens.indices) {
            val isLast = i == tokens.lastIndex
            val sliceMs = if (isLast) {
                (lineStartMs + lineDurationMs - cursor).coerceAtLeast(80L)
            } else {
                ((lineDurationMs * weights[i]) / totalWeight).coerceAtLeast(80L)
            }
            val end = cursor + sliceMs
            words.add(LyricWord(startMs = cursor, endMs = end, text = tokens[i]))
            cursor = end
        }
        return words
    }

    private fun parseExplicitWords(matches: List<MatchResult>): List<LyricWord> {
        val raw = mutableListOf<Pair<Long, String>>()
        for (m in matches) {
            val timeMs = parseTimeTag(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: continue
            val chunk = m.groupValues[4].trim()
            if (chunk.isNotBlank()) {
                raw.add(timeMs to chunk)
            }
        }
        if (raw.isEmpty()) return emptyList()

        return raw.mapIndexed { idx, (startMs, token) ->
            val endMs = raw.getOrNull(idx + 1)?.first?.takeIf { it > startMs } ?: (startMs + 420L)
            LyricWord(startMs = startMs, endMs = endMs, text = token)
        }
    }

    private fun parseTimeTag(minStr: String, secStr: String, fracRaw: String): Long? {
        val minutes = minStr.toLongOrNull() ?: return null
        val seconds = secStr.toLongOrNull() ?: return null
        val millis = when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            else -> fracRaw.take(3).toLongOrNull() ?: 0L
        }
        return (minutes * 60_000L) + (seconds * 1_000L) + millis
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

    /**
     * Maps playback position continuously into character index space (0f..line.text.length)
     * using each word's exact timing range so the glow wave flows smoothly character-by-character
     * in lockstep with vocal pacing across both single-line and wrapped lyrics.
     */
    fun computeSmoothCharCursor(line: LyricLine, positionMs: Long): Float {
        val totalChars = line.text.length.toFloat()
        if (line.text.isEmpty()) return 0f
        if (line.words.isEmpty()) {
            return if (positionMs >= line.timeMs) totalChars else 0f
        }
        if (positionMs <= line.words.first().startMs) return 0f
        if (positionMs >= line.words.last().endMs) return totalChars

        var searchFrom = 0
        for (word in line.words) {
            val wordStartIdx = line.text.indexOf(word.text, startIndex = searchFrom)
                .takeIf { it >= 0 } ?: searchFrom
            val wordEndIdx = (wordStartIdx + word.text.length).coerceAtMost(line.text.length)
            searchFrom = (wordEndIdx + 1).coerceAtMost(line.text.length)

            if (positionMs < word.startMs) {
                return wordStartIdx.toFloat()
            }
            if (positionMs <= word.endMs) {
                val dur = (word.endMs - word.startMs).coerceAtLeast(1L).toFloat()
                val frac = ((positionMs - word.startMs).toFloat() / dur).coerceIn(0f, 1f)
                return wordStartIdx + frac * (wordEndIdx - wordStartIdx)
            }
        }
        return totalChars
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

    private const val MIN_LINE_DURATION_MS = 400L
    private const val MAX_LINE_DURATION_MS = 7_500L
    private const val DEFAULT_LAST_LINE_DURATION_MS = 3_200L
}
