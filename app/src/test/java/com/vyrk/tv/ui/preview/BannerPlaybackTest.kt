package com.vyrk.tv.ui.preview

import com.vyrk.core.catalog.BannerSource
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import java.lang.reflect.Proxy
import kotlin.test.*

class BannerPlaybackTest {
    private val first = BannerSource("https://example.org/trailer.mp4", false)
    private val second = BannerSource("kL_12-aBC34", true)

    @Test fun cinemaSetsGainBeforeUnmutingAndPreservesOtherPreviewChoices() {
        val calls = mutableListOf<String>()
        val type = YouTubePlayer::class.java
        val player = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            calls.add(method.name + (args?.firstOrNull()?.toString() ?: ""))
            null
        } as YouTubePlayer
        player.trailerAudio(muted = false, cinema = true)
        assertEquals(listOf("setVolume50", "unMute"), calls)
        calls.clear()
        player.trailerAudio(muted = true, cinema = true)
        assertEquals(listOf("mute", "setVolume50"), calls)
        calls.clear()
        player.trailerAudio(muted = false, cinema = false)
        assertEquals(listOf("unMute"), calls)
    }

    @Test fun fallbackIgnoresCallbacksFromThePreviousPlayer() {
        val banner = BannerPlayback(listOf(first, second))
        banner.playing = true
        banner.stop(first, failed = true)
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
        banner.playing = true
        banner.stop(first, failed = false)
        assertFalse(banner.playing)
        assertNull(banner.source)
    }
}
