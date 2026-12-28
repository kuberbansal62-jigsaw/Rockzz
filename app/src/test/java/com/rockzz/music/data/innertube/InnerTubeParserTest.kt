package com.rockzz.music.data.innertube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `parsePlayerResponse selects highest bitrate audio format`() {
        val raw = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  {
                    "itag": 137,
                    "mimeType": "video/mp4; codecs=\"avc1.640028\"",
                    "bitrate": 4000000,
                    "url": "https://example.com/video.mp4"
                  },
                  {
                    "itag": 249,
                    "mimeType": "audio/webm; codecs=\"opus\"",
                    "bitrate": 52000,
                    "url": "https://example.com/audio_low.webm?expire=1900000000"
                  },
                  {
                    "itag": 140,
                    "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
                    "bitrate": 129000,
                    "url": "https://example.com/audio_high.m4a?expire=1900000000"
                  }
                ]
              }
            }
        """.trimIndent()

        val root = json.parseToJsonElement(raw).jsonObject
        val result = InnerTubeParser.parsePlayerResponse("abc123", root, nowEpochMs = 1_000L)

        assertTrue(result.isSuccess)
        val info = result.getOrThrow()
        assertEquals("abc123", info.videoId)
        assertEquals("https://example.com/audio_high.m4a?expire=1900000000", info.url)
        assertEquals(129000, info.bitrate)
        assertEquals(1_900_000_000_000L, info.expiresAtEpochMs)
    }

    @Test
    fun `parsePlayerResponse fails cleanly when unplayable`() {
        val raw = """
            {
              "playabilityStatus": {
                "status": "UNPLAYABLE",
                "reason": "Video unavailable"
              }
            }
        """.trimIndent()

        val root = json.parseToJsonElement(raw).jsonObject
        val result = InnerTubeParser.parsePlayerResponse("xyz999", root)

        assertTrue(result.isFailure)
        assertEquals("Video unavailable", result.exceptionOrNull()?.message)
    }

    @Test
    fun `parseSearchResults extracts songs and collections`() {
        val raw = """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "song_01" },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [{ "text": "Electric Riff" }] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  { "text": "Song" },
                                                  { "text": " • " },
                                                  { "text": "Rockzz Band" },
                                                  { "text": " • " },
                                                  { "text": "3:42" }
                                                ]
                                              }
                                            }
                                          }
                                        ],
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [{ "url": "https://img.example.com/art=w120-h120" }]
                                            }
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "navigationEndpoint": {
                                          "browseEndpoint": { "browseId": "MPREb_12345" }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [{ "text": "Midnight Amps" }] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [{ "text": "Album • Rockzz Band" }] }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val root = json.parseToJsonElement(raw).jsonObject
        val results = InnerTubeParser.parseSearchResults(root)

        assertEquals(1, results.tracks.size)
        assertEquals("song_01", results.tracks.first().id)
        assertEquals("Electric Riff", results.tracks.first().title)
        assertEquals("Rockzz Band", results.tracks.first().artist)
        assertEquals(222_000L, results.tracks.first().durationMs)
        assertEquals("https://img.example.com/art=w544-h544", results.tracks.first().thumbnailUrl)

        assertEquals(1, results.collections.size)
        assertEquals("MPREb_12345", results.collections.first().id)
        assertEquals("Midnight Amps", results.collections.first().title)
    }

    @Test
    fun `parseDurationMs handles mmss and hhmmss`() {
        assertEquals(225_000L, InnerTubeParser.parseDurationMs("3:45"))
        assertEquals(3_723_000L, InnerTubeParser.parseDurationMs("1:02:03"))
        assertEquals(0L, InnerTubeParser.parseDurationMs("invalid"))
    }
}
