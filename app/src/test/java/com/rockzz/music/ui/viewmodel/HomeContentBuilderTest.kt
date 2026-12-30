package com.rockzz.music.ui.viewmodel

import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.HomeSection
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeContentBuilderTest {

    private fun track(id: String) = Track(id = id, title = "Track $id", artist = "Artist $id")

    private fun collection(id: String, type: CollectionType, subtitle: String = "") = MediaCollection(
        id = id,
        title = "Col $id",
        subtitle = subtitle,
        thumbnailUrl = "",
        type = type
    )

    @Test
    fun `promotes quick picks into top picks and tops up with fallback tracks without duplicates`() {
        val home = listOf(
            HomeSection(
                title = "Quick picks",
                tracks = listOf(track("t1"), track("t2"))
            ),
            HomeSection(
                title = "Community playlists",
                collections = listOf(collection("p1", CollectionType.PLAYLIST, "Playlist"))
            )
        )
        val fallbackTracks = listOf(track("t2"), track("t3"), track("t4"))

        val result = HomeContentBuilder.build(
            homeSections = home,
            fallbackTracks = fallbackTracks,
            fallbackAlbums = emptyList()
        )

        assertEquals(listOf("t1", "t2", "t3", "t4"), result.topPicks.map { it.id })
        assertEquals(listOf("Community playlists"), result.remainingSections.map { it.title })
    }

    @Test
    fun `collects albums and singles while excluding artists and duplicate album shelves`() {
        val home = listOf(
            HomeSection(
                title = "Albums and singles",
                collections = listOf(
                    collection("a1", CollectionType.ALBUM, "Album • 2026"),
                    collection("s1", CollectionType.ALBUM, "Single • 2026")
                )
            ),
            HomeSection(
                title = "Trending songs",
                tracks = listOf(track("t10"))
            )
        )
        val fallbackAlbums = listOf(
            collection("a1", CollectionType.ALBUM, "Album"),
            collection("a2", CollectionType.ALBUM, "Single"),
            collection("art1", CollectionType.ARTIST, "Artist")
        )

        val result = HomeContentBuilder.build(
            homeSections = home,
            fallbackTracks = emptyList(),
            fallbackAlbums = fallbackAlbums
        )

        assertEquals(listOf("a1", "s1", "a2"), result.albumsAndSingles.map { it.id })
        assertTrue(result.remainingSections.none { it.title == "Albums and singles" })
    }

    @Test
    fun `respects empty home sections using fallback tracks and albums`() {
        val result = HomeContentBuilder.build(
            homeSections = emptyList(),
            fallbackTracks = listOf(track("f1"), track("f2")),
            fallbackAlbums = listOf(collection("fa1", CollectionType.ALBUM, "Album"))
        )

        assertEquals(listOf("f1", "f2"), result.topPicks.map { it.id })
        assertEquals(listOf("fa1"), result.albumsAndSingles.map { it.id })
        assertTrue(result.remainingSections.isEmpty())
    }
}
