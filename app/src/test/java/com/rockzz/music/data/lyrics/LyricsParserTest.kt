package com.rockzz.music.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun `parseLrc parses timestamps and sorts chronologically`() {
        val raw = """
            [00:15.50] Second line
            [00:04.20] First line
            [01:02.005] Third line
        """.trimIndent()

        val lines = LyricsParser.parseLrc(raw)

        assertEquals(3, lines.size)
        assertEquals(4_200L, lines[0].timeMs)
        assertEquals("First line", lines[0].text)
        assertEquals(15_500L, lines[1].timeMs)
        assertEquals("Second line", lines[1].text)
        assertEquals(62_005L, lines[2].timeMs)
        assertEquals("Third line", lines[2].text)
    }

    @Test
    fun `findActiveLineIndex returns current lyric index`() {
        val lines = LyricsParser.parseLrc(
            """
            [00:05.00] Line 0
            [00:12.00] Line 1
            [00:25.00] Line 2
            """.trimIndent()
        )

        assertEquals(-1, LyricsParser.findActiveLineIndex(lines, 2_000L))
        assertEquals(0, LyricsParser.findActiveLineIndex(lines, 5_000L))
        assertEquals(1, LyricsParser.findActiveLineIndex(lines, 19_000L))
        assertEquals(2, LyricsParser.findActiveLineIndex(lines, 30_000L))
    }

    @Test
    fun `cleanTitle and cleanArtist strip YouTube suffixes`() {
        assertEquals("Believer", LyricsParser.cleanTitle("Believer (Official Music Video)"))
        assertEquals("Night Changes", LyricsParser.cleanTitle("Night Changes [Audio] feat. Someone"))
        assertEquals("Imagine Dragons", LyricsParser.cleanArtist("Imagine Dragons - Topic"))
        assertEquals("Coldplay", LyricsParser.cleanArtist("Coldplay, Rihanna"))
    }

    @Test
    fun `fromPlainText marks lyrics as unsynced`() {
        val res = LyricsParser.fromPlainText("Line one\n\nLine two", source = "LRCLIB")
        assertFalse(res.isSynced)
        assertTrue(res.lines.size == 2)
    }

    @Test
    fun `parseLrc generates proportional word timings for line-synced lyrics`() {
        val lines = LyricsParser.parseLrc(
            """
            [00:10.00] I am flying high
            [00:14.00] Next line here
            """.trimIndent()
        )

        val words = lines[0].words
        assertEquals(4, words.size)
        assertEquals(10_000L, words.first().startMs)
        assertEquals(14_000L, words.last().endMs)
        assertTrue(words[2].endMs - words[2].startMs > words[0].endMs - words[0].startMs)
    }

    @Test
    fun `parseLrc parses explicit enhanced word timestamps`() {
        val lines = LyricsParser.parseLrc(
            "[00:05.00] <00:05.00>Hello <00:05.45>bright <00:06.10>world"
        )

        assertEquals(1, lines.size)
        assertEquals("Hello bright world", lines[0].text)
        assertEquals(3, lines[0].words.size)
        assertEquals(5_000L, lines[0].words[0].startMs)
        assertEquals(5_450L, lines[0].words[0].endMs)
        assertEquals("bright", lines[0].words[1].text)
        assertEquals(6_100L, lines[0].words[2].startMs)
    }

    @Test
    fun `computeSmoothCharCursor interpolates continuously within words`() {
        val lines = LyricsParser.parseLrc(
            "[00:05.00] <00:05.00>Hello <00:06.00>world"
        )
        val line = lines.first()

        assertEquals(0f, LyricsParser.computeSmoothCharCursor(line, 4_500L), 0.01f)
        assertEquals(2.5f, LyricsParser.computeSmoothCharCursor(line, 5_500L), 0.01f)
        assertEquals(8.5f, LyricsParser.computeSmoothCharCursor(line, 6_210L), 0.01f)
        assertEquals(line.text.length.toFloat(), LyricsParser.computeSmoothCharCursor(line, 9_000L), 0.01f)
    }
}
