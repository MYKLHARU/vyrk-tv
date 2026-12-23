package com.vyrk.tv.player

import androidx.media3.common.text.Cue
import androidx.media3.exoplayer.Renderer
import java.lang.reflect.Proxy
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.*

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class EmbeddedSubtitlesTest {
    @Test fun looksFollowTheSettings() {
        assertEquals(SubtitleLook(), subtitleLookOf("WHITE", "SHADOW", 100))
        assertEquals(SubtitleLook(), subtitleLookOf(null, null, null))
        val yellow = subtitleLookOf("YELLOW", "BOX", 150)
        assertEquals(0xFFFFE066.toInt(), yellow.textArgb)
        assertEquals(0xBF000000.toInt(), yellow.backgroundArgb)
        assertEquals(1.5f, yellow.scale)
        assertTrue(yellow.overridesFile)
        assertTrue(subtitleLookOf("WHITE", "NONE", 100).overridesFile)
        assertFalse(subtitleLookOf("WHITE", "SHADOW", 150).overridesFile)
    }

    @Test fun onlyTextPlacedFreelyOverThePictureIsASign() {
        val fraction = Cue.LINE_TYPE_FRACTION
        assertFalse(isPlacedSign(Cue.DIMEN_UNSET, Cue.DIMEN_UNSET, Cue.TYPE_UNSET)) // plain SubRip
        assertFalse(isPlacedSign(0.5f, 0.95f, fraction)) // SSA dialogue
        assertFalse(isPlacedSign(0.92f, 0.08f, fraction)) // SubRip {\an9}
        assertFalse(isPlacedSign(0.5f, 0.85f, fraction)) // WebVTT line:85%
        assertFalse(isPlacedSign(Cue.DIMEN_UNSET, 0.85f, fraction)) // MP4 timed text
        assertTrue(isPlacedSign(0.31f, 0.22f, fraction)) // SSA \pos
    }

    @Test fun mpvGetsTheSameLook() {
        assertEquals(
            mapOf("sub-scale" to "1.00", "sub-ass-override" to "scale", "sub-border-style" to "background-box", "sub-back-color" to "#4D000000"),
            mpvSubtitleOptions(SubtitleLook()))
        assertEquals(
            mapOf("sub-scale" to "1.25", "sub-ass-override" to "force", "sub-color" to "#FFFFE066"),
            mpvSubtitleOptions(subtitleLookOf("YELLOW", "NONE", 125)))
        assertEquals("-0.500", mpvDelay(-500))
        assertEquals("10.000", mpvDelay(10_000))
    }

    @Test fun theDelayMovesTheTextRenderersClockWhilePlaying() {
        val rendered = mutableListOf<Long>()
        var allRead = false
        val inner = Proxy.newProxyInstance(Renderer::class.java.classLoader, arrayOf(Renderer::class.java)) { _, method, args ->
            when (method.name) {
                "render" -> { rendered += args[0] as Long; null }
                "isEnded" -> false
                "hasReadStreamToEnd" -> allRead
                else -> error("unexpected ${method.name}")
            }
        } as Renderer
        val delay = AtomicLong()
        val r = DelayedTextRenderer(inner, delay)
        r.render(5_000_000, 0)
        delay.set(1_500_000)
        r.render(5_000_000, 0)
        delay.set(-500_000)
        r.render(5_000_000, 0)
        assertEquals(listOf(5_000_000L, 3_500_000L, 5_500_000L), rendered)
        assertFalse(r.isEnded)
        allRead = true
        assertTrue(r.isEnded)
    }
}
