package com.vyrk.tv.ui.browse

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.layout.layout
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
import com.vyrk.tv.ui.theme.LocalReduceMotion
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.theme.motionSpec

/** The facts and two lines of synopsis under the frame. */
internal val captionHeight = 82.dp

/** A real, stationary focus target. Left and Right change the title inside it, so even the
 * last title and short rows stay on the same axis. Up and Down remain normal TV focus moves. */
@OptIn(ExperimentalFoundationApi::class)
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
    val vertical = LocalBringIntoViewSpec.current as? CinemaScrollSpec
    // Cancel immediately on another focus move. Horizontal selection stays in
    // this same surface and never restarts vertical scrolling.
    LaunchedEffect(focused, vertical) {
        if (focused && vertical != null) coords[0]?.let { vertical.reveal(it) }
    }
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
    // Ordinary key presses already updated both values. Only reconcile a restored,
    // removed or reordered item here.
    if (index != cursor || selectedId != meta?.id) SideEffect { select(index) }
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

    @Composable
    fun card(i: Int): CinemaFace {
        val title = items.getOrNull(i) ?: return remember(i, action) { CinemaFace(null, i, action = action) }
        val kind = row?.kind
        val item = library[title.id]
        val episodes = newEpisodes[title.id].orEmpty()
        val airs = row?.airs?.get(title.id)
        return remember(title, i, kind, item, episodes, airs) { CinemaFace(title, i, kind, item, episodes, airs) }
    }
    val face = card(index)
    CinemaRail(
        index, last, height, focused, { focused = it }, requester, coords, face.spoken(),
        onSelect = { select(it) },
        // [cursor], not [index]: a second press can come before the first has been drawn.
        onMove = { step -> (cursor + step in 0..last).also { if (it) select(cursor + step) } },
        onClick = {
            if (meta == null) onAction() else {
                OpenOrigin.from(coords[0])
                callbacks.onClick(meta, index)
            }
        },
        onLongClick = { if (meta != null) callbacks.onLongClick(meta, index) else onAction() },
        modifier = modifier, inset = inset,
        onKey = { key ->
            when {
                meta == null -> false
                key == Key.Menu -> { callbacks.onLongClick(meta, index); true }
                key == Key.MediaPlayPause || key == Key.MediaPlay -> { callbacks.onPlayPause(meta, index); true }
                else -> false
            }
        },
        caption = { space ->
            Crossfade(meta, animationSpec = motionSpec(200), label = "cinema description", modifier = space) { title ->
                if (title != null) CinemaCaption(title, if (title == meta) full else null)
            }
        },
        frame = { width ->
            Crossfade(face, animationSpec = motionSpec(220), label = "cinema artwork") { card ->
                CinemaCard(card, width, height, wide = focused)
            }
            if (autoPreview && focused && meta != null) {
                com.vyrk.tv.ui.preview.HeaderTrailer(meta, full, sound, Modifier.fillMaxSize(), cinema = true)
            }
        },
    ) { i, width -> CinemaCard(card(i), width, height, wide = false) }
}

/**
 * The fixed frame of a Cinema row and the cards that slide past it, for titles and episodes alike.
 * The frame is the only focus target. Left and Right ask [onMove], and leave the row when it says no.
 * While focused it widens over a [caption]; [card] draws the entry at an index at the width given.
 */
