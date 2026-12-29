package com.rockzz.music.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHistoryTest {

    @Test
    fun `addRecentSearchEntry trims deduplicates case-insensitively and prepends`() {
        val initial = listOf("Imagine Dragons", "Lo-Fi Beats", "Rock")
        val updated = addRecentSearchEntry(initial, "  lo-fi beats ")

        assertEquals(listOf("lo-fi beats", "Imagine Dragons", "Rock"), updated)
    }

    @Test
    fun `addRecentSearchEntry ignores blank queries and respects max limit`() {
        val initial = listOf("A", "B", "C")
        assertEquals(initial, addRecentSearchEntry(initial, "   "))
        assertEquals(listOf("D", "A", "B"), addRecentSearchEntry(initial, "D", maxItems = 3))
    }
}
