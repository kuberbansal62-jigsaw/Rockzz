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
}
