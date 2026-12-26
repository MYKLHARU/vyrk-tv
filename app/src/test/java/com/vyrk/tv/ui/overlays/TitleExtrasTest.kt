package com.vyrk.tv.ui.overlays

import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.Trailer
import com.vyrk.core.addon.TrailerStream
import kotlin.test.*

class TitleExtrasTest {
    @Test fun aLinkAndAnIdOfOneVideoAreOneExtraAndAFileKeepsItsAddress() {
        val file = "https://example.org/teaser.mp4?part=1"
        val meta = MetaPreview("demo", "movie", "Demo",
            trailers = listOf(Trailer("https://www.youtube.com/watch?v=kL_12-aBC34"), Trailer(file, "Teaser")),
            trailerStreams = listOf(TrailerStream("kL_12-aBC34")))
        assertEquals(listOf("kL_12-aBC34", file), TitleExtras.of(meta, null, null).map { it.key })
    }
}
