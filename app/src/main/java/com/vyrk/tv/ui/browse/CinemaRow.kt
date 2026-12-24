package com.vyrk.tv.ui.browse

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.library.LibraryItem
import com.vyrk.tv.data.ProfileSession
import com.vyrk.tv.ui.FocusTrace
import com.vyrk.tv.ui.LocalTraceLayer
import com.vyrk.tv.ui.components.OpenOrigin
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.theme.motionSpec

/** A real, stationary focus target. Left and Right change the title inside it, so even the
 * last title and short rows stay on the same axis. Up and Down remain normal TV focus moves. */
@Composable
internal fun CinemaRow(
    items: List<MetaPreview>,
    trace: String,
    height: Dp,
    callbacks: PosterCallbacks,
    library: Map<String, LibraryItem>,
    newEpisodes: Map<String, Set<String>>,
    modifier: Modifier = Modifier,
    inset: Dp = Dimens.screenMargin,
    row: RowState? = null,
    restoreIndex: Int? = null,
    onRestored: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    action: String? = null,
    actionTrace: String = "",
    onAction: () -> Unit = {},
    details: MetaItem? = null,
    searchSession: ProfileSession? = null,
    autoPreview: Boolean = false,
    sound: Boolean = false,
) {
    if (items.isEmpty()) return
    val requester = remember { FocusRequester() }
    val layer = LocalTraceLayer.current
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var focused by remember { mutableStateOf(false) }
    var cursor by rememberSaveable(trace) { mutableIntStateOf(0) }
    var selectedId by rememberSaveable(trace) { mutableStateOf<String?>(null) }
    val last = items.lastIndex + if (action != null) 1 else 0
    // Keep the title when a live library row is reordered. If it disappears, use its neighbour.
    val index = cinemaPosition(items, restoreIndex, cursor, selectedId, last)
    val meta = items.getOrNull(index)
    // Search providers often return a poster and year only. Fetch details just for
    // the settled result. Browse already shares its metadata with the page.
    val full = if (focused && searchSession != null && meta != null) {
        produceMeta(searchSession, meta, debounceMs = 250).value
    } else meta?.let { com.vyrk.core.art.Artwork.matchingMeta(it, details) }
    fun select(i: Int) {
        cursor = i.coerceIn(0, last)
        selectedId = items.getOrNull(cursor)?.id
    }
    LaunchedEffect(index, meta?.id) { select(index) }
    LaunchedEffect(restoreIndex) {
        if (restoreIndex == null) return@LaunchedEffect
        select(index)
        repeat(24) {
            withFrameNanos { }
            if (runCatching { requester.requestFocus() }.getOrDefault(false)) {
                onRestored()
                return@LaunchedEffect
            }
        }
        onRestored()
    }
    LaunchedEffect(focused, index, meta, actionTrace) {
        if (!focused) return@LaunchedEffect
        FocusTrace.set(layer, if (meta != null) "$trace#$index" else actionTrace)
        if (meta != null) callbacks.onFocused(meta, index)
    }
    LaunchedEffect(focused, index, items.size) {
        if (focused && meta != null && index >= items.size - 6) onLoadMore()
    }

    val portrait = height * (2f / 3f)
    val expanded = height * (16f / 9f)
    val width by animateDpAsState(if (focused) expanded else portrait, motionSpec(230), label = "cinema width")
    val scroll = animateFloatAsState(index.toFloat(), motionSpec(230), label = "cinema scroll")
    val c = Vyrk.colors
    val gap = 11.dp
    val pitch = portrait + gap
    fun card(i: Int): CinemaFace {
        val title = items.getOrNull(i) ?: return CinemaFace(null, i, action = action)
        return CinemaFace(title, i, row?.kind, library[title.id], newEpisodes[title.id].orEmpty(), row?.airs?.get(title.id))
    }
    val face = card(index)
    val description = face.spoken()
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(height + 8.dp).clipToBounds().padding(vertical = 4.dp)) {
            // Limit work to the visible strip plus one spare poster at each end. The incoming
            // poster slides under the stationary border while the landscape artwork dissolves.
            val count = (maxWidth / pitch).toInt() + 2
            val start = (index - 1).coerceAtLeast(0)
            val end = (index + count).coerceAtMost(last)
            Box(Modifier.padding(start = inset + width + gap).fillMaxSize().clipToBounds()) {
                for (i in start..end) key(i) {
                    val poster = card(i)
                    Box(Modifier.size(portrait, height).graphicsLayer {
                        val delta = (i - 1 - scroll.value).coerceIn(-2f, count.toFloat())
                        translationX = (if (rtl) -1 else 1) * delta * pitch.toPx()
                    }.clearAndSetSemantics { }.pointerInput(i, poster.meta, last) {
                        detectTapGestures { select(i); requester.requestFocus() }
                    }) {
                        CinemaCard(poster, portrait, height, wide = false)
                    }
                }
            }
            if (index > 0 && inset > gap) {
                Box(Modifier.width(inset - gap).fillMaxHeight().clipToBounds()) {
                    Box(Modifier.wrapContentWidth(androidx.compose.ui.Alignment.End, unbounded = true).width(portrait)) {
                        CinemaCard(card(index - 1), portrait, height, wide = false)
                    }
                }
            }

            Surface(
                onClick = {
                    if (meta == null) onAction() else {
                        OpenOrigin.from(coords[0])
                        callbacks.onClick(meta, index)
                    }
                },
                onLongClick = { if (meta != null) callbacks.onLongClick(meta, index) else onAction() },
                modifier = Modifier.padding(start = inset).size(width, height).onPlaced { coords[0] = it }
                    .focusRequester(requester).onFocusChanged { focused = it.isFocused }
                    .semantics {
                        contentDescription = description
                        if (focused) liveRegion = LiveRegionMode.Polite
                        horizontalScrollAxisRange = ScrollAxisRange({ index.toFloat() }, { last.toFloat() })
                        scrollBy { x, _ ->
                            val next = (index + x.compareTo(0f)).coerceIn(0, last)
                            if (next != index) select(next)
                            next != index
                        }
                    }
                    .onPreviewKeyEvent { e ->
                        when (e.key) {
                            Key.DirectionLeft, Key.DirectionRight -> {
                                val step = if ((e.key == Key.DirectionRight) != rtl) 1 else -1
                                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                val next = cursor + step
                                if (next !in 0..last) return@onPreviewKeyEvent false
                                select(next)
                                true
                            }
                            Key.Menu, Key.MediaPlayPause, Key.MediaPlay -> {
                                if (meta == null || e.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                                if (e.key == Key.Menu) callbacks.onLongClick(meta, index) else callbacks.onPlayPause(meta, index)
                                true
                            }
                            else -> false
                        }
                    },
                shape = ClickableSurfaceDefaults.shape(Dimens.posterShape),
                colors = ClickableSurfaceDefaults.colors(containerColor = c.raised, focusedContainerColor = c.raised),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Color.White))),
                glow = ClickableSurfaceDefaults.glow(focusedGlow = androidx.tv.material3.Glow.None),
            ) {
                Crossfade(face, animationSpec = motionSpec(220), label = "cinema artwork") { card ->
                    CinemaCard(card, if (focused) expanded else portrait, height, wide = focused)
                }
                if (autoPreview && focused && meta != null) {
                    com.vyrk.tv.ui.preview.HeaderTrailer(meta, full, sound, Modifier.fillMaxSize())
                }
            }
        }
        if (focused) {
            Crossfade(meta, animationSpec = motionSpec(200), label = "cinema description",
                modifier = Modifier.padding(start = inset, end = inset).fillMaxWidth().height(82.dp)) { title ->
                if (title != null) CinemaCaption(title, if (title == meta) full else null)
            }
        }
    }
}

internal fun cinemaPosition(items: List<MetaPreview>, restore: Int?, cursor: Int, selectedId: String?, last: Int): Int {
    if (restore != null) return restore.coerceIn(0, items.lastIndex)
    if (selectedId != null && items.getOrNull(cursor)?.id != selectedId) {
        val match = items.indexOfFirst { it.id == selectedId }
        return if (match >= 0) match else cursor.coerceIn(0, items.lastIndex)
    }
    return cursor.coerceIn(0, last)
}
