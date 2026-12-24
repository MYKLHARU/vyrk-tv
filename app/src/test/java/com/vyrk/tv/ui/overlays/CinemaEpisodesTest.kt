package com.vyrk.tv.ui.overlays

import kotlin.test.Test
import kotlin.test.assertEquals

class CinemaEpisodesTest {
    @Test fun usesAvailableWidthAndKeepsTextReadable() {
        assertEquals(4, episodeColumns(864f, 1f))
        assertEquals(3, episodeColumns(704f, 1f))
        assertEquals(2, episodeColumns(530f, 1f))
        assertEquals(1, episodeColumns(160f, 1f))
        assertEquals(3, episodeColumns(864f, 1.3f))
        assertEquals(5, episodeColumns(1152f, 1f))
    }
}
