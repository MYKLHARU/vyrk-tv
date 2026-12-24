package com.vyrk.tv.browse

import com.vyrk.core.addon.*
import com.vyrk.core.net.*
import com.vyrk.tv.data.Tab
import com.vyrk.tv.ui.browse.*
import kotlinx.coroutines.*
import kotlin.test.*

class HomeRowsTest {
    private val addon = Descriptor(transportUrl = "https://addon.test/manifest.json", manifest = Manifest("cine", name = "Cine",
        catalogs = listOf(ManifestCatalog("movie", "top", "Popular"), ManifestCatalog("series", "top", "Popular"),
            ManifestCatalog("movie", "new", "New"), ManifestCatalog("tv", "live", "Channels"), ManifestCatalog("series", "anime/shows", "Anime shows"))))
    private val http = object : HttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Long) = HttpResult(200, """{"metas":[]}""")
        override suspend fun postJson(url: String, body: String, timeoutMs: Long) = error("not used")
    }
    private val movies = "cine/movie/top"; private val series = "cine/series/top"; private val new = "cine/movie/new"

    private fun ids(scope: CoroutineScope, tab: Tab, hidden: Set<String> = emptySet()) =
        BrowseModel(AddonClient(http), tab, scope).also { it.rebuild(listOf(addon), hidden) }.rows.map { rowId(it.key) }

    @Test fun homesOwnOrderIsUnchanged() = runBlocking {
        assertEquals(listOf(movies, series, new), homeCatalogs(listOf(addon)).map { it.key })
        assertEquals(listOf(movies, series, new), ids(this, Tab.HOME))
        val own = listOf(CW_ROW, UPCOMING_ROW, Top10.MOVIES, Top10.SHOWS, Seasonal.CHRISTMAS)
        assertEquals(own + movies + series + REC_ROWS + new, homeRowOrder(listOf(movies, series, new), emptySet(), emptyList()))
        // "Because you watched" follows two catalogues that show, not two in the list.
        assertEquals(own + movies + series + new + REC_ROWS, homeRowOrder(listOf(movies, series, new), setOf(movies), emptyList()))
        assertEquals(own + movies + REC_ROWS, homeRowOrder(listOf(movies), emptySet(), emptyList()))
    }

    @Test fun aSavedOrderIsFollowedAndRowsNoLongerThereAreLeftOut() {
        val order = homeRowOrder(listOf(movies, series), emptySet(), listOf(series, "gone/movie/top", REC_ROWS, CW_ROW))
        assertEquals(listOf(series, REC_ROWS, CW_ROW), order.filter { it in setOf(series, REC_ROWS, CW_ROW) })
        assertFalse("gone/movie/top" in order)
        assertEquals(8, order.size)
    }

    @Test fun aRowHiddenFromHomeStaysOnTheOtherTabs() = runBlocking {
        val key = BrowseModel(AddonClient(http), Tab.HOME, this).also { it.rebuild(listOf(addon), emptySet()) }.rows.first().key
        val hidden = setOf(hiddenKey(key))
        assertEquals(listOf(series, new), ids(this, Tab.HOME, hidden))
        assertEquals(listOf(movies, new), ids(this, Tab.MOVIES, hidden))
        assertEquals(key, homeHiddenKey(homeCatalogs(listOf(addon)).first())) // the same from Arrange Home rows
        // Hidden from another tab: gone from every tab, as before.
        val everywhere = setOf(hiddenKey(BrowseModel(AddonClient(http), Tab.MOVIES, this).also { it.rebuild(listOf(addon), emptySet()) }.rows.first().key))
        assertEquals(listOf(new), ids(this, Tab.MOVIES, everywhere))
        assertEquals(listOf(series, new), ids(this, Tab.HOME, everywhere))
    }

    @Test fun becauseYouWatchedRowsHideTogether() {
        assertEquals(REC_ROWS, hiddenKey("rec:tt1"))
        assertEquals(REC_ROWS, rowId("rec:tt2"))
        assertEquals(Top10.MOVIES, hiddenKey(Top10.MOVIES))
        assertEquals(UPCOMING_ROW, rowId(hiddenKey(UPCOMING_ROW)))
    }
}
