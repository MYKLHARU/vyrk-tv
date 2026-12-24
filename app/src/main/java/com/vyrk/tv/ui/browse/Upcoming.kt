package com.vyrk.tv.ui.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.vyrk.core.catalog.AnimeBrowse
import com.vyrk.core.library.UpcomingEpisodes
import com.vyrk.tv.R
import com.vyrk.tv.data.ProfileSession
import com.vyrk.tv.ui.str
import java.time.ZoneId
import java.util.Date

const val UPCOMING_ROW = "upcoming"
private const val PER_ROW = 20

/** The next episode of a card's show and when it airs. */
@Immutable
data class Airs(val atMs: Long, val season: Int, val episode: Int, val title: String) {
    val code: String get() = "S$season E$episode"
}

/** When an episode airs, short enough for a card: Today, Tomorrow, the weekday within a week, else the date. */
@Composable
fun airDay(atMs: Long): String {
    val locale = androidx.core.os.ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: java.util.Locale.getDefault()
    return when (val days = UpcomingEpisodes.daysUntil(atMs, System.currentTimeMillis(), ZoneId.systemDefault())) {
        0 -> str(R.string.today)
        1 -> str(R.string.tomorrow)
        else -> {
            val pattern = if (days in 2..6) "EEE" else android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd")
            java.text.SimpleDateFormat(pattern, locale).format(Date(atMs))
        }
    }
}

/** "Tomorrow · S4 E6 · Its title", for the expanded card. */
@Composable
fun airsLabel(airs: Airs): String = listOf(airDay(airs.atMs), airs.code, airs.title).filter { it.isNotBlank() }.joinToString(" · ")

/**
 * Home's Upcoming Episodes row: the next episode of each show in your library or Continue Watching,
 * soonest first. Asked for in one request and kept for six hours; worked out again whenever VYRK
 * comes back to the front, so an episode leaves the row once it has aired. Anime is left out, as
 * everywhere on Home.
 */
@Composable
fun rememberUpcomingRows(session: ProfileSession, hiddenContinueWatching: Set<String>, enabled: Boolean): List<RowState> {
    val addons by session.addons.collectAsState()
    val library by session.library.collectAsState()
    val settings by session.settings.collectAsState()
    val row = remember { RowState(UPCOMING_ROW, RowKind.CATALOG, null, "") }
    row.title = str(R.string.upcoming_episodes)
    val series = remember(library, hiddenContinueWatching) { UpcomingEpisodes.series(library.values, hiddenContinueWatching) }
    // The library changes with every saved position; ask again only when the shows themselves do.
    val ids = remember(series) { series.mapTo(HashSet()) { it.id } }
    val latest by rememberUpdatedState(series)
    val on = enabled && UPCOMING_ROW !in settings.hiddenRows
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ids, addons, on) {
        if (!on) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val metas = session.calendar(latest) ?: return@repeatOnLifecycle
            val shows = UpcomingEpisodes.list(latest, metas, System.currentTimeMillis()).map { u ->
                u to u.meta.toPreview().copy(name = u.item.name.ifBlank { u.meta.name }, poster = u.item.poster ?: u.meta.poster)
            }.filterNot { (u, m) -> u.meta.malId != null || u.meta.kitsuId != null || AnimeBrowse.isAnimeTitle(m) }.take(PER_ROW)
            row.airs = shows.associate { (u, m) -> m.id to Airs(u.airsAtMs, u.video.season ?: 0, u.video.episode ?: 0, u.video.displayTitle) }
            row.items = shows.map { it.second }
            row.loadedOnce = true
        }
    }
    return if (on && row.items.isNotEmpty()) listOf(row) else emptyList()
}
