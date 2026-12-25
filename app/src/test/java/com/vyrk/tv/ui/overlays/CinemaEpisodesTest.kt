package com.vyrk.tv.ui.overlays

import com.vyrk.tv.ui.browse.captionHeight
import com.vyrk.tv.ui.theme.Dimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CinemaEpisodesTest {
    @Test fun leavesRoomForTheSynopsisAndTheNextEpisode() {
        for (width in listOf(864f, 960f, 1143f, 1280f)) for (page in listOf(300f, 410f, 546f)) {
            val height = cinemaEpisodeHeight(width, page)
            assertTrue(height + 8f + captionHeight.value <= page, "synopsis cut at $width x $page")
            val frame = height * 16f / 9f
            val neighbour = height * 2f / 3f
            assertTrue(Dimens.screenMargin.value + frame + 11f + neighbour <= width, "no room beside the frame at $width x $page")
        }
    }

    @Test fun staysReadableOnAShortPage() = assertEquals(120f, cinemaEpisodeHeight(960f, 150f))
}
