package com.vyrk.audit

import com.vyrk.core.account.StremioAccountApi
import com.vyrk.core.addon.*
import com.vyrk.core.library.*
import com.vyrk.core.net.*
import com.vyrk.tv.data.*
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.*

/** Marking a whole series watched, and taking it back, in the real [ProfileSession]. */
class SeriesMarksTest {
    private var up = true
    private val ids = (1..4).map { "tt1:1:$it" }
    /** Three episodes are out and the fourth airs tomorrow. */
    private val body = ids.mapIndexed { i, id ->
        """{"id":"$id","season":1,"episode":${i + 1},"released":"${if (i < 3) "2020-01-01T00:00:00.000Z" else LibraryItem.iso(System.currentTimeMillis() + 24 * 3600 * 1000L)}"}"""
    }.joinToString(",", """{"meta":{"id":"tt1","type":"series","name":"Show","videos":[""", "]}}")
    private val http = object : HttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Long) = if (up) HttpResult(200, body) else HttpResult(500, "")
        override suspend fun postJson(url: String, body: String, timeoutMs: Long) = HttpResult(200, """{"result":{}}""")
    }
    private val meta = MetaPreview(id = "tt1", type = "series", name = "Show")
    private val episodes = ids.mapIndexed { i, id -> Video(id, season = 1, episode = i + 1) }
    private fun marks(vararg n: Int) = WatchedBitField.fromArray(ids.indices.map { it + 1 in n.toList() }, ids).toString()
    private fun ProfileSession.has(marks: String?) = putItem(LibraryItem("tt1", "Show", "series", mtimeMs = 1, state = LibraryItemState(timesWatched = 1, watched = marks)))
    private val ProfileSession.show get() = item("tt1")!!
    private val ProfileSession.ticked get() = show.watchedBitField(episodes).let { wb -> (1..4).filter { wb.getVideo(ids[it - 1]) } }

    private fun check(block: suspend (ProfileSession) -> Unit) = runTest {
        val s = ProfileSession(Profile("m", "M"), Files.createTempDirectory("vyrk-marks-").toFile(), SecretVault(), AddonClient(http), StremioAccountApi(http), { emptyList() })
        s.install(Descriptor(Manifest("cine", name = "cine", types = listOf("series"), rawResources = listOf(JsonPrimitive("meta"))), "https://cine.test/manifest.json"))
        try { block(s) } finally { s.close() }
    }

    @Test fun everyAiredEpisodeIsTickedAndTakingItBackRestoresYourPlace() = check { s ->
        s.has(marks(1))
        s.markWatched(meta, true)?.join()
        assertEquals(listOf(1, 2, 3), s.ticked) // not the one still to come
        assertEquals(0, s.facts.left(s.show))
        assertEquals(WatchState.FINISHED, LibraryFilters.state(s.show, s.facts.caughtUp(s.show)))
        s.markWatched(meta, false)?.join()
        assertEquals(listOf(1), s.ticked)
        assertFalse(s.show.watched)
    }

    @Test fun aFinishedSeriesIsClearedWhenUnmarked() = check { s ->
        s.has(marks(1, 2, 3))
        s.markWatched(meta, false)?.join()
        assertEquals(emptyList(), s.ticked)
        assertEquals(WatchState.NOT_STARTED, LibraryFilters.state(s.show, s.facts.caughtUp(s.show)))
    }

    @Test fun aSeriesWatchedInPartKeepsItsPlaceWhenUnmarked() = check { s ->
        s.has(marks(1, 2))
        s.markWatched(meta, false)?.join()
        assertEquals(listOf(1, 2), s.ticked)
    }

    @Test fun marksMadeSinceAreNotPutBack() = check { s ->
        s.has(marks(1))
        s.markWatched(meta, true)?.join()
        s.putItem(s.show.copy(state = s.show.state.copy(watched = marks(1, 2))))
        s.markWatched(meta, false)?.join()
        assertEquals(listOf(1, 2), s.ticked)
    }

    @Test fun withoutAnAnswerOnlyTheSeriesIsMarked() = check { s ->
        s.has(null); up = false
        s.markWatched(meta, true)?.join()
        assertTrue(s.show.watched); assertEquals(emptyList(), s.ticked)
    }
}
