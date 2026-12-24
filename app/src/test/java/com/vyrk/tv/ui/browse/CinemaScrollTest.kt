package com.vyrk.tv.ui.browse

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalFoundationApi::class)
class CinemaScrollTest {
    private val flags = PageFocusFlags().apply { posterTarget.set(88f) }
    private val page = PageSpec(flags)
    private val cinema = CinemaScrollSpec(page, LazyListState(), reduceMotion = false)

    @Test fun keepsTheSameAnchorInBothDirectionsAndLeavesTheHeroAlone() {
        for (offset in listOf(-600f, 0f, 88f, 800f)) {
            assertEquals(offset - 88f, cinema.calculateScrollDistance(offset, 500f, 966f))
        }
        flags.heroFocused.set(true)
        assertEquals(0f, cinema.calculateScrollDistance(-400f, 320f, 966f))
        flags.heroFocused.set(false)
        flags.topItemFocused.set(true)
        assertEquals(0f, cinema.calculateScrollDistance(200f, 320f, 966f))
        assertEquals(54f, cinema.calculateScrollDistance(700f, 320f, 966f))
    }

    @Test fun countsTheShrinkingCaptionOnceAndLandsInEitherDirection() {
        val move = TargetBasedAnimation(cinema.motion, Float.VectorConverter, 0f, 1f)
        assertTrue(move.durationNanos in 1L..190_000_000L)
        for (start in listOf(600f, -600f, 1150f, -1150f)) {
            var distance = start
            var previous = 0f
            for (ms in 0L..200L step 8) {
                val fraction = move.getValueFromNanos(ms * 1_000_000)
                val before = distance
                if (start > 0) distance -= 136f * (fraction - previous)
                distance -= cinemaScrollStep(start, distance, fraction)
                assertTrue(if (start > 0) distance in 0f..before else distance in before..0f)
                previous = fraction
            }
            assertEquals(0f, distance)
        }
    }

    @Test fun reduceMotionLandsImmediately() {
        val snap = CinemaScrollSpec(page, LazyListState(), reduceMotion = true)
        val move = TargetBasedAnimation(snap.motion, Float.VectorConverter, 720f, 0f)
        assertEquals(0L, move.durationNanos)
        assertEquals(0f, move.getValueFromNanos(0L))
    }
}
