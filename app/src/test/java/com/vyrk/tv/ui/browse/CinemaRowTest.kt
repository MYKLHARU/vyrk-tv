package com.vyrk.tv.ui.browse

import com.vyrk.core.addon.MetaPreview
import kotlin.test.Test
import kotlin.test.assertEquals

class CinemaRowTest {
    private val movies = listOf("a", "b", "c").map { MetaPreview(id = it, type = "movie") }

    @Test fun stripKeepsOneSpareAndNeverDuplicatesTheStationaryPosterAtRest() {
        assertEquals(1..4, cinemaWindow(0f, 2.4f, 100))
        assertEquals(38..41, cinemaWindow(37f, 3f, 100))
        assertEquals(38..41, cinemaWindow(37.99f, 3f, 100))
        assertEquals(39..42, cinemaWindow(38f, 3f, 100))
    }

    @Test fun stripCoversTheViewportDuringRapidMotionInEitherDirection() {
        for (i in 0..360) for (slots in listOf(1f, 2.5f, 4.9f, 7f)) {
            val scroll = i / 20f
            val window = cinemaWindow(scroll, slots, 19)
            val visibleEnd = minOf(19, kotlin.math.ceil(scroll + slots).toInt())
            assertEquals(scroll.toInt() + 1, window.first)
            kotlin.test.assertTrue(window.last in visibleEnd..19)
            kotlin.test.assertTrue(window.count() <= kotlin.math.ceil(slots).toInt() + 1)
        }
    }

    @Test fun stripHandlesSingleTitleFinalActionAndShrinkingCatalogues() {
        kotlin.test.assertTrue(cinemaWindow(0f, 2.5f, 0).isEmpty())
        assertEquals(3..3, cinemaWindow(2f, 2.5f, 3))
        kotlin.test.assertTrue(cinemaWindow(3f, 2.5f, 3).isEmpty())
        kotlin.test.assertTrue(cinemaWindow(17f, 2.5f, 2).isEmpty())
    }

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
