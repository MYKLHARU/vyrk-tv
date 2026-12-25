package com.vyrk.tv.ui.overlays

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.RuntimeText
import com.vyrk.core.addon.Video
import com.vyrk.core.library.EpisodeGuide
import com.vyrk.core.library.LibraryItem
import com.vyrk.tv.R
import com.vyrk.tv.ui.browse.HeroLogo
import com.vyrk.tv.ui.browse.TitleArt
import com.vyrk.tv.ui.components.Clock
import com.vyrk.tv.ui.components.VyrkIconButton
import com.vyrk.tv.ui.components.Wordmark
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.theme.motionSpec
import com.vyrk.tv.ui.traceFocus

/** The button label and the video handed to the player must agree, even for opaque add-on IDs. */
internal fun cinemaPlayEpisode(videos: List<Video>, item: LibraryItem?, now: Long): Video? {
    if (item?.isInContinueWatching == true) return videos.firstOrNull { it.id == item.state.videoId }
    val next = EpisodeGuide.upNextId(videos, item, item?.watchedBitField(videos), now)
    return videos.firstOrNull { it.id == next } ?: EpisodeGuide.aired(videos, now).firstOrNull()
}

@Composable
internal fun CinemaInfo(
    meta: MetaPreview, full: MetaItem?, art: TitleArt, name: String, synopsis: String,
    people: TitlePeople, facts: List<Pair<String, String>>, sections: List<InfoTab>, hasCredits: Boolean,
    openReq: FocusRequester, onBack: () -> Unit, onSection: (InfoTab?) -> Unit,
    badges: @Composable () -> Unit, actions: @Composable () -> Unit, resume: (@Composable () -> Unit)?,
    onSynopsisCut: (Boolean) -> Unit, panel: @Composable (InfoTab) -> Unit,
) {
    val c = Vyrk.colors
    var active by remember(meta.id) { mutableStateOf<InfoTab?>(null) }
    var cut by remember(meta.id) { mutableStateOf(false) }
    // The compact credits already cover the most common fields. Only add a longer
    // details section for an extended synopsis, additional metadata or attribution.
    val summary = setOf(str(R.string.genres), str(R.string.certification), str(R.string.director), str(R.string.created_by))
    val showDetails = cut || hasCredits || facts.any { it.first !in summary || it.second.length > 28 }
    val visible = sections.filter { it != InfoTab.DETAILS || showDetails }
    fun enter(section: InfoTab?) {
        active = section
        onSection(section)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(c.stage)) {
        val screen = maxHeight
        val margin = Dimens.screenMargin
        val tall = screen >= 540.dp
        val hero = screen - if (visible.firstOrNull() == InfoTab.EPISODES && tall) 63.dp else 0.dp
        val heights = visible.associateWith { section ->
            when (section) {
                InfoTab.CAST -> (if (people.cast.isEmpty()) 164.dp else if (people.crew.isEmpty()) 258.dp else 392.dp)
                InfoTab.RELATED -> 310.dp
                InfoTab.EXTRAS -> 240.dp
                InfoTab.DETAILS -> (132 + (if (cut) maxOf(6, facts.size) else (facts.size + 1) / 2) * 40).dp
                else -> screen
            }.coerceAtMost(screen)
        }
        // One continuous page. Only entering a new section moves it. A parent
        // verticalScroll would also respond to the episode row's focus requests.
        val total = heights.values.fold(hero) { h, section -> h + section }
        val range = total - screen
        val target = if (active !in visible) 0.dp else visible.takeWhile { it != active }
            .fold(hero) { y, section -> y + heights.getValue(section) }.coerceAtMost(range)
        val scroll = animateDpAsState(target, motionSpec(295), label = "cinema-info")
        Box(Modifier.fillMaxSize().drawWithContent {
            drawContent()
            if (range > 0.dp) {
                val track = size.height - 32.dp.toPx()
                val h = track * (screen / total)
                drawRoundRect(Color.White.copy(alpha = 0.34f),
                    Offset(size.width - 8.dp.toPx(), 16.dp.toPx() + (track - h) * (scroll.value / range)),
                    Size(4.dp.toPx(), h), CornerRadius(2.dp.toPx()))
            }
        }) {
            Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)
                .height(total).offset { IntOffset(0, -scroll.value.roundToPx()) }) {
                Box(Modifier.fillMaxWidth().height(hero).onFocusChanged { if (it.hasFocus) enter(null) }.focusGroup()) {
                    key(meta.type, meta.id) { TitleBackdrop(art.backdrops, cinema = true, moving = active == null) { 0f } }
                    Column(Modifier.fillMaxSize().padding(horizontal = margin)) {
                        Row(Modifier.fillMaxWidth().padding(top = if (tall) 20.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            VyrkIconButton(R.drawable.ic_left, str(R.string.back), onBack,
                                modifier = Modifier.traceFocus("info:back"), size = 36.dp)
                            Wordmark(28.dp)
                            Spacer(Modifier.weight(1f))
                            Clock()
                        }
                        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Bottom) {
                            val logoH = (screen * 0.165f).coerceAtMost(112.dp)
                            Box(Modifier.weight(1f, fill = false).height(logoH), contentAlignment = Alignment.BottomStart) {
                                HeroLogo(com.vyrk.core.art.Artwork.titleKey(meta.type, meta.id), name, art.logos,
                                    400.dp, logoH, if (name.length > 24) Vyrk.type.displayS else Vyrk.type.displayM,
                                    loading = art.logosLoading)
                            }
                            Spacer(Modifier.height(if (tall) 16.dp else 6.dp))
                            CinemaFacts(meta, full, badges)
                            if (synopsis.isNotBlank()) {
                                Spacer(Modifier.height(if (tall) 14.dp else 6.dp))
                                Text(synopsis, color = c.text, style = if (tall) Vyrk.type.bodyL.copy(fontSize = 18.sp, lineHeight = 24.sp) else Vyrk.type.bodyL,
                                    modifier = Modifier.fillMaxWidth(0.44f), maxLines = if (tall) 3 else 2, overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { cut = it.hasVisualOverflow; onSynopsisCut(cut) })
                            }
                            Spacer(Modifier.height(if (tall) 24.dp else 12.dp))
                            actions()
                            if (resume != null) {
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth(0.5f)) { resume() }
                            }
                        }
                        Spacer(Modifier.height(if (tall) 32.dp else 12.dp))
                        CinemaCredits(meta, full, people, facts, tall)
                        Spacer(Modifier.height(if (tall) 20.dp else 10.dp))
                    }
                }
                visible.forEach { section ->
                    key(section) {
                        val selected = active == section
                        val heading = section == InfoTab.DETAILS || section == InfoTab.RELATED || section == InfoTab.EXTRAS
                        val first = if (section == visible.first()) Modifier.focusRequester(openReq) else Modifier
                        Column(Modifier.fillMaxWidth().height(heights.getValue(section))
                            .onFocusChanged { if (it.hasFocus) enter(section) }.then(first)
                            .then(if (section == InfoTab.DETAILS) Modifier.traceFocus("info:details").focusable() else Modifier.focusGroup())) {
                            Box(Modifier.padding(horizontal = margin).fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.18f)))
                            Spacer(Modifier.height(16.dp))
                            if (heading) {
                                Text(str(section.label), style = Vyrk.type.headlineL,
                                    color = if (selected && section == InfoTab.DETAILS) c.accent else c.text,
                                    modifier = Modifier.padding(horizontal = margin))
                            }
                            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 12.dp)) { panel(section) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaFacts(meta: MetaPreview, full: MetaItem?, badges: @Composable () -> Unit) {
    val c = Vyrk.colors
    val seasons = remember(full) { EpisodeGuide.seasons(full?.videos.orEmpty()).count { it > 0 } }
    val parts = listOfNotNull(
        (full?.releaseInfo ?: meta.releaseInfo)?.takeIf { it.isNotBlank() },
        if (meta.type == "series" && seasons > 0) str(if (seasons == 1) R.string.season_n else R.string.seasons_count, seasons)
            else RuntimeText.format(full?.runtime ?: meta.runtime),
        full?.allGenres?.firstOrNull() ?: meta.genres.firstOrNull(),
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (parts.isNotEmpty()) Text(parts.joinToString("   ·   "), style = Vyrk.type.titleL, color = c.text, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 410.dp))
        badges()
    }
}

