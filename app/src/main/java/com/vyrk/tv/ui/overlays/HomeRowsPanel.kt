package com.vyrk.tv.ui.overlays

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.vyrk.core.catalog.CatalogRules
import com.vyrk.core.catalog.RowOrder
import com.vyrk.tv.R
import com.vyrk.tv.ui.LocalSession
import com.vyrk.tv.ui.browse.CW_ROW
import com.vyrk.tv.ui.browse.REC_ROWS
import com.vyrk.tv.ui.browse.Seasonal
import com.vyrk.tv.ui.browse.Top10
import com.vyrk.tv.ui.browse.UPCOMING_ROW
import com.vyrk.tv.ui.browse.homeCatalogs
import com.vyrk.tv.ui.browse.homeHiddenKey
import com.vyrk.tv.ui.browse.homeRowOrder
import com.vyrk.tv.ui.browse.rowId
import com.vyrk.tv.ui.components.ButtonStyle
import com.vyrk.tv.ui.components.OnOffControl
import com.vyrk.tv.ui.components.VyrkButton
import com.vyrk.tv.ui.components.glassPanel
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.traceFocus
import com.vyrk.tv.ui.tryRequestFocus

/**
 * Arrange Home rows: OK picks a row up, Up and Down move it, OK puts it down (Back puts it back
 * where it was). The switch beside each row shows or hides it. Every change is saved at once.
 */
@Composable
internal fun HomeRowsPanel() {
    val session = LocalSession.current ?: return
    val settings by session.settings.collectAsState()
    val c = Vyrk.colors
    val hidden = remember(settings.hiddenRows) { settings.hiddenRows.mapTo(HashSet(), ::rowId) }
    val catalogs = remember { homeCatalogs(session.effectiveAddons()).distinctBy { it.key } }
    val titles = mapOf(
        CW_ROW to str(R.string.continue_watching), UPCOMING_ROW to str(R.string.upcoming_episodes),
        Top10.MOVIES to str(R.string.top10_movies), Top10.SHOWS to str(R.string.top10_shows),
        Seasonal.CHRISTMAS to str(R.string.christmas_movies), REC_ROWS to str(R.string.because_you_watched, "…"),
    ) + catalogs.associate { it.key to CatalogRules.rowTitle(it) }
    fun order(saved: List<String>) = homeRowOrder(catalogs.map { it.key }, hidden, saved).filter { it != Seasonal.CHRISTMAS || Seasonal.isChristmas() }
    var rows by remember { mutableStateOf(order(settings.homeRowOrder)) }
    /** Where the picked-up row is now; null when none is. */
    var held by remember { mutableStateOf<Int?>(null) }
    /** The rows, and the picked-up row's place, before it was picked up. */
    var before by remember { mutableStateOf(rows to 0) }
    // Focus belongs to places, not rows: moving a row swaps two titles and focus steps along with it.
    val places = remember { List(rows.size) { FocusRequester() } }
    LaunchedEffect(Unit) { places.first().tryRequestFocus() }
    fun save() = session.updateSettings { it.copy(homeRowOrder = RowOrder.merge(rows, it.homeRowOrder)) }
    fun move(by: Int) {
        val from = held ?: return
        val to = from + by
        if (to !in rows.indices) return
        rows = rows.toMutableList().also { it[from] = rows[to]; it[to] = rows[from] }
        held = to
        places[to].tryRequestFocus()
    }
    BackHandler(enabled = held != null) {
        rows = before.first; held = null
        places[before.second].tryRequestFocus()
    }
    Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.CenterEnd) {
        Column(
            Modifier.padding(end = 60.dp, top = 28.dp, bottom = 28.dp).width(480.dp).glassPanel(RoundedCornerShape(22.dp)).padding(vertical = 20.dp)
                .onPreviewKeyEvent { e ->
                    val key = e.nativeKeyEvent
                    when {
                        held == null -> false
                        key.keyCode == KeyEvent.KEYCODE_DPAD_UP || key.keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (key.action == KeyEvent.ACTION_DOWN) move(if (key.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1)
                            true
                        }
                        // The row stays in hand until OK or Back.
                        else -> key.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || key.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    }
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(str(R.string.arrange_home_rows), style = Vyrk.type.headlineS, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                VyrkButton(str(R.string.reset_order), icon = R.drawable.ic_refresh, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape,
                    modifier = Modifier.traceFocus("homerows:reset"), onClick = {
                        rows = order(emptyList())
                        session.updateSettings { it.copy(homeRowOrder = emptyList()) }
                    })
            }
            Text(str(if (held != null) R.string.home_rows_moving else R.string.home_rows_hint), style = Vyrk.type.labelM, color = if (held != null) c.gold else c.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEachIndexed { i, id ->
                    val shown = id !in hidden
                    Row(Modifier.fillMaxWidth().alpha(if (held == null || held == i) 1f else 0.45f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlaceButton(titles[id] ?: id, held = held == i, shown = shown, Modifier.weight(1f).focusRequester(places[i]).traceFocus("homerow:$i")) {
                            if (held == null) { before = rows to i; held = i } else { held = null; save() }
                        }
                        OnOffControl(shown, "homerow:$i", str(R.string.on), str(R.string.off)) { on ->
                            val key = catalogs.firstOrNull { it.key == id }?.let(::homeHiddenKey) ?: id
                            session.updateSettings { s -> s.copy(hiddenRows = if (on) s.hiddenRows.filterTo(LinkedHashSet()) { rowId(it) != id } else s.hiddenRows + key) }
                        }
                    }
                }
            }
        }
    }
}

/** One row's title: outlined in gold when selected, solid gold while picked up. */
@Composable
private fun PlaceButton(title: String, held: Boolean, shown: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Vyrk.colors
    val fill = if (held) c.gold else c.steel.copy(alpha = 0.55f)
    val ink = when { held -> c.onGold; shown -> c.text; else -> c.textMuted }
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = ClickableSurfaceDefaults.shape(Dimens.pillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = fill, contentColor = ink,
            focusedContainerColor = if (held) c.gold else c.gold.copy(alpha = 0.18f), focusedContentColor = ink,
            pressedContainerColor = fill, pressedContentColor = ink,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        border = ClickableSurfaceDefaults.border(border = Border.None, focusedBorder = Border(BorderStroke(2.dp, c.goldHighlight), shape = Dimens.pillShape)),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Vyrk.type.labelL, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (held) Text("▲ ▼", style = Vyrk.type.labelM, color = ink)
        }
    }
}
