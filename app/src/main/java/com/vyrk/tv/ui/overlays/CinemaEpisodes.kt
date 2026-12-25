package com.vyrk.tv.ui.overlays

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.vyrk.core.addon.RuntimeText
import com.vyrk.core.addon.Video
import com.vyrk.tv.R
import com.vyrk.tv.ui.FocusTrace
import com.vyrk.tv.ui.LocalTraceLayer
import com.vyrk.tv.ui.browse.CinemaRail
import com.vyrk.tv.ui.browse.captionHeight
import com.vyrk.tv.ui.components.Icon
import com.vyrk.tv.ui.components.Tag
import com.vyrk.tv.ui.components.WrapRow
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.theme.motionSpec
import com.vyrk.tv.ui.tryRequestFocus

/** One episode as the title page shows it. */
internal data class EpisodeFace(
    val video: Video, val watched: Boolean, val progress: Float, val upNext: Boolean, val isNew: Boolean,
    val future: Boolean, val date: String?, val blur: Boolean,
) {
    val number: String get() = listOfNotNull(video.season?.let { "S$it" }, video.episode?.let { "E$it" }).joinToString(" · ")
    val title: String get() = video.displayTitle.ifBlank { number }

    @Composable
    fun spoken(): String = listOfNotNull(number, video.displayTitle, date,
        if (upNext) str(R.string.next_episode) else null, if (isNew) str(R.string.badge_new) else null,
        if (progress > 0f) "${(progress * 100).toInt()}%" else null,
        if (watched) str(R.string.watched) else null).filter(String::isNotBlank).joinToString(", ")
}

/** As tall as the synopsis below allows, with room beside the frame for at least the next episode. */
internal fun cinemaEpisodeHeight(widthDp: Float, heightDp: Float): Float =
    minOf(heightDp - captionHeight.value - 8f, widthDp * 0.55f * 9f / 16f).coerceAtLeast(120f)

/** A season as a Cinema row: its episodes slide past the fixed frame, which opens on [next]. */
@Composable
internal fun CinemaEpisodeRow(
    episodes: List<Video>, next: String?, season: FocusRequester,
    onPlay: (Video) -> Unit, onMenu: (Video) -> Unit,
    face: @Composable (Video) -> EpisodeFace,
) {
    if (episodes.isEmpty()) return
    val layer = LocalTraceLayer.current
    val requester = remember { FocusRequester() }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var focused by remember { mutableStateOf(false) }
    val last = episodes.lastIndex
    val start = episodes.indexOfFirst { it.id == next }.coerceAtLeast(0)
    var cursor by remember { mutableIntStateOf(start) }
    // Follow the next episode as it changes, but never slide the row under the remote.
    LaunchedEffect(start) { if (!focused) cursor = start }
    val index = cursor.coerceIn(0, last)
    val current = face(episodes[index])
    LaunchedEffect(focused, current.video.id) { if (focused) FocusTrace.set(layer, "episode:${current.video.id}") }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = cinemaEpisodeHeight(maxWidth.value, maxHeight.value).dp
        CinemaRail(
            index, last, height, focused, { focused = it }, requester, coords, current.spoken(),
            onSelect = { cursor = it },
            // The ends hold: Right from the last episode would otherwise jump up to Mark season watched.
            onMove = { step -> cursor = (cursor + step).coerceIn(0, last); true },
            onClick = { if (!current.future) onPlay(current.video) },
            onLongClick = { onMenu(current.video) },
            exits = Modifier.focusProperties { up = season },
            onKey = { key -> (key == Key.Menu).also { if (it) onMenu(current.video) } },
            caption = { space ->
                Crossfade(current, animationSpec = motionSpec(200), label = "episode synopsis", modifier = space) { EpisodeCaption(it) }
            },
            frame = { width ->
                Crossfade(current, animationSpec = motionSpec(220), label = "episode still") { EpisodeStill(it, width, wide = focused) }
            },
        ) { i, width -> episodes.getOrNull(i)?.let { EpisodeStill(face(it), width, wide = false) } }
    }
}