@Composable
internal fun CinemaRail(
    index: Int, last: Int, height: Dp, focused: Boolean, onFocused: (Boolean) -> Unit,
    requester: FocusRequester, coords: Array<LayoutCoordinates?>, description: String,
    onSelect: (Int) -> Unit, onMove: (Int) -> Boolean, onClick: () -> Unit, onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    inset: Dp = Dimens.screenMargin,
    /** Where focus goes from the frame, when that isn't simply the nearest thing. */
    exits: Modifier = Modifier,
    /** Any other key, as it is released. */
    onKey: (Key) -> Boolean = { false },
    caption: @Composable (Modifier) -> Unit,
    frame: @Composable (Dp) -> Unit,
    card: @Composable (Int, Dp) -> Unit,
) {
    val portrait = height * (2f / 3f)
    val expanded = height * (16f / 9f)
    // A single transition keeps the outgoing synopsis from disappearing in one
    // layout pass and pulling the incoming row up by its entire height.
    val target = if (focused) 1f else 0f
    // With reduced motion, apply both caption sizes in the focus pass, before
    // measuring the destination. A zero-duration animation still waits a frame.
    val expansion = if (LocalReduceMotion.current) rememberUpdatedState(target)
        else animateFloatAsState(target, motionSpec(ROW_CHANGE_MS), label = "cinema focus")
    val width = remember(expansion, portrait, expanded) {
        derivedStateOf { portrait + (expanded - portrait) * expansion.value }
    }
    val scroll = animateFloatAsState(index.toFloat(), motionSpec(230), label = "cinema scroll")
    val c = Vyrk.colors
    val gap = 11.dp
    val pitch = portrait + gap
    val tapped by rememberUpdatedState(onSelect)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(height + 8.dp).clipToBounds().padding(vertical = 4.dp)) {
            // Follow the animated position even when the remote repeats faster than the
            // transition. Only crossing a card edge needs to change the poster set.
            val available = maxWidth - inset - gap
            val window by remember(available, width, pitch, scroll, last) {
                derivedStateOf(structuralEqualityPolicy()) {
                    cinemaWindow(scroll.value, (available - width.value) / pitch, last)
                }
            }
            val first = window.first
            Row(Modifier.fillMaxSize().padding(start = inset + gap).layout { measurable, constraints ->
                val offset = width.value.roundToPx().coerceIn(0, constraints.maxWidth)
                val remaining = constraints.maxWidth - offset
                val strip = measurable.measure(constraints.copy(minWidth = remaining, maxWidth = remaining))
                layout(constraints.maxWidth, strip.height) { strip.placeRelative(offset, 0) }
            }.clipToBounds().wrapContentWidth(Alignment.Start, unbounded = true).graphicsLayer {
                val delta = first - 1 - scroll.value
                translationX = (if (rtl) -1 else 1) * delta * (portrait.roundToPx() + gap.roundToPx())
            }, horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (i in window) key(i) {
                    Box(Modifier.size(portrait, height).clearAndSetSemantics { }.pointerInput(i) {
                        detectTapGestures { tapped(i); requester.requestFocus() }
                    }) {
                        card(i, portrait)
                    }
                }
            }
            if (index > 0 && inset > gap) {
                Box(Modifier.width(inset - gap).fillMaxHeight().clipToBounds()) {
                    Box(Modifier.wrapContentWidth(androidx.compose.ui.Alignment.End, unbounded = true).width(portrait)) {
                        card(index - 1, portrait)
                    }
                }
            }

            Surface(
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = Modifier.padding(start = inset).height(height).layout { measurable, constraints ->
                    val w = width.value.roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
                    val card = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                    layout(card.width, card.height) { card.place(0, 0) }
                }.onPlaced { coords[0] = it }.then(exits)
                    .focusRequester(requester).onFocusChanged { onFocused(it.isFocused) }
                    .semantics {
                        contentDescription = description
                        if (focused) liveRegion = LiveRegionMode.Polite
                        horizontalScrollAxisRange = ScrollAxisRange({ index.toFloat() }, { last.toFloat() })
                        scrollBy { x, _ ->
                            val next = (index + x.compareTo(0f)).coerceIn(0, last)
                            if (next != index) onSelect(next)
                            next != index
                        }
                    }
                    .onPreviewKeyEvent { e ->
                        when (e.key) {
                            Key.DirectionLeft, Key.DirectionRight ->
                                e.type == KeyEventType.KeyDown && onMove(if ((e.key == Key.DirectionRight) != rtl) 1 else -1)
                            else -> e.type == KeyEventType.KeyUp && onKey(e.key)
                        }
                    },
                shape = ClickableSurfaceDefaults.shape(Dimens.posterShape),
                colors = ClickableSurfaceDefaults.colors(containerColor = c.raised, focusedContainerColor = c.raised),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Color.White))),
                glow = ClickableSurfaceDefaults.glow(focusedGlow = androidx.tv.material3.Glow.None),
            ) {
                frame(if (focused) expanded else portrait)
            }
        }
        // Avoid composing the incoming text on the keypress frame when the
        // caption is still fully clipped. Keep the old text until it closes.
        val showCaption by remember(expansion) { derivedStateOf { expansion.value > 0f } }
        if (showCaption) {
            caption(Modifier.padding(horizontal = inset).fillMaxWidth().clipToBounds()
                .layout { measurable, constraints ->
                    // Measure the text at full size. Only the space reserved in the
                    // list and the clip change while the row expands or contracts.
                    val text = measurable.measure(constraints)
                    val visible = (captionHeight * expansion.value).roundToPx()
                    layout(text.width, visible) { text.place(0, 0) }
                }.height(captionHeight))
        }
    }
}

/** The strip starts after the focused card. One extra title covers fractional scroll. */
internal fun cinemaWindow(scroll: Float, visibleSlots: Float, last: Int): IntRange {
    val first = scroll.toInt().coerceIn(0, last) + 1
    val slots = kotlin.math.ceil(visibleSlots.coerceAtLeast(0f)).toInt()
    return first..minOf(last, first + slots)
}

internal fun cinemaPosition(items: List<MetaPreview>, restore: Int?, cursor: Int, selectedId: String?, last: Int): Int {
    if (restore != null) return restore.coerceIn(0, items.lastIndex)
    if (selectedId != null && items.getOrNull(cursor)?.id != selectedId) {
        val match = items.indexOfFirst { it.id == selectedId }
        return if (match >= 0) match else cursor.coerceIn(0, items.lastIndex)
    }
    return cursor.coerceIn(0, last)
}
