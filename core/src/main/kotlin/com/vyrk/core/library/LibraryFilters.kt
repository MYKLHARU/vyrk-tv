package com.vyrk.core.library

import com.vyrk.core.addon.MetaItem
import com.vyrk.core.catalog.CardFacts
import kotlinx.serialization.Serializable

/** What the Library's filters need to know about a title and the library itself doesn't hold. */
@Serializable
data class TitleFacts(
    val genres: List<String> = emptyList(),
    val year: Int? = null,
    /** IMDb's score, 0.0–10.0. */
    val imdb: Double? = null,
    val atMs: Long = 0,
) {
    companion object {
        fun of(meta: MetaItem, imdb: Double?, nowMs: Long) = TitleFacts(
            genres = meta.allGenres.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() },
            year = (CardFacts.year(meta.releaseInfo) ?: CardFacts.year(meta.year))?.toInt(),
            imdb = imdb, atMs = nowMs,
        )
    }
}

enum class WatchState { IN_PROGRESS, NOT_STARTED, FINISHED }

/** Null means any. */
data class LibraryFilter(
    val type: String? = null,
    val state: WatchState? = null,
    val genre: String? = null,
    val years: IntRange? = null,
    /** At least this IMDb score. */
    val score: Int? = null,
)

class LibraryEntry(val item: LibraryItem, val state: WatchState, val facts: TitleFacts?)

/** The Library's filters. Each menu offers only what the other filters leave, and how many titles that is. */
object LibraryFilters {
    data class Option<T>(val value: T, val count: Int)

    /**
     * Stremio counts a series as watched from its first episode, so a series with episodes marked is
     * finished only when it is [caughtUp]; null (not known) falls back to Stremio's flag.
     */
    fun state(item: LibraryItem, caughtUp: Boolean?): WatchState = when {
        item.isInContinueWatching -> WatchState.IN_PROGRESS
        item.type != "series" || !item.state.anyEpisodeWatched -> if (item.watched) WatchState.FINISHED else WatchState.NOT_STARTED
        caughtUp ?: item.watched -> WatchState.FINISHED
        else -> WatchState.IN_PROGRESS
    }

    /** A title whose genre, year or score isn't known never matches a filter on it. */
    fun matches(e: LibraryEntry, f: LibraryFilter): Boolean =
        (f.type == null || e.item.type == f.type) &&
            (f.state == null || e.state == f.state) &&
            (f.genre == null || e.facts?.genres.orEmpty().any { it.equals(f.genre, ignoreCase = true) }) &&
            (f.years == null || e.facts?.year?.let { it in f.years } == true) &&
            (f.score == null || e.facts?.imdb?.let { it >= f.score } == true)

    fun genres(entries: List<LibraryEntry>, f: LibraryFilter): List<Option<String>> =
        entries.filter { matches(it, f.copy(genre = null)) }.flatMap { it.facts?.genres.orEmpty() }
            .groupBy { it.lowercase() }.toSortedMap().values.map { Option(it.first(), it.size) }

    /** This year and last, then each decade, newest first. */
    fun years(entries: List<LibraryEntry>, f: LibraryFilter, thisYear: Int): List<Option<IntRange>> {
        val years = entries.filter { matches(it, f.copy(years = null)) }.mapNotNull { it.facts?.year }
        val decades = years.map { it / 10 * 10 }.distinct().sortedDescending().map { it..(it + 9) }
        return (listOf(thisYear..thisYear, (thisYear - 1)..(thisYear - 1)) + decades)
            .map { r -> Option(r, years.count { it in r }) }.filter { it.count > 0 }
    }

    /** "9 or more" down to "5 or more". */
    fun scores(entries: List<LibraryEntry>, f: LibraryFilter): List<Option<Int>> {
        val scores = entries.filter { matches(it, f.copy(score = null)) }.mapNotNull { it.facts?.imdb }
        return (9 downTo 5).map { min -> Option(min, scores.count { it >= min }) }.filter { it.count > 0 }
    }
}