@Composable
private fun CinemaCredits(meta: MetaPreview, full: MetaItem?, people: TitlePeople, facts: List<Pair<String, String>>, tall: Boolean) {
    val c = Vyrk.colors
    val director = str(R.string.director)
    val creator = str(R.string.created_by)
    val genres = str(R.string.genres)
    val cast = people.cast.take(3).joinToString(", ") { it.name }
    val main = listOfNotNull(
        facts.firstOrNull { it.first == creator || it.first == director }
            ?: full?.directorNames?.firstOrNull()?.let { director to it },
        if (cast.isNotBlank()) str(R.string.cast) to cast else null,
        facts.firstOrNull { it.first == genres },
    )
    val cells = (main + facts).distinctBy { it.first }.take(3)
    if (cells.isEmpty()) return
    Text(str(if (meta.type == "series") R.string.series_details else R.string.movie_details),
        style = Vyrk.type.headlineL, color = c.text)
    Spacer(Modifier.height(if (tall) 10.dp else 4.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, (label, value) ->
            if (i > 0) Box(Modifier.padding(horizontal = 24.dp).height(36.dp).width(1.dp).background(c.text.copy(alpha = 0.25f)))
            Column(Modifier.weight(if (cells.size == 3 && i == 0) 0.72f else 1f)) {
                Text(label, style = Vyrk.type.titleM, color = c.stageTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(value, style = if (tall) Vyrk.type.headlineS else Vyrk.type.titleL, color = c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
