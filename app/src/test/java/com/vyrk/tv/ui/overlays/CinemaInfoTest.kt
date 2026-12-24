package com.vyrk.tv.ui.overlays

import com.vyrk.core.addon.Video
import com.vyrk.core.library.LibraryItem
import com.vyrk.core.library.LibraryItemState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CinemaInfoTest {
    private val show = LibraryItem("show", "Series", "series")
    private val pilot = Video("first", season = 1, episode = 1)
    private val second = Video("second", season = 1, episode = 2)
    private val special = Video("special", season = 0, episode = 1)
    private val future = Video("future", season = 2, episode = 1, released = "2099-01-01T00:00:00Z")
    private val episodes = listOf(future, special, second, pilot)

    @Test fun startsWithFirstAiredNumberedEpisode() {
        assertEquals(pilot, cinemaPlayEpisode(episodes, null, 1L))
        assertNull(cinemaPlayEpisode(listOf(future), null, 1L))
        assertNull(cinemaPlayEpisode(emptyList(), show, 1L))
    }

    @Test fun watchedPilotAdvancesThePlayButton() {
        val watched = show.watchedBitField(episodes).apply { setVideo(pilot.id, true) }
        val item = show.copy(state = LibraryItemState(watched = watched.toString()))
        assertEquals(second, cinemaPlayEpisode(episodes, item, 1L))
    }

    @Test fun resumePreservesSpecialsAndUnknownIds() {
        fun resume(id: String) = show.copy(state = LibraryItemState(timeOffset = 500L, videoId = id))
        assertEquals(special, cinemaPlayEpisode(episodes, resume(special.id), 1L))
        assertNull(cinemaPlayEpisode(episodes, resume("missing"), 1L))
    }
}
