package com.vyrk.core.catalog

import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.Trailer
import com.vyrk.core.addon.TrailerStream
import org.junit.Assert.*
import org.junit.Test

class BannerSourceTest {
    private val id = "kL_12-aBC34"
    @Test fun readsPlayerIdsAndLinks() {
        for (input in listOf(id, "https://youtu.be/$id?t=4", "https://www.youtube.com/watch?v=$id&list=a",
            "https://youtube.com/embed/$id", "https://www.youtube-nocookie.com/embed/$id")) {
            assertEquals(BannerSource(id, true), BannerSource.parse(input))
        }
    }

    @Test fun preservesMediaQueryString() {
        for (ext in listOf("mp4", "WebM", "m3u8", "mpd")) {
            val source = "https://example.org/video.$ext?track=4"
            assertEquals(BannerSource(source, false), BannerSource.parse(source))
        }
    }

    @Test fun ignoresMissingSourcesWebPagesAndLocalFiles() {
        for (input in listOf(" ", "file:///abc.mp4", "https://example.org/watch?v=$id", "https://youtube.com/watch?v=bad", "https://example.org/index.html")) {
            assertNull(BannerSource.parse(input))
        }
    }

    @Test fun directTrailerBeforeEmbedAndNoDuplicateOrOtherExtras() {
        val url = "https://example.org/demo.mp4"
        val m = MetaPreview("demo", "movie", "Demo", trailers = listOf(Trailer(id), Trailer(url),
            Trailer("https://example.org/full.mp4", "Feature")), trailerStreams = listOf(TrailerStream(id)))
        assertEquals(listOf(BannerSource(url, false), BannerSource(id, true)), BannerSource.forTitle(m, null))
    }
}
