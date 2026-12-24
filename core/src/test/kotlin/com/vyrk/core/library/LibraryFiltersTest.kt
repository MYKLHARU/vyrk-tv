package com.vyrk.core.library

import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.Video
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryFiltersTest {
    private val episodes = listOf(Video("s:1:1", season = 1, episode = 1), Video("s:1:2", season = 1, episode = 2))
    private fun marks(vararg watched: Boolean) = WatchedBitField.fromArray(watched.toList(), episodes.map { it.id }).toString()
    private fun item(id: String, type: String = "movie", state: LibraryItemState = LibraryItemState()) = LibraryItem(id, id, type, mtimeMs = 1, state = state)
    private fun entry(id: String, facts: TitleFacts?, type: String = "movie", state: WatchState = WatchState.NOT_STARTED) = LibraryEntry(item(id, type), state, facts)

    private val shelf = listOf(
        entry("a", TitleFacts(listOf("Drama", "Crime"), 2026, 8.2)),
        entry("b", TitleFacts(listOf("drama"), 2021, 7.9), type = "series", state = WatchState.FINISHED),
        entry("c", TitleFacts(listOf("Comedy"), 1994, null)),
        entry("d", null),
    )
    private fun ids(f: LibraryFilter) = shelf.filter { LibraryFilters.matches(it, f) }.map { it.item.id }

    @Test
    fun aFilmIsFinishedOnceWatchedAndNotBeingWatchedAgain() {
        assertEquals(WatchState.NOT_STARTED, LibraryFilters.state(item("m"), null))
        assertEquals(WatchState.FINISHED, LibraryFilters.state(item("m", state = LibraryItemState(timesWatched = 1)), null))
        assertEquals(WatchState.IN_PROGRESS, LibraryFilters.state(item("m", state = LibraryItemState(timesWatched = 1, timeOffset = 5_000)), null))
    }

    @Test
    fun aSeriesIsFinishedOnlyWhenNoEpisodeIsLeft() {
        val one = item("s", "series", LibraryItemState(timesWatched = 1, watched = marks(true, false)))
        assertEquals(WatchState.IN_PROGRESS, LibraryFilters.state(one, caughtUp = false))
        assertEquals(WatchState.FINISHED, LibraryFilters.state(one, caughtUp = true))
        assertEquals(WatchState.FINISHED, LibraryFilters.state(one, caughtUp = null)) // as Stremio's own tick
        // Episodes marked by hand don't set Stremio's flag.
        val byHand = item("s", "series", LibraryItemState(watched = marks(true, false)))
        assertEquals(WatchState.IN_PROGRESS, LibraryFilters.state(byHand, caughtUp = null))
        // Marked and unmarked again: not started. The whole series marked, without its episodes: finished.
        assertEquals(WatchState.NOT_STARTED, LibraryFilters.state(item("s", "series", LibraryItemState(watched = marks(false, false))), null))
        assertEquals(WatchState.FINISHED, LibraryFilters.state(item("s", "series", LibraryItemState(timesWatched = 1)), null))
    }

    @Test
    fun anyEpisodeWatchedReadsTheMarksAlone() {
        assertFalse(LibraryItemState().anyEpisodeWatched)
        assertFalse(LibraryItemState(watched = "not a bitfield").anyEpisodeWatched)
        assertFalse(LibraryItemState(watched = marks(false, false)).anyEpisodeWatched)
        assertTrue(LibraryItemState(watched = marks(false, true)).anyEpisodeWatched)
    }

    @Test
    fun filtersCombineAndLeaveOutWhatIsNotKnown() {
        assertEquals(listOf("a", "b", "c", "d"), ids(LibraryFilter()))
        assertEquals(listOf("a", "b"), ids(LibraryFilter(genre = "Drama")))
        assertEquals(listOf("b"), ids(LibraryFilter(genre = "Drama", type = "series")))
        assertEquals(listOf("a", "b"), ids(LibraryFilter(years = 2020..2029)))
        assertEquals(listOf("a"), ids(LibraryFilter(score = 8)))
        assertEquals(listOf("b"), ids(LibraryFilter(state = WatchState.FINISHED)))
    }

    @Test
    fun menusOfferWhatTheOtherFiltersLeave() {
        fun <T> List<LibraryFilters.Option<T>>.pairs() = map { it.value to it.count }
        assertEquals(listOf("Comedy" to 1, "Crime" to 1, "Drama" to 2), LibraryFilters.genres(shelf, LibraryFilter()).pairs())
        assertEquals(listOf("drama" to 1), LibraryFilters.genres(shelf, LibraryFilter(type = "series")).pairs())
        // A menu's own choice doesn't narrow it, so another can be picked.
        assertEquals(3, LibraryFilters.genres(shelf, LibraryFilter(genre = "Comedy")).size)
        assertEquals(listOf(2026..2026 to 1, 2020..2029 to 2, 1990..1999 to 1), LibraryFilters.years(shelf, LibraryFilter(), 2026).pairs())
        assertEquals(listOf(8 to 1, 7 to 2, 6 to 2, 5 to 2), LibraryFilters.scores(shelf, LibraryFilter()).pairs())
    }

    @Test
    fun factsComeFromATitlesDetails() {
        val f = TitleFacts.of(MetaItem("tt1", "series", genres = listOf("Drama", " drama ", ""), releaseInfo = "2019–2023"), 8.1, 5)
        assertEquals(TitleFacts(listOf("Drama"), 2019, 8.1, 5), f)
        assertEquals(1994, TitleFacts.of(MetaItem("tt2", "movie", year = "1994"), null, 5).year)
    }
}