/** An episode's picture, or its number without one, under its name and what is left to say about it. */
@Composable
private fun EpisodeStill(face: EpisodeFace, width: Dp, wide: Boolean) {
    val c = Vyrk.colors
    val video = face.video
    val inset = if (wide) 16.dp else 9.dp
    Box(Modifier.fillMaxSize().clip(Dimens.posterShape).background(Brush.linearGradient(listOf(c.stageSurface, c.stage)))) {
        Text("E${video.episode ?: ""}", style = Vyrk.type.cinematicM, color = c.accent.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.Center))
        if (video.thumbnail != null) AsyncImage(video.thumbnail, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().then(if (face.blur && Build.VERSION.SDK_INT >= 31) Modifier.blur(10.dp) else Modifier))
        if (face.future || face.watched && !wide) Box(Modifier.fillMaxSize().background(c.shade.copy(alpha = if (face.future) 0.55f else 0.35f)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
        if (face.number.isNotBlank()) Tag(face.number, Modifier.align(Alignment.TopStart).padding(inset),
            color = Color.White, background = Color.Black.copy(alpha = 0.74f))
        if (face.watched) Box(Modifier.align(Alignment.TopEnd).padding(inset).size(20.dp).background(c.accent, CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(R.drawable.ic_check, null, Modifier.size(11.dp), tint = c.onAccent)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = inset, end = inset, bottom = inset + if (face.progress > 0f) 8.dp else 0.dp)
            .widthIn(max = if (wide) width * 0.75f else width)) {
            if (face.upNext || face.isNew) Tag(str(if (face.upNext) R.string.next_episode else R.string.badge_new),
                Modifier.padding(bottom = 6.dp), color = c.onAccent, background = c.accent)
            Text(face.title, style = if (wide) Vyrk.type.headlineL else Vyrk.type.titleM, color = Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (face.progress > 0f) Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 9.dp, vertical = 7.dp)
            .fillMaxWidth().height(3.dp).clip(Dimens.pillShape).background(Color.White.copy(alpha = 0.36f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(face.progress.coerceIn(0.03f, 1f)).background(c.accent))
        }
    }
}

/** Under the frame: when it aired, how long it is, and its synopsis unless that would give an unwatched episode away. */
@Composable
private fun EpisodeCaption(face: EpisodeFace) {
    val facts = listOfNotNull(face.number.takeIf { it.isNotBlank() }, face.date,
        if (face.future) null else RuntimeText.format(face.video.runtime), if (face.watched) str(R.string.watched) else null)
    val synopsis = face.video.synopsis
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(facts.joinToString("  •  "), style = Vyrk.type.titleM, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(24.dp).wrapContentHeight())
        if (!synopsis.isNullOrBlank()) Text(if (face.blur) str(R.string.hidden_synopsis) else synopsis.trim(),
            style = Vyrk.type.bodyL.copy(lineBreak = LineBreak.Heading), color = Vyrk.colors.text.copy(alpha = 0.92f), maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp).widthIn(max = 690.dp))
    }
}

/** An episode's watched actions: a window of their own in Cinema, so the row stays put behind them. */
@Composable
internal fun EpisodeActions(cinema: Boolean, title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    if (!cinema) {
        WrapRow(modifier = Modifier.padding(top = 6.dp, start = 4.dp), spacing = 6.dp, content = content)
        return
    }
    val c = Vyrk.colors
    OverlayWindow(onDismiss = onClose) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { withFrameNanos { }; first.tryRequestFocus() }
        Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 660.dp).background(c.panel, RoundedCornerShape(20.dp)).padding(24.dp)) {
                Text(title, style = Vyrk.type.headlineS, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(14.dp))
                WrapRow(modifier = Modifier.focusRequester(first), spacing = 8.dp, content = content)
            }
        }
    }
}
