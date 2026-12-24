package com.vyrk.tv.ui.screens

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.Redact
import com.vyrk.core.catalog.CatalogRules
import com.vyrk.core.library.LibraryEntry
import com.vyrk.core.library.LibraryFilter
import com.vyrk.core.library.LibraryFilters
import com.vyrk.core.library.LibraryItem
import com.vyrk.core.library.WatchState
import com.vyrk.tv.R
import com.vyrk.tv.data.AccountState
import com.vyrk.tv.data.ProfileSession
import com.vyrk.tv.ui.LocalApp
import com.vyrk.tv.ui.Origin
import com.vyrk.tv.ui.Overlay
import com.vyrk.tv.ui.browse.Poster
import com.vyrk.tv.ui.browse.posterState
import com.vyrk.tv.ui.components.ButtonStyle
import com.vyrk.tv.ui.components.Tag
import com.vyrk.tv.ui.components.VyrkButton
import com.vyrk.tv.ui.components.VyrkChip
import com.vyrk.tv.ui.components.WrapRow
import com.vyrk.tv.ui.overlays.ChoiceMenu
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.traceFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.vyrk.tv.ui.tryRequestFocus

private fun LibraryItem.toPreview() = MetaPreview(id = id, type = type, name = name, poster = poster)

@Composable
fun LibraryScreen(session: ProfileSession, onPlay: (MetaPreview, Origin?) -> Unit) {
    val app = LocalApp.current
    val library by session.library.collectAsState()
    val sstate by session.state.collectAsState()
    val account by session.account.collectAsState()
    val syncing by session.syncing.collectAsState()
    val scope = rememberCoroutineScope()
    val graph = com.vyrk.tv.ui.LocalGraph.current
    var filter by remember { mutableStateOf(LibraryFilter()) }
    var sort by remember { mutableStateOf("recent") }
    var showHidden by remember { mutableStateOf(false) }
    val c = Vyrk.colors
    val hidden = sstate.hiddenContinueWatching
    val all = remember(library, hidden) { library.values.filter { it.inLibrary || it.id in hidden } }
    val shelf = remember(all, hidden, showHidden) { all.filter { if (showHidden) it.id in hidden else it.inLibrary } }
    // The library holds no genres, years or scores: they're looked up while it's open, and kept.
    LaunchedEffect(session, all.map { it.id to it.state.watched }) {
        delay(300)
        session.facts.load(all) { graph.cardFacts.load(it.toPreview(), session.effectiveAddons(), needImdb = true).imdb }
    }
    val titles by session.facts.titles.collectAsState()
    val left by session.facts.left.collectAsState()
    val looking by session.facts.loading.collectAsState()
    val entries = remember(shelf, titles, left) { shelf.map { LibraryEntry(it, LibraryFilters.state(it, session.facts.caughtUp(it)), titles[it.id]) } }
    val items = remember(entries, filter, sort) {
        val list = entries.filter { LibraryFilters.matches(it, filter) }.map { it.item }
        when (sort) {
            "name" -> list.sortedBy { it.name.lowercase() }
            "unwatched" -> list.sortedWith(compareBy<LibraryItem> { it.watched }.thenByDescending { it.mtimeMs })
            else -> list.sortedByDescending { it.state.lastWatchedMs ?: it.mtimeMs }
        }
    }
    val stateReq = remember { FocusRequester() }
    val menuReqs = remember { List(3) { FocusRequester() } }
    var menu by remember { mutableStateOf<Int?>(null) }
    var returnTo by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(returnTo, menu) { if (menu == null) returnTo?.let { withFrameNanos { }; menuReqs[it].tryRequestFocus(); returnTo = null } }
    fun closeMenu() { returnTo = menu; menu = null }
    // The title the remote is on can leave the grid (marked watched under In progress, or removed
    // from the library): the one that takes its place gets the remote, or the filters if none is left.
    var on by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val cardReq = remember { FocusRequester() }
    val gap = remember(items) { derivedStateOf { on?.takeIf { (id, _) -> items.none { it.id == id } }?.second?.coerceAtMost(items.lastIndex) } }.value
    val uncovered = app.overlays.isEmpty()
    LaunchedEffect(app.focusTabsTick) { on = null } // Back went to the tabs
    LaunchedEffect(gap, uncovered) {
        if (gap == null || !uncovered) return@LaunchedEffect
        // Android gives a lost focus to the tabs, which can come after the first try. Once one lands, [gap] is null and this stops.
        repeat(5) { withFrameNanos { }; (if (gap >= 0) cardReq else stateReq).tryRequestFocus() }
    }
    val offGrid = Modifier.onFocusChanged { if (it.hasFocus) on = null }
    Column(Modifier.fillMaxSize().padding(horizontal = Dimens.screenMargin, vertical = 12.dp)) {
        WrapRow(offGrid) {
            VyrkChip(str(R.string.filter_all), filter.type == null, { filter = filter.copy(type = null) }, Modifier.traceFocus("library:all"))
            VyrkChip(str(R.string.tab_movies), filter.type == "movie", { filter = filter.copy(type = "movie") }, Modifier.traceFocus("library:movies"))
            VyrkChip(str(R.string.shows), filter.type == "series", { filter = filter.copy(type = "series") }, Modifier.traceFocus("library:shows"))
            Spacer(Modifier.width(16.dp))
            VyrkChip(str(R.string.sort_recent), sort == "recent", { sort = "recent" }, Modifier.traceFocus("library:sort_recent"))
            VyrkChip(str(R.string.sort_name), sort == "name", { sort = "name" }, Modifier.traceFocus("library:sort_name"))
            VyrkChip(str(R.string.sort_unwatched), sort == "unwatched", { sort = "unwatched" }, Modifier.traceFocus("library:sort_unwatched"))
            Spacer(Modifier.width(16.dp))
            if (account is AccountState.Connected) VyrkButton(str(if (syncing) R.string.syncing else R.string.sync_now), icon = R.drawable.ic_refresh, onClick = { scope.launch { session.syncNow() } }, modifier = Modifier.traceFocus("library:sync"))
            if (sstate.hiddenContinueWatching.isNotEmpty()) VyrkButton(str(R.string.hidden_n, sstate.hiddenContinueWatching.size), onClick = { showHidden = !showHidden }, modifier = Modifier.traceFocus("library:hidden"))
        }
        Spacer(Modifier.height(8.dp))
        WrapRow(offGrid) {
            WATCH_STATES.forEachIndexed { i, (state, label) ->
                VyrkChip(str(label), filter.state == state, { filter = filter.copy(state = state.takeIf { filter.state != it }) },
                    (if (i == 0) Modifier.focusRequester(stateReq) else Modifier).traceFocus("library:state:${state.name.lowercase()}"))
            }
            Spacer(Modifier.width(16.dp))
            VyrkChip((filter.genre ?: str(R.string.discover_genre)) + " ▾", filter.genre != null, { menu = 0 }, Modifier.focusRequester(menuReqs[0]).traceFocus("library:genre"))
            VyrkChip((filter.years?.let { yearsLabel(it) } ?: str(R.string.year)) + " ▾", filter.years != null, { menu = 1 }, Modifier.focusRequester(menuReqs[1]).traceFocus("library:year"))
            VyrkChip((filter.score?.let { "IMDb $it+" } ?: str(R.string.rating)) + " ▾", filter.score != null, { menu = 2 }, Modifier.focusRequester(menuReqs[2]).traceFocus("library:rating"))
            // Clear goes once pressed, so the remote moves off it first.
            if (filter != LibraryFilter(type = filter.type)) VyrkChip(str(R.string.clear), false,
                { stateReq.tryRequestFocus(); filter = LibraryFilter(type = filter.type) }, Modifier.traceFocus("library:clear"))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when (account) {
                is AccountState.Connected -> str(R.string.synced_with_account)
                is AccountState.Expired -> str(R.string.session_expired)
                else -> str(R.string.saved_on_device)
            }, style = Vyrk.type.labelM, color = if (account is AccountState.Expired) c.warning else c.textMuted,
        )
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            com.vyrk.tv.ui.components.EmptyState(R.drawable.ic_library, str(when {
                shelf.isNotEmpty() -> if (looking) R.string.loading else R.string.no_filter_matches
                showHidden -> R.string.no_hidden
                else -> R.string.library_empty
            }))
        } else LazyVerticalGrid(GridCells.Adaptive(132.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(items, key = { _, it -> it.id }) { i, it ->
                val m = it.toPreview()
                Poster(m, 118.dp, posterState(it, sstate.newEpisodes[it.id].orEmpty(), com.vyrk.tv.ui.browse.rememberEpisodesLeft(session, it)),
                    modifier = (if (i == gap) Modifier.focusRequester(cardReq) else Modifier).onFocusChanged { f -> if (f.isFocused) on = it.id to i },
                    onClick = {
                        if (showHidden) { session.restoreHidden(it.id); return@Poster }
                        app.push(Overlay.Info(m, Origin("library", "grid", i, it.id), focusResume = it.isInContinueWatching))
                    },
                    onLongClick = { app.push(Overlay.ItemMenu(m, Origin("library", "grid", i, it.id))) },
                    onPlayPause = {}, traceLabel = "library#$i")
            }
        }
    }
    menu?.let { which ->
        val any = str(if (which == 0) R.string.anime_all_genres else R.string.any)
        val options: List<Pair<Any?, String>> = when (which) {
            0 -> LibraryFilters.genres(entries, filter).map { it.value to "${it.value} (${it.count})" }
            1 -> LibraryFilters.years(entries, filter, java.time.Year.now().value).map { it.value to "${yearsLabel(it.value)} (${it.count})" }
            else -> LibraryFilters.scores(entries, filter).map { it.value to "IMDb ${it.value}+ (${it.count})" }
        }
        ChoiceMenu<Any?>(
            title = str(when (which) { 0 -> R.string.discover_genre; 1 -> R.string.year; else -> R.string.rating }),
            values = listOf<Pair<Any?, String>>(null to any) + options,
            selected = when (which) { 0 -> filter.genre; 1 -> filter.years; else -> filter.score },
            trace = "library:option", note = if (looking) str(R.string.loading) else null, key = { it.toString().lowercase() }, onDismiss = ::closeMenu,
        ) { value ->
            filter = when (which) {
                0 -> filter.copy(genre = value as String?)
                1 -> filter.copy(years = value as IntRange?)
                else -> filter.copy(score = value as Int?)
            }
            closeMenu()
        }
    }
}

