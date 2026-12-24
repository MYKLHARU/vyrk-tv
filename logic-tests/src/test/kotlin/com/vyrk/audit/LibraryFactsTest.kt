package com.vyrk.audit

import com.vyrk.core.addon.*
import com.vyrk.core.library.*
import com.vyrk.core.net.*
import com.vyrk.tv.data.*
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.*

/** The lookups behind the Library's filters and its "N left", in the real [LibraryFacts]. */
class LibraryFactsTest {
    private val asked = mutableListOf<String>()
    private var up = true
    private val http = object : HttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Long): HttpResult {
            synchronized(asked) { asked += url }
            return if (up) HttpResult(200, answer(url)) else HttpResult(500, "")
        }
        override suspend fun postJson(url: String, body: String, timeoutMs: Long) = HttpResult(200, "{}")
    }
    private val old = "2020-01-01T00:00:00.000Z"
    private fun episode(id: String, n: Int) = """{"id":"$id:1:$n","season":1,"episode":$n,"released":"$old"}"""
    private fun meta(id: String, type: String, episodes: IntRange) =
        """{"id":"$id","type":"$type","genres":["Drama"],"releaseInfo":"2021-","imdbRating":"8.4","videos":[${episodes.joinToString(",") { episode(id, it) }}]}"""
    /** The batch answer has only the newest episodes, as Cinemeta's does. */
    private fun answer(url: String): String = when {
        "last-videos" in url -> """{"metasDetailed":[${meta("tt1", "series", 4..5)},null]}"""
        "/meta/series/tt1" in url -> """{"meta":${meta("tt1", "series", 1..5)}}"""
        "/meta/movie/tt2" in url -> """{"meta":${meta("tt2", "movie", IntRange.EMPTY)}}"""
        "/meta/series/kitsu" in url -> """{"meta":${meta("kitsu:3", "series", 1..2)}}"""
        else -> "{}"
    }
    private val addon = Descriptor(Manifest("cine", name = "cine", types = listOf("series", "movie"), rawResources = listOf(JsonPrimitive("meta")),
        catalogs = listOf(ManifestCatalog("series", "last-videos", extra = listOf(ExtraProp("lastVideosIds", isRequired = true, optionsLimit = 100))))),
        "https://cine.test/manifest.json")

    private fun series(id: String, watched: Int) = LibraryItem(id, id, "series", mtimeMs = 1, state = LibraryItemState(timesWatched = 1,
        watched = (1..5).map { "$id:1:$it" }.let { ids -> WatchedBitField.fromArray(ids.indices.map { it < watched }, ids).toString() }))
    private val film = LibraryItem("tt2", "tt2", "movie", mtimeMs = 1)
    private fun facts(file: File) = LibraryFacts(file, AddonClient(http), { listOf(addon) }) { false }
    private fun file() = File(Files.createTempDirectory("vyrk-facts-").toFile(), "facts.json")

    @Test fun seriesAreAskedForTogetherAndTheAnswersAreKept() = runTest {
        val file = file(); val f = facts(file); val show = series("tt1", watched = 4)
        f.load(listOf(show, film)) { error("IMDb titles have their own score") }
        assertEquals(1, asked.count { "last-videos" in it })
        assertTrue(asked.none { "/meta/series/" in it })
        val t = f.titles.value.getValue("tt1")
        assertEquals(Triple(listOf("Drama"), 2021, 8.4), Triple(t.genres, t.year, t.imdb))
        assertEquals(setOf("tt1", "tt2"), f.titles.value.keys)
        assertEquals(1, f.left(show)); assertEquals(false, f.caughtUp(show))
        assertNull(f.left(series("tt1", watched = 5))) // another episode watched: counted again
        // The same titles after a restart: only the episodes left are looked up again.
        AtomicFiles.flush(); asked.clear()
        val again = facts(file); again.load(listOf(show, film)) { null }
        assertEquals(1, asked.size); assertTrue("last-videos" in asked.single())
        assertEquals(setOf("tt1", "tt2"), again.titles.value.keys)
        // A title taken out of the library isn't kept.
        again.load(listOf(film)) { null }
        assertEquals(setOf("tt2"), again.titles.value.keys)
    }

    @Test fun aSeriesFarBehindIsInProgressAndCountedInFullForItsPoster() = runTest {
        val f = facts(file()); val show = series("tt1", watched = 1)
        f.load(listOf(show)) { null }
        assertEquals(false, f.caughtUp(show)); assertNull(f.left(show)) // its last episode isn't among the newest
        assertEquals(4, f.loadLeft(show)); assertEquals(4, f.left(show))
        f.load(listOf(show)) { null }
        assertEquals(4, f.left(show))
    }

    @Test fun anotherSitesScoreIsNotTakenForImdbs() = runTest {
        val f = facts(file()); val anime = series("kitsu:3", watched = 2)
        f.load(listOf(anime)) { 7.1 }
        assertEquals(7.1, f.titles.value.getValue("kitsu:3").imdb)
        assertEquals(true, f.caughtUp(anime))
    }

    @Test fun aFailureLeavesTheTitleUnknown() = runTest {
        up = false
        val f = facts(file()); f.load(listOf(film)) { null }
        assertTrue(f.titles.value.isEmpty()); assertFalse(f.loading.value)
    }
}
