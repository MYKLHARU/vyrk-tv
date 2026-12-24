package com.vyrk.core.library

import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.Video
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The next episode of each show you follow, for Home's Upcoming Episodes row. Air dates come from
 * the catalogue Stremio's calendar uses: add-ons that declare the [EXTRA] extra (Cinemeta does)
 * answer many shows in one request, each with its recent and coming episodes.
 */
object UpcomingEpisodes {
    const val EXTRA = "calendarVideosIds"
    /** Further ahead than this, dates are mostly placeholders. */
    const val HORIZON_MS = 90L * 24 * 3600 * 1000

    data class Upcoming(val item: LibraryItem, val meta: MetaItem, val video: Video, val airsAtMs: Long)

    /** Shows in the library or in Continue Watching (unless [hidden] there), the latest used first. */
    fun series(items: Collection<LibraryItem>, hidden: Set<String> = emptySet()): List<LibraryItem> =
        items.filter { it.type == "series" && it.behaviorHints.defaultVideoId == null && (it.inLibrary || it.isInContinueWatching && it.id !in hidden) }
            .sortedByDescending { it.mtimeMs }.take(NewEpisodes.ITEMS_COUNT)

    /** Episodes still to air within [HORIZON_MS], soonest first, and when; specials don't count. */
    fun coming(videos: List<Video>, nowMs: Long): List<Pair<Video, Long>> =
        videos.filter { (it.season ?: 0) > 0 && it.episode != null }
            .mapNotNull { v -> EpisodeGuide.releasedAt(v)?.let { v to it } }
            .filter { (_, at) -> at > nowMs && at <= nowMs + HORIZON_MS }
            .sortedWith(compareBy({ it.second }, { it.first.season }, { it.first.episode }))

    /** Each show's next episode, soonest first; shows with nothing coming are left out. */
    fun list(series: List<LibraryItem>, metas: Map<String, MetaItem>, nowMs: Long): List<Upcoming> =
        series.mapNotNull { item ->
            val meta = metas[item.id] ?: return@mapNotNull null
            coming(meta.videos, nowMs).firstOrNull()?.let { (video, at) -> Upcoming(item, meta, video, at) }
        }.sortedBy { it.airsAtMs }

    /** Calendar days from now to [airsAtMs] where the viewer is: 0 today, 1 tomorrow. */
    fun daysUntil(airsAtMs: Long, nowMs: Long, zone: ZoneId): Int =
        ChronoUnit.DAYS.between(Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate(), Instant.ofEpochMilli(airsAtMs).atZone(zone).toLocalDate()).toInt()
}
