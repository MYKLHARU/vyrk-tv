package com.vyrk.tv.data

import com.vyrk.core.addon.AddonClient
import com.vyrk.core.addon.AddonResult
import com.vyrk.core.addon.Descriptor
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.catalog.CardFacts
import com.vyrk.core.library.EpisodeGuide
import com.vyrk.core.library.LibraryItem
import com.vyrk.core.library.NewEpisodes
import com.vyrk.core.library.TitleFacts
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/**
 * What the profile's add-ons know about its library titles: genres, year and IMDb score, kept in
 * [file] for a month, and how many episodes each started series has left, kept in memory for six
 * hours or until another episode is watched. Series are asked for a hundred at a time where an
 * add-on allows it (Cinemeta does); everything else one title at a time.
 */
class LibraryFacts(
    private val file: File,
    private val addonClient: AddonClient,
    private val addons: () -> List<Descriptor>,
    private val closed: () -> Boolean,
) {
    /** [count] is null when the last episode watched isn't among those looked at: all of them ([full]), or only the newest. */
    class Left(val watched: String?, val atMs: Long, val count: Int?, val full: Boolean)

    private val _titles = MutableStateFlow<Map<String, TitleFacts>>(emptyMap())
    val titles: StateFlow<Map<String, TitleFacts>> = _titles.asStateFlow()
    private val _left = MutableStateFlow<Map<String, Left>>(emptyMap())
    val left: StateFlow<Map<String, Left>> = _left.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val now get() = System.currentTimeMillis()
    private val slots = Semaphore(4)
    private val mutex = Mutex()
    private var restored = false
    /** When no add-on had an answer for a title, or none could be reached: left alone for ten minutes. */
    private val missing = ConcurrentHashMap<String, Long>()

    private fun entry(item: LibraryItem): Left? =
        _left.value[item.id]?.takeIf { it.watched == item.state.watched && now - it.atMs < LEFT_MS }

    /** Episodes left before you've caught up, or null when not known yet. */
    fun left(item: LibraryItem): Int? = entry(item)?.let { it.count ?: if (it.full) 0 else null }

    /** Null when not known yet. */
    fun caughtUp(item: LibraryItem): Boolean? = entry(item)?.let { it.count == 0 }

    /** What a series' details, all of them, say about its episodes left. */
    fun learn(item: LibraryItem, meta: MetaItem) = learnLeft(listOf(item to meta), full = true)

    /** One series' episodes left, asked for if needed; null when no add-on knows the series. */
    suspend fun loadLeft(item: LibraryItem): Int? = slots.withPermit {
        left(item)?.let { return@withPermit it }
        val meta = addonClient.firstMeta(addons(), item.type, item.id)?.takeIf { it.videos.isNotEmpty() } ?: return@withPermit null
        withContext(Dispatchers.Default) { learnLeft(listOf(item to meta), full = true) }
        left(item)
    }

    /**
     * Looks up what is missing or old for [library], the whole of it: what is kept for other titles
     * goes. [score] finds IMDb's score for a title whose own rating isn't IMDb's (anime).
     */
    suspend fun load(library: List<LibraryItem>, score: suspend (LibraryItem) -> Double?) = mutex.withLock {
        withContext(Dispatchers.Default) {
            if (!restored) {
                AtomicFiles.readText(file)?.let { text -> runCatching { AppJson.decodeFromString(serializer, text) }.getOrNull() }?.let { _titles.value = it }
                restored = true
            }
            val before = _titles.value
            val ids = library.mapTo(HashSet()) { it.id }
            _titles.update { all -> if (all.keys.all { it in ids }) all else all.filterKeys { it in ids } }
            val wanted = library.filter { now - (missing[it.id] ?: 0L) > MISSING_MS && (factsOld(it) || leftOld(it)) }
            _loading.value = wanted.isNotEmpty()
            try {
                val providers = addons()
                val byId = wanted.associateBy { it.id }
                val answered = HashSet<String>()
                for (request in wanted.filter { it.type == "series" }.chunked(NewEpisodes.ITEMS_COUNT).flatMap { NewEpisodes.requests(providers, it) }) {
                    val r = addonClient.catalog(request.addon, request.type, request.catalogId, listOf(NewEpisodes.EXTRA to request.ids))
                    if (r !is AddonResult.Ok) continue
                    val found = r.value.metasDetailed.filterNotNull().mapNotNull { m -> byId[m.id]?.takeIf { answered.add(m.id) }?.let { it to m } }
                    learnTitles(found.map { (item, m) -> Triple(item, m, imdb(item, m, score)) })
                    learnLeft(found, full = false)
                }
                // In small batches, so the page isn't redrawn for every title.
                for (some in wanted.filter { it.id !in answered }.chunked(16)) {
                    val found = coroutineScope {
                        some.map { item ->
                            async {
                                slots.withPermit {
                                    val m = addonClient.firstMeta(providers, item.type, item.id)
                                    if (m == null) { missing[item.id] = now; null } else Triple(item, m, imdb(item, m, score))
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                    learnTitles(found)
                    learnLeft(found.map { it.first to it.second }, full = true)
                }
            } finally {
                _loading.value = false
                val titles = _titles.value
                if (titles != before && !closed()) AtomicFiles.writeTextLater(file) { AppJson.encodeToString(serializer, titles) }
            }
        }
    }

    private fun factsOld(item: LibraryItem) = _titles.value[item.id].let { it == null || now - it.atMs > TITLES_MS }
    private fun leftOld(item: LibraryItem) = item.type == "series" && item.state.anyEpisodeWatched && entry(item) == null

    private suspend fun imdb(item: LibraryItem, meta: MetaItem, score: suspend (LibraryItem) -> Double?): Double? =
        if (CardFacts.addonRatingIsImdb(item.id)) CardFacts.imdb(meta.imdbRating) else score(item)

    private fun learnTitles(found: List<Triple<LibraryItem, MetaItem, Double?>>) {
        if (found.isEmpty()) return
        val facts = found.associate { (item, m, imdb) -> item.id to TitleFacts.of(m, imdb, now) }
        _titles.update { it + facts }
    }

    private fun learnLeft(found: List<Pair<LibraryItem, MetaItem>>, full: Boolean) {
        val left = found.filter { (item, m) -> item.type == "series" && item.state.anyEpisodeWatched && m.videos.isNotEmpty() }
            .map { (item, m) -> item to Left(item.state.watched, now, EpisodeGuide.left(m.videos, item, now), full) }
            // The newest episodes alone don't replace a count made from all of them.
            .filter { (item, l) -> l.count != null || l.full || entry(item) == null }
            .associate { (item, l) -> item.id to l }
        if (left.isNotEmpty()) _left.update { it + left }
    }

    private companion object {
        const val TITLES_MS = 30L * 24 * 3600 * 1000
        const val MISSING_MS = 10L * 60 * 1000
        const val LEFT_MS = 6L * 3600 * 1000
        val serializer = MapSerializer(String.serializer(), TitleFacts.serializer())
    }
}
