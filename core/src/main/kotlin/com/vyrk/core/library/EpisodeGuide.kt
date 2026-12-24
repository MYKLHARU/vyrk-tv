package com.vyrk.core.library

import com.vyrk.core.addon.Video
import kotlinx.serialization.json.JsonPrimitive

/** Season order and the episode to watch next, shared by the TV and phone title pages. */
object EpisodeGuide {
    /** Seasons in order, with specials (season 0) last. */
    fun seasons(videos: List<Video>): List<Int> =
        videos.mapNotNull { it.season }.distinct().sortedWith(compareBy { if (it == 0) Int.MAX_VALUE else it })

    /** When the episode airs or aired, in epoch milliseconds, or null if the add-on gave no usable date. */
    fun releasedAt(v: Video): Long? = v.released?.let { LibraryItem.parseTime(JsonPrimitive(it)) }

    /** Every episode in watching order, without the specials. */
    private fun numbered(videos: List<Video>): List<Video> =
        videos.filter { (it.season ?: 0) > 0 }.sortedWith(compareBy({ it.season ?: 0 }, { it.episode ?: 0 }))

    /** The episodes out by now, without the specials. One without a date counts as aired. */
    fun aired(videos: List<Video>, nowMs: Long): List<Video> = numbered(videos).filter { (releasedAt(it) ?: 0L) <= nowMs }

    /** A season's [aired] episodes, how many of those are [watched], and how many are still [toCome]. */
    data class SeasonProgress(val watched: Int, val aired: Int, val toCome: Int)

    /** Each season's progress. An episode without a date counts as aired, as everywhere here. */
    fun progress(videos: List<Video>, watched: WatchedBitField?, nowMs: Long): Map<Int, SeasonProgress> {
        val seen = watched?.watchedIds().orEmpty()
        return videos.filter { it.season != null }.groupBy { it.season ?: 0 }.mapValues { (_, episodes) ->
            val (aired, toCome) = episodes.partition { (releasedAt(it) ?: 0L) <= nowMs }
            SeasonProgress(aired.count { it.id in seen }, aired.size, toCome.size)
        }
    }

    /**
     * Aired episodes after the last one watched: what is left before you've caught up. Earlier ones
     * never marked watched don't count, as for [upNextId]. Null when no episode has been watched, or
     * the last one isn't in [videos]. A list of only the newest episodes will do: the watched marks
     * can't be read against part of a list, but they name the last one.
     */
    fun left(videos: List<Video>, item: LibraryItem, nowMs: Long): Int? {
        val watched = item.state.lastWatchedEpisode ?: return null
        val ordered = numbered(videos)
        val last = ordered.indexOfFirst { it.id == watched }
        return if (last < 0) null else ordered.drop(last + 1).count { (releasedAt(it) ?: 0L) <= nowMs }
    }

    /**
     * Up next: the episode in progress, else the first aired, unwatched episode after the last
     * watched one. Specials are never up next.
     */
    fun upNextId(videos: List<Video>, item: LibraryItem?, watched: WatchedBitField?, nowMs: Long): String? {
        val ordered = numbered(videos)
        item?.state?.videoId?.takeIf { id -> item.isInContinueWatching && ordered.any { it.id == id } }?.let { return it }
        val last = ordered.indexOfLast { watched?.getVideo(it.id) == true }
        if (last < 0) return null
        return ordered.drop(last + 1).firstOrNull { watched?.getVideo(it.id) != true && (releasedAt(it) ?: 0L) <= nowMs }?.id
    }

    /**
     * The season a title page opens at: the one with the last played episode, else the up-next
     * episode's, else the first numbered season, else specials.
     */
    fun startSeason(videos: List<Video>, item: LibraryItem?, upNextId: String?): Int {
        fun seasonOf(id: String?) = id?.let { vid -> videos.firstOrNull { it.id == vid }?.season }
        val seasons = seasons(videos)
        return seasonOf(item?.state?.videoId) ?: seasonOf(upNextId) ?: seasons.firstOrNull { it > 0 } ?: seasons.firstOrNull() ?: 1
    }
}
