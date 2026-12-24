package com.vyrk.tv.ui.preview

import com.vyrk.core.catalog.BannerSource
import kotlin.test.*

class BannerPlaybackTest {
    private val first = BannerSource("https://example.org/trailer.mp4", false)
    private val second = BannerSource("kL_12-aBC34", true)

    @Test fun fallbackIsMutedAndIgnoresCallbacksFromThePreviousPlayer() {
        val banner = BannerPlayback(listOf(first, second))
        assertTrue(banner.muted)
        banner.muted = false
        banner.playing = true
        banner.stop(first, failed = true)
        assertTrue(banner.muted)
        assertFalse(banner.playing)
        assertEquals(second, banner.source)
        banner.playing = true
        banner.stop(first, failed = false)
        assertTrue(banner.playing)
        assertEquals(second, banner.source)
        banner.stop(second, failed = true)
        assertNull(banner.source)
    }

    @Test fun endingReturnsToArtworkInsteadOfStartingAnotherTrailer() {
        val banner = BannerPlayback(listOf(first, second))
        banner.muted = false
        banner.playing = true
        banner.stop(first, failed = false)
        assertFalse(banner.playing)
        assertTrue(banner.muted)
        assertNull(banner.source)
    }
}
