package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StremioProtocolTest {
    @Test
    fun normalizesBaseAndManifestUrls() {
        assertEquals(
            "https://addon.example/config/manifest.json",
            normalizeStremioManifestUrl("https://addon.example/config")
        )
        assertEquals(
            "https://addon.example/manifest.json",
            normalizeStremioManifestUrl("https://addon.example/manifest.json")
        )
        assertEquals(
            "https://addon.example/config",
            stremioBaseUrl("https://addon.example/config/manifest.json?token=1")
        )
        assertNull(normalizeStremioManifestUrl("file:///tmp/manifest.json"))
    }

    @Test
    fun parsesManifestCatalogsAndObjectResources() {
        val json = """
            {
              "id": "com.example.addon",
              "name": "Example",
              "version": "1.2.3",
              "resources": ["catalog", {"name": "meta"}, {"name": "stream"}],
              "types": ["movie", "series"],
              "idPrefixes": ["tt"],
              "catalogs": [
                {
                  "type": "movie",
                  "id": "top",
                  "name": "Top movies",
                  "extra": [{"name": "search"}, {"name": "skip"}, {"name": "genre", "options": ["Action"]}]
                }
              ]
            }
        """.trimIndent()
        val manifest = parseStremioManifest(json)
        assertNotNull(manifest)
        manifest!!
        assertEquals("Example", manifest.name)
        assertTrue(manifest.hasResource("meta"))
        assertTrue(manifest.hasResource("stream"))
        assertTrue(manifest.supportsId("tt123"))
        assertFalse(manifest.supportsId("tmdb:123"))
        assertEquals(1, manifest.catalogs.size)
        assertTrue(manifest.catalogs[0].supports("search"))
        assertTrue(manifest.catalogs[0].supports("skip"))
        assertEquals(listOf("Action"), manifest.catalogs[0].extras.last().options)
    }

    @Test
    fun parsesCatalogAndMeta() {
        val catalog = parseStremioCatalog(
            """{"metas":[{"id":"tt123","type":"movie","name":"Movie","poster":"https://img/p.jpg","releaseInfo":"2024","imdbRating":"7.5","genres":["Action"]}]}"""
        )
        assertEquals(1, catalog.size)
        assertEquals(2024, catalog[0].year)
        assertEquals(7.5, catalog[0].imdbRating!!, 0.001)

        val meta = parseStremioMeta(
            """
            {"meta":{
              "id":"tt123","type":"series","name":"Show","releaseInfo":"2020-2024",
              "runtime":"1h 30min","imdbRating":8.2,"cast":["Actor One"],
              "videos":[
                {"id":"tt123:1:1","title":"Pilot","season":1,"episode":1,"released":"2020-01-01"},
                {"title":"Special","season":0,"episode":1}
              ]
            }}
            """.trimIndent()
        )
        assertNotNull(meta)
        meta!!
        assertEquals(90, meta.runtimeMinutes)
        assertEquals(listOf("Actor One"), meta.cast)
        assertEquals(2, meta.videos.size)
        assertEquals("tt123:1:1", meta.videos[0].id)
        assertEquals(0, meta.videos[1].season)
        assertEquals("tt123:0:1", meta.videos[1].id)
    }

    @Test
    fun catalogAndMetaUseFallbackTypeWhenAddonOmitsIt() {
        val catalog = parseStremioCatalog(
            """{"metas":[{"id":"tt555","name":"Series without type"}]}""",
            fallbackType = "series"
        )
        assertEquals("series", catalog[0].type)

        val meta = parseStremioMeta(
            """{"meta":{"imdb_id":"tt555","name":"Series","videos":[]}}""",
            fallbackType = "series"
        )
        assertNotNull(meta)
        meta!!
        assertEquals("tt555", meta.id)
        assertEquals("series", meta.type)
    }

    @Test
    fun parsesStreamHeadersSubtitlesAndUnsupportedEntries() {
        val streams = parseStremioStreams(
            """
            {"streams":[
              {
                "name":"Addon","title":"1080p","url":"https://cdn.example/master.m3u8",
                "headers":{"User-Agent":"Test"},
                "behaviorHints":{"filename":"Movie.1080p.mp4","proxyHeaders":{"request":{"Referer":"https://ref.example"}}},
                "subtitles":[{"url":"https://sub.example/en.srt","lang":"eng"}]
              },
              {"name":"Torrent","infoHash":"abc123","fileIdx":0},
              {"name":"External","externalUrl":"https://open.example/watch"}
            ]}
            """.trimIndent()
        )
        assertEquals(3, streams.size)
        val first = streams[0]
        assertEquals("https://cdn.example/master.m3u8", first.url)
        assertEquals("Test", first.headers["User-Agent"])
        assertEquals("https://ref.example", first.headers["Referer"])
        assertEquals("Movie.1080p.mp4", first.filename)
        assertEquals(1, first.subtitles.size)
        assertEquals("eng", first.subtitles[0].lang)
        assertEquals("abc123", streams[1].infoHash)
        assertEquals("https://open.example/watch", streams[2].externalUrl)
    }

    @Test
    fun roundTripsSyntheticRefs() {
        val detail = StremioRefs.detail("addon 1", "series", "tt123:1:2")
        assertEquals(StremioDetailRef("addon 1", "series", "tt123:1:2"), StremioRefs.parseDetail(detail))
        val catalog = StremioRefs.catalog("addon", "movie", "top picks")
        assertEquals(StremioCatalogRef("addon", "movie", "top picks"), StremioRefs.parseCatalog(catalog))
        val stream = StremioRefs.stream("series", "tt123:1:2")
        assertEquals(StremioStreamRef("series", "tt123:1:2"), StremioRefs.parseStream(stream))
    }

    @Test
    fun infersQualityFromStreamLabel() {
        assertEquals(2160, stremioQualityHeight("4K HDR"))
        assertEquals(1080, stremioQualityHeight("1080p web"))
        assertEquals(720, stremioQualityHeight("Movie.720p"))
        assertEquals(0, stremioQualityHeight("Auto"))
    }

    @Test
    fun `stremio links are read as https`() {
        assertEquals(
            "https://addon.example.com/manifest.json",
            normalizeStremioManifestUrl("stremio://addon.example.com/manifest.json")
        )
    }
}
