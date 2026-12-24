package com.vyrk.core.library

import com.vyrk.core.addon.CatalogResponse
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.ProtocolJson
import com.vyrk.core.addon.Video
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpcomingEpisodesTest {
    private val now = 1_750_000_000_000L
    private val day = 24 * 3600 * 1000L
    private fun ep(s: Int, e: Int, at: Long?) = Video("x:$s:$e", season = s, episode = e, released = at?.let(LibraryItem::iso))
    private fun item(id: String, type: String = "series", removed: Boolean = false, temp: Boolean = false, offset: Long = 0, used: Long = now) =
        LibraryItem(id, id, type, removed = removed, temp = temp, mtimeMs = used, state = LibraryItemState(timeOffset = offset))

    @Test
    fun followsTheLibraryAndContinueWatching() {
        val items = listOf(
            item("library", used = now - day), item("watching", removed = true, temp = true, offset = 5),
            item("hidden", removed = true, temp = true, offset = 5), item("finished", removed = true, temp = true),
            item("gone", removed = true), item("film", type = "movie"),
            item("single").copy(behaviorHints = LibraryBehaviorHints(defaultVideoId = "x")),
        )
        assertEquals(listOf("watching", "library"), UpcomingEpisodes.series(items, setOf("hidden")).map { it.id })
        // Hidden from Continue Watching, but still in the library: followed.
        assertEquals(listOf("library"), UpcomingEpisodes.series(items.take(1), setOf("library")).map { it.id })
    }

    @Test
    fun onlyDatedEpisodesToComeCount() {
        val videos = listOf(
            ep(2, 3, now + 9 * day), ep(2, 2, now + 2 * day), ep(2, 1, now - day), ep(0, 1, now + day),
            ep(2, 4, null), ep(3, 1, now + UpcomingEpisodes.HORIZON_MS + day), Video("x", released = LibraryItem.iso(now + day)),
        )
        assertEquals(listOf(2, 3), UpcomingEpisodes.coming(videos, now).map { it.first.episode })
        assertTrue(UpcomingEpisodes.coming(listOf(ep(1, 1, now)), now).isEmpty()) // airing now has aired
        // A season out all at once: its first episode.
        assertEquals(1, UpcomingEpisodes.coming(listOf(ep(4, 2, now + day), ep(4, 1, now + day)), now).first().first.episode)
    }

    @Test
    fun soonestShowFirstAndNothingForShowsWithNoDate() {
        val metas = listOf(
            MetaItem("a", "series", videos = listOf(ep(1, 5, now + 3 * day))),
            MetaItem("b", "series", videos = listOf(ep(1, 1, now - day))),
            MetaItem("c", "series", videos = listOf(ep(6, 2, now + day))),
        ).associateBy { it.id }
        val list = UpcomingEpisodes.list(listOf(item("a"), item("b"), item("c"), item("unknown")), metas, now)
        assertEquals(listOf("c" to now + day, "a" to now + 3 * day), list.map { it.item.id to it.airsAtMs })
    }

    @Test
    fun daysAreTheViewersCalendarDays() {
        fun at(iso: String) = Instant.parse(iso).toEpochMilli()
        val evening = at("2026-12-23T22:00:00Z")
        val airs = at("2026-12-24T02:00:00Z")
        assertEquals(1, UpcomingEpisodes.daysUntil(airs, evening, ZoneId.of("UTC")))
        assertEquals(0, UpcomingEpisodes.daysUntil(airs, evening, ZoneId.of("America/New_York")))
        assertEquals(0, UpcomingEpisodes.daysUntil(airs, evening, ZoneId.of("Asia/Tokyo")))
        assertEquals(7, UpcomingEpisodes.daysUntil(at("2026-12-30T00:00:00Z"), evening, ZoneId.of("UTC")))
    }

    @Test
    fun readsCinemetasCalendarAnswer() {
        // Its shape as answered on 2026-12-23: details under metasDetailed, null for an unknown ID.
        val json = """{"metasDetailed":[{"id":"tt1","type":"series","name":"Show","videos":[{"id":"tt1:4:6","season":4,"number":6,
            "episode":6,"name":"Sixth","firstAired":"2026-12-24T00:00:00.000Z","released":"2026-12-24T00:00:00.000Z"}]},null]}"""
        val response = ProtocolJson.decodeFromString(CatalogResponse.serializer(), json)
        assertTrue(response.metas.isEmpty())
        assertEquals(2, response.metasDetailed.size)
        assertNull(response.metasDetailed[1])
        val (video, at) = UpcomingEpisodes.coming(response.metasDetailed[0]!!.videos, Instant.parse("2026-12-23T12:00:00Z").toEpochMilli()).single()
        assertEquals("Sixth", video.displayTitle)
        assertEquals(Instant.parse("2026-12-24T00:00:00Z").toEpochMilli(), at)
    }
}
