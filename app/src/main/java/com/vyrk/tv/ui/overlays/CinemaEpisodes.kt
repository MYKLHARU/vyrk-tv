package com.vyrk.tv.ui.overlays

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.vyrk.core.addon.RuntimeText
import com.vyrk.core.addon.Video
import com.vyrk.tv.R
import com.vyrk.tv.ui.components.Icon
import com.vyrk.tv.ui.components.Tag
import com.vyrk.tv.ui.components.WrapRow
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.tryRequestFocus

private const val EDGE = 5
private const val GAP = 12

/** Make room for the focus ring on both sides. Fill short rows from the leading edge. */
internal fun episodeColumns(widthDp: Float, fontScale: Float): Int {
    val minimum = 188f * fontScale.coerceAtLeast(1f)
    return ((widthDp - EDGE * 2 + GAP) / (minimum + GAP)).toInt().coerceAtLeast(1)
}

@Composable
internal fun CinemaEpisodeGrid(
    episodes: List<Video>, next: String?, season: FocusRequester,
    episode: @Composable (Video, Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = episodeColumns(maxWidth.value, scale)
        // Fit two complete lines when possible. On a short display keep the
        // text readable and let the grid scroll instead of clipping it.
        val height = ((maxHeight - (EDGE * 2 + GAP).dp) / 2)
            .coerceAtLeast((86f + 64f * scale).dp)
        val index = episodes.indexOfFirst { it.id == next }.coerceAtLeast(0)
        val grid = rememberLazyGridState(initialFirstVisibleItemIndex = index / columns * columns)
        val entry = remember { FocusRequester() }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns), state = grid,
            modifier = Modifier.fillMaxSize().focusProperties { onEnter = { entry.tryRequestFocus() } }.focusGroup(),
            contentPadding = PaddingValues(EDGE.dp),
            verticalArrangement = Arrangement.spacedBy(GAP.dp),
            horizontalArrangement = Arrangement.spacedBy(GAP.dp),
        ) {
            itemsIndexed(episodes, key = { _, video -> video.id }) { i, video ->
                var cell = Modifier.height(height)
                if (i == index) cell = cell.focusRequester(entry)
                if (i < columns) cell = cell.focusProperties { up = season }
                episode(video, cell)
            }
        }
    }
}

@Composable
internal fun CinemaEpisodeFace(
    video: Video, watched: Boolean, progress: Float, upNext: Boolean, isNew: Boolean,
    future: Boolean, date: String?, blur: Boolean,
) {
    val c = Vyrk.colors
    val number = listOfNotNull(video.season?.let { "S$it" }, video.episode?.let { "E$it" }).joinToString(" · ")
    Column(Modifier.fillMaxSize().padding(5.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(listOf(c.stageSurface, c.stage)))) {
            Text("E${video.episode ?: ""}", style = Vyrk.type.cinematicM, color = c.accent.copy(alpha = 0.5f),
                modifier = Modifier.align(Alignment.Center))
            if (video.thumbnail != null) AsyncImage(video.thumbnail, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(if (blur && Build.VERSION.SDK_INT >= 31) Modifier.blur(10.dp) else Modifier))
            if (watched || future) Box(Modifier.fillMaxSize().background(c.shade.copy(alpha = if (future) 0.55f else 0.3f)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
            Row(Modifier.fillMaxWidth().padding(7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (number.isNotBlank()) Tag(number, color = Color.White, background = Color.Black.copy(alpha = 0.74f))
                Spacer(Modifier.weight(1f))
                when {
                    watched -> Box(Modifier.size(19.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(R.drawable.ic_check, str(R.string.watched), Modifier.size(11.dp), tint = c.onAccent)
                    }
                    upNext || isNew -> Tag(str(if (upNext) R.string.next_episode else R.string.badge_new),
                        color = c.onAccent, background = c.accent)
                }
            }
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(date.orEmpty(), style = Vyrk.type.labelS, color = Color.White, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (!future) RuntimeText.format(video.runtime)?.let {
                    Text(it, style = Vyrk.type.labelM, color = Color.White, maxLines = 1)
                }
            }
            if (progress > 0f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                .background(Color.White.copy(alpha = 0.22f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0.03f, 1f)).fillMaxHeight().background(c.accent))
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp)) {
            Text(video.displayTitle.ifBlank { number }, style = Vyrk.type.titleM, color = c.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (blur) str(R.string.hidden_synopsis) else video.synopsis.orEmpty(),
                style = Vyrk.type.bodyS, color = c.textSecondary, minLines = 2, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Keep the grid geometry fixed when an episode's watched actions open. */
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
