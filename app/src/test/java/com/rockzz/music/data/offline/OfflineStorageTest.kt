package com.rockzz.music.data.offline

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineStorageTest {

    @Test
    fun `formatBytes renders MB and GB accurately`() {
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("1.0 MB", formatBytes(1024L * 1024L))
        assertEquals("12.5 MB", formatBytes((12.5 * 1024 * 1024).toLong()))
        assertEquals("1.00 GB", formatBytes(1024L * 1024L * 1024L))
        assertEquals("2.50 GB", formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }
}
