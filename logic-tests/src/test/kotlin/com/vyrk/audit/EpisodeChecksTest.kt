package com.vyrk.audit

import com.vyrk.core.account.StremioAccountApi
import com.vyrk.core.addon.*
import com.vyrk.core.library.*
import com.vyrk.core.net.*
import com.vyrk.tv.data.*
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import kotlin.test.*

/** The requests behind Home's Upcoming Episodes row and the New badges, in the real [ProfileSession]. */
class EpisodeChecksTest {
    private val day = 24 * 3600 * 1000L
    private val asked = mutableListOf<String>()
    private var answer: (String) -> HttpResult = { HttpResult(200, "{}") }
    private val http = object : HttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Long): HttpResult { asked += url; return answer(url) }
        override suspend fun postJson(url: String, body: String, timeoutMs: Long) = HttpResult(200, """{"result":{}}""")
    }

    private fun catalog(id: String, extra: String) = ManifestCatalog("series", id, extra = listOf(ExtraProp(extra, isRequired = true, optionsLimit = 100)))
    private fun descriptor(id: String, episodes: Boolean = true) = Descriptor(Manifest(id, name = id, types = listOf("series"), catalogs =
        if (episodes) listOf(catalog("calendar-videos", "calendarVideosIds"), catalog("last-videos", "lastVideosIds")) else emptyList()),
        "https://$id.test/manifest.json")
    private fun show(id: String, lastWatched: Long? = null) = LibraryItem(id, id, "series", mtimeMs = 1, state = LibraryItemState(lastWatchedMs = lastWatched))
    /** One episode aired yesterday and one airs tomorrow, in Cinemeta's shape. */
    private fun episodes(id: String): String {
        fun at(ms: Long) = LibraryItem.iso(System.currentTimeMillis() + ms)
        return """{"metasDetailed":[null,{"id":"$id","type":"series","videos":[{"id":"$id:1:1","season":1,"episode":1,"released":"${at(-day)}"},
            {"id":"$id:1:2","season":1,"episode":2,"released":"${at(day)}"}]}]}"""
    }

    private fun check(block: suspend (ProfileSession) -> Unit) = runTest {
        val s = ProfileSession(Profile("up", "Up"), Files.createTempDirectory("vyrk-up-").toFile(), SecretVault(), AddonClient(http), StremioAccountApi(http), { emptyList() })
        try { block(s) } finally { s.close() }
    }

    @Test fun oneRequestForAllShowsKeptUntilTheyChange() = check { s ->
        answer = { HttpResult(200, episodes("tt1")) }
        s.install(descriptor("cine")); s.install(descriptor("plain", episodes = false)); asked.clear()
        val metas = assertNotNull(s.calendar(listOf(show("tt2"), show("tt1"))))
        assertEquals(listOf("https://cine.test/catalog/series/calendar-videos/calendarVideosIds=tt1%2Ctt2.json"), asked)
        assertEquals(listOf("tt1:1:2"), metas.getValue("tt1").videos.map { it.id }) // aired episodes aren't kept
        s.calendar(listOf(show("tt1"), show("tt2")))
        assertEquals(1, asked.size)
        s.calendar(listOf(show("tt1")))
        assertEquals(2, asked.size)
    }

    @Test fun aFailureIsAskedAgainAndDoesNotHideAnotherAddonsAnswer() = check { s ->
        s.install(descriptor("down"))
        answer = { HttpResult(500, "") }
        assertNull(s.calendar(listOf(show("tt1"))))
        s.install(descriptor("up"))
        answer = { if ("down" in it) HttpResult(500, "") else HttpResult(200, episodes("tt1")) }
        assertEquals(setOf("tt1"), s.calendar(listOf(show("tt1")))?.keys)
        asked.clear()
        s.calendar(listOf(show("tt1")))
        assertEquals(2, asked.size)
    }

    @Test fun anAiredEpisodeIsNewUntilTheShowIsWatched() = check { s ->
        answer = { HttpResult(200, episodes("tt1")) }
        s.install(descriptor("cine"))
        s.putItem(show("tt1", lastWatched = System.currentTimeMillis() - 3 * day)); asked.clear()
        s.refreshNewEpisodes(force = false)
        assertEquals(listOf("https://cine.test/catalog/series/last-videos/lastVideosIds=tt1.json"), asked) // no request per show
        assertEquals(mapOf("tt1" to setOf("tt1:1:1")), s.state.value.newEpisodes)
        s.refreshNewEpisodes(force = false)
        assertEquals(1, asked.size) // asked less than six hours ago
        s.putItem(show("tt1", lastWatched = System.currentTimeMillis()))
        assertTrue(s.state.value.newEpisodes.isEmpty())
    }

    @Test fun aFailedCheckKeepsTheBadgesAndIsMadeAgain() = check { s ->
        s.install(descriptor("cine"))
        s.putItem(show("tt1", lastWatched = System.currentTimeMillis() - 3 * day)); asked.clear()
        answer = { HttpResult(500, "") }
        s.refreshNewEpisodes(force = false)
        answer = { HttpResult(200, episodes("tt1")) }
        s.refreshNewEpisodes(force = false)
        assertEquals(2, asked.size)
        answer = { HttpResult(500, "") }
        s.refreshNewEpisodes(force = true)
        assertEquals(mapOf("tt1" to setOf("tt1:1:1")), s.state.value.newEpisodes)
    }
}
