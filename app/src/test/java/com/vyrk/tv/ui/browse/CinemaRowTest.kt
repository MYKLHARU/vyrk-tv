package com.vyrk.tv.ui.browse

import com.vyrk.core.addon.MetaPreview
import kotlin.test.Test
import kotlin.test.assertEquals

class CinemaRowTest {
    private val movies = listOf("a", "b", "c").map { MetaPreview(id = it, type = "movie") }

    @Test fun restoreWinsAndAlwaysTargetsATitle() {
        assertEquals(1, cinemaPosition(movies, 1, 0, "a", 3))
        assertEquals(2, cinemaPosition(movies, 9, 0, "a", 3))
    }

    @Test fun followsTheSelectedTitleOnReorder() {
        assertEquals(2, cinemaPosition(movies.reversed(), null, 0, "a", 2))
    }

    @Test fun removalSelectsANeighbourInsteadOfSeeAll() {
        assertEquals(1, cinemaPosition(movies.dropLast(1), null, 2, "c", 2))
        assertEquals(0, cinemaPosition(movies.take(1), null, 1, "b", 0))
    }

    @Test fun pagingMovesFromLoadMoreToTheFirstNewTitle() {
        assertEquals(3, cinemaPosition(movies, null, 3, null, 3))
        val longer = movies + MetaPreview(id = "d", type = "movie")
        assertEquals(3, cinemaPosition(longer, null, 3, null, 4))
        assertEquals(2, cinemaPosition(movies, null, 3, null, 2))
    }
}