private val WATCH_STATES = listOf(
    WatchState.IN_PROGRESS to R.string.in_progress, WatchState.NOT_STARTED to R.string.not_started, WatchState.FINISHED to R.string.finished,
)

@Composable
private fun yearsLabel(years: IntRange): String = if (years.first == years.last) "${years.first}" else str(R.string.decade_n, years.first)

/**
 * Settings › Add-ons, top: Install from URL and Save to account, or the URL keyboard while typing.
 * [typing] is the URL so far, or null when not typing.
 */
@Composable
fun AddonActions(session: ProfileSession, typing: String?, onTyping: (String?) -> Unit) {
    val app = LocalApp.current
    val account by session.account.collectAsState()
    val scope = rememberCoroutineScope()
    val c = Vyrk.colors
    val savedMsg = str(R.string.saved_to_account)
    val state by session.state.collectAsState()
    // When the keyboard closes, its keys leave the screen: give focus back to Install from URL.
    val installReq = remember { FocusRequester() }
    var refocus by remember { mutableStateOf(false) }
    LaunchedEffect(typing == null) { if (typing == null && refocus) { refocus = false; installReq.tryRequestFocus() } }
    if (typing == null) {
        WrapRow(spacing = 6.dp) {
            VyrkButton(str(R.string.install_from_url), icon = R.drawable.ic_plus, style = ButtonStyle.BRAND, shape = Dimens.pillShape, glow = true, onClick = { refocus = true; onTyping("") },
                modifier = Modifier.focusRequester(installReq).traceFocus("addons:install_url"))
            if (account is AccountState.Connected) VyrkButton(str(R.string.save_to_account), onClick = { scope.launch { if (session.saveAddonsToAccount()) app.showToast(savedMsg) } }, modifier = Modifier.traceFocus("addons:save"))
        }
        if (account is AccountState.Connected && state.addonsRevision != state.addonsSyncedRevision)
            Text(str(R.string.addons_pending_sync), style = Vyrk.type.bodyS, color = c.textMuted)
        return
    }
    Column(Modifier.fillMaxWidth().background(c.panel.copy(alpha = 0.72f), RoundedCornerShape(16.dp)).border(1.dp, c.gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text(str(R.string.addon_url), style = Vyrk.type.labelL, color = c.textMuted)
        Text(typing.ifEmpty { "https://…/manifest.json" }, style = Vyrk.type.titleM, color = if (typing.isEmpty()) c.textMuted else c.text, maxLines = 3)
        Spacer(Modifier.height(10.dp))
        UrlKeyboard(onChar = { onTyping(typing + it) }, onBackspace = { onTyping(typing.dropLast(1)) }, onClear = { onTyping("") })
        Spacer(Modifier.height(10.dp))
        WrapRow {
            VyrkButton(str(R.string.next), style = ButtonStyle.BRAND, onClick = {
                val input = typing; onTyping(null)
                val url = com.vyrk.core.addon.AddonUrls.normaliseInstallUrl(input) ?: input
                app.push(Overlay.InstallConfirm(null, url, external = false))
                scope.launch {
                    val d = session.fetchManifest(input)
                    val top = app.overlays.lastOrNull()
                    if (top is Overlay.InstallConfirm && top.input == url) app.replaceTop(top.copy(descriptor = d.getOrNull(), error = d.exceptionOrNull()?.let { "fetch" }))
                }
            }, modifier = Modifier.traceFocus("addons:url_next"))
            VyrkButton(str(R.string.cancel), onClick = { onTyping(null) }, modifier = Modifier.traceFocus("addons:url_cancel"))
        }
    }
}

/** One installed add-on in Settings › Add-ons: details, tags and its actions. */
@Composable
fun AddonCard(session: ProfileSession, d: com.vyrk.core.addon.Descriptor, index: Int, lastIndex: Int) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val c = Vyrk.colors
    val refreshedMsg = str(R.string.addon_refreshed)
    val m = d.manifest
    val skipped = CatalogRules.needsStreamingServer(d, com.vyrk.tv.ui.LocalGraph.current.debrid.connected)
    // A management card on dark steel; its edge lights cyan while one of its actions has focus.
    var within by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().onFocusChanged { within = it.hasFocus }
            .background(if (within) c.raised.copy(alpha = 0.78f) else c.panel.copy(alpha = 0.66f), shape)
            .border(1.dp, if (within) c.gold.copy(alpha = 0.45f) else c.text.copy(alpha = 0.07f), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.steel, c.panel)), RoundedCornerShape(12.dp))
                    .border(1.dp, c.gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (m.logo == null) Text(m.name.take(1).uppercase(), style = Vyrk.type.cinematicS, color = c.gold.copy(alpha = 0.7f))
                m.logo?.let { AsyncImage(it, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(5.dp)) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(m.name, style = Vyrk.type.titleL, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Tag("v${m.version}", color = c.gold, background = c.gold.copy(alpha = 0.14f))
                    Text("#${index + 1}", style = Vyrk.type.labelM, color = c.textMuted)
                }
                Text(Redact.url(d.transportUrl), style = Vyrk.type.labelS, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        m.description?.let { Text(it, style = Vyrk.type.bodyS, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(6.dp))
        WrapRow(spacing = 5.dp) {
            m.resources.forEach { Tag(it.name) }
            m.types.forEach { Tag(it, background = c.gold.copy(alpha = 0.16f), color = c.gold) }
        }
        if (skipped) Text(str(R.string.needs_streaming_server), style = Vyrk.type.bodyS, color = c.warning, modifier = Modifier.padding(top = 6.dp))
        if (com.vyrk.core.addon.AddonUrls.isUnencryptedPublic(d.transportUrl)) Text(str(R.string.addon_not_encrypted), style = Vyrk.type.bodyS, color = c.warning, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        WrapRow(spacing = 6.dp) {
            if (index > 0) VyrkButton(str(R.string.move_up), icon = R.drawable.ic_up, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape, onClick = { scope.launch { session.move(m.id, -1) } }, modifier = Modifier.traceFocus("addon:$index:up"))
            if (index < lastIndex) VyrkButton(str(R.string.move_down), icon = R.drawable.ic_down, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape, onClick = { scope.launch { session.move(m.id, 1) } }, modifier = Modifier.traceFocus("addon:$index:down"))
            if (m.behaviorHints.configurable) VyrkButton(str(R.string.configure), icon = R.drawable.ic_qr, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape, onClick = { app.push(Overlay.AddonQr(d)) }, modifier = Modifier.traceFocus("addon:$index:configure"))
            VyrkButton(str(R.string.refresh), icon = R.drawable.ic_refresh, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape, onClick = { scope.launch { if (session.refreshAddon(m.id)) app.showToast(refreshedMsg) } }, modifier = Modifier.traceFocus("addon:$index:refresh"))
            if (!d.flags.protected) VyrkButton(str(R.string.remove), icon = R.drawable.ic_trash, style = ButtonStyle.OUTLINE, height = 32.dp, shape = Dimens.pillShape, onClick = { scope.launch { session.remove(m.id) } }, modifier = Modifier.traceFocus("addon:$index:remove"))
        }
    }
}

/** Keyboard for URLs: letters, digits and URL punctuation. */
@Composable
fun UrlKeyboard(onChar: (Char) -> Unit, onBackspace: () -> Unit, onClear: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryRequestFocus() }
    val keys = "abcdefghijklmnopqrstuvwxyz0123456789:/.-_?=&%".toList()
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        keys.chunked(8).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEachIndexed { i, ch ->
                    VyrkButton(ch.toString(), onClick = { onChar(ch) }, horizontalPadding = 0.dp, modifier = Modifier.width(36.dp).then(if (r == 0 && i == 0) Modifier.focusRequester(first) else Modifier).traceFocus("urlkey:$ch"))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VyrkButton("https://", onClick = { "https://".forEach(onChar) })
            VyrkButton("/manifest.json", onClick = { "/manifest.json".forEach(onChar) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VyrkButton(str(R.string.key_backspace), onClick = onBackspace)
            VyrkButton(str(R.string.key_clear), onClick = onClear)
        }
    }
}
