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

    @Test
    fun `computeSapiSidHash generates valid SHA-1 SAPISIDHASH`() {
        val cookie = "SID=abc; SAPISID=test_sapisid_value; HSID=xyz"
        val hash = InnerTubeParser.computeSapiSidHash(
            cookie = cookie,
            origin = "https://music.youtube.com",
            timestampSeconds = 1700000000L
        )
        assertEquals(
            "SAPISIDHASH 1700000000_03ec2c2bc483b1a755a1be799a9dde00f8482477",
            hash
        )
    }

    @Test
    fun `parseAccountMenu extracts name handle and avatar`() {
        val raw = """
            {
              "actions": [
                {
                  "openPopupAction": {
                    "popup": {
                      "multiPageMenuRenderer": {
                        "header": {
                          "activeAccountHeaderRenderer": {
                            "accountName": { "runs": [{ "text": "Kuber" }] },
                            "channelHandle": { "runs": [{ "text": "@kuber" }] },
                            "accountPhoto": {
                              "thumbnails": [{ "url": "https://yt3.ggpht.com/avatar.jpg" }]
                            }
                          }
                        }
                      }
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val root = json.parseToJsonElement(raw).jsonObject
        val account = InnerTubeParser.parseAccountMenu(root, "SAPISID=123")

        assertEquals("Kuber", account?.name)
        assertEquals("@kuber", account?.handle)
        assertEquals("https://yt3.ggpht.com/avatar.jpg", account?.avatarUrl)
        assertEquals("SAPISID=123", account?.cookie)
    }

    @Test
    fun `parseAccountsList extracts primary and brand account pageIds`() {
        val raw = """
            {
              "actions": [
                {
                  "getMultiPageMenuAction": {
                    "menu": {
                      "multiPageMenuRenderer": {
                        "sections": [
                          {
                            "accountSectionListRenderer": {
                              "contents": [
                                {
                                  "accountItemSectionRenderer": {
                                    "contents": [
                                      {
                                        "accountItemRenderer": {
                                          "accountName": { "simpleText": "Main YouTube" },
                                          "channelHandle": { "simpleText": "@mainyt" },
                                          "isSelected": true,
                                          "serviceEndpoint": {
                                            "selectActiveIdentityEndpoint": {
                                              "supportedTokens": []
                                            }
                                          }
                                        }
                                      },
                                      {
                                        "accountItemRenderer": {
                                          "accountName": { "simpleText": "YT Music Profile" },
                                          "accountByline": { "simpleText": "Brand Account" },
                                          "isSelected": false,
                                          "serviceEndpoint": {
                                            "selectActiveIdentityEndpoint": {
                                              "supportedTokens": [
                                                { "pageIdToken": { "pageId": "109876543210987654321" } }
                                              ]
                                            }
                                          }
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
        """.trimIndent()

        val root = json.parseToJsonElement(raw).jsonObject
        val profiles = InnerTubeParser.parseAccountsList(root)

        assertEquals(2, profiles.size)
        assertEquals("Main YouTube", profiles[0].name)
        assertEquals("", profiles[0].pageId)
        assertEquals(true, profiles[0].isSelected)
        assertEquals("YT Music Profile", profiles[1].name)
        assertEquals("109876543210987654321", profiles[1].pageId)
        assertEquals(false, profiles[1].isSelected)
    }

    @Test
    fun `parseCollectionDetail extracts artist immersive header and carousels`() {
        val raw = """
            {
              "header": {
                "musicImmersiveHeaderRenderer": {
                  "title": { "runs": [{ "text": "Imagine Dragons" }] },
                  "monthlyListenerCount": { "runs": [{ "text": "546M monthly audience" }] },
                  "thumbnail": {
                    "musicThumbnailRenderer": {
                      "thumbnail": {
                        "thumbnails": [{ "url": "https://img.example.com/artist.jpg" }]
                      }
                    }
                  }
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "title": { "runs": [{ "text": "Top songs" }] },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vid_001" },
                                        "flexColumns": [
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Believer" }] } } },
                                          { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Imagine Dragons" }, { "text": " • " }, { "text": "3:24" }] } } }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": { "runs": [{ "text": "Albums" }] }
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": { "runs": [{ "text": "Evolve" }] },
                                        "subtitle": { "runs": [{ "text": "Album • 2017" }] },
                                        "navigationEndpoint": {
                                          "browseEndpoint": { "browseId": "MPREb_evolve" }
                                        }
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
        val detail = InnerTubeParser.parseCollectionDetail("UC0aXrjVxG5pZr99v77wZdPQ", root)

        assertTrue(detail.isArtist)
        assertEquals("Imagine Dragons", detail.title)
        assertEquals("546M monthly audience", detail.subtitle)
        assertEquals(1, detail.tracks.size)
        assertEquals("Believer", detail.tracks.first().title)
        assertEquals(1, detail.sections.size)
        assertEquals("Albums", detail.sections.first().title)
        assertEquals("Evolve", detail.sections.first().collections.first().title)
    }
}
