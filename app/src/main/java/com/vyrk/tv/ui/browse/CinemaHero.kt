package com.vyrk.tv.ui.browse

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vyrk.tv.ui.theme.motionSpec
import com.vyrk.tv.ui.theme.Motion
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.vyrk.tv.ui.components.VyrkIconButton
import com.vyrk.tv.ui.preview.BannerPlayback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import com.vyrk.tv.R
import com.vyrk.tv.ui.components.VyrkButton
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.traceFocus
import com.vyrk.tv.ui.tryRequestFocus

private val HERO_INSET = 26.dp

/** One line of facts. Only display values actually supplied for this title. */
@Composable
private fun FeaturedFacts(meta: MetaPreview, full: MetaItem?) {
    val facts = rememberCardFacts(meta, full)
    val genre = (full?.allGenres?.ifEmpty { meta.genres } ?: meta.genres).firstOrNull { it.isNotBlank() }
    val duration = com.vyrk.core.addon.RuntimeText.format(full?.runtime ?: meta.runtime)
    Row(Modifier.height(22.dp).widthIn(max = 460.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(listOfNotNull(typeLabel(meta), genre, facts.year, duration).joinToString("  •  "),
            style = Vyrk.type.labelL, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false))
        facts.certificate?.takeIf { it.isNotBlank() }?.let { certificate ->
            Text(certificate, style = Vyrk.type.labelM, color = Color.White, maxLines = 1,
                modifier = Modifier.widthIn(max = 78.dp).border(1.dp, Color.White.copy(alpha = 0.62f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp))
        }
    }
}

@Composable
internal fun CinemaHero(
    items: List<MetaPreview>,
    index: Int,
    full: MetaItem?,
    art: TitleArt,
    height: Dp,
    hasProgress: Boolean,
    inLibrary: Boolean,
    playback: BannerPlayback?,
    watchReq: FocusRequester,
    onWatch: () -> Unit,
    onInfo: () -> Unit,
    onLibrary: () -> Unit,
    onMenu: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
) {
    val meta = items.getOrNull(index) ?: return
    val c = Vyrk.colors
    val carousel = items.size > 1
    val title = full?.name?.takeIf { it.isNotBlank() } ?: meta.name
    val titleKey = com.vyrk.core.art.Artwork.titleKey(meta.type, meta.id)
    val buttonHeight = 38.dp
    val audioReq = remember { FocusRequester() }
    val nextReq = remember { FocusRequester() }
    val soundAvailable = playback?.source != null
    var soundFocused by remember { androidx.compose.runtime.mutableStateOf(false) }
    // Keep a focused speaker mounted until Play takes focus, or the TV moves to the tab bar.
    LaunchedEffect(soundAvailable) {
        if (!soundAvailable && soundFocused) watchReq.tryRequestFocus()
    }
    Box(
        Modifier.fillMaxWidth().height(height).padding(horizontal = Dimens.screenMargin + HERO_INSET)
            .onFocusChanged { onFocusChanged(it.hasFocus) }
            .focusProperties { onEnter = { watchReq.tryRequestFocus() } }
            .onPreviewKeyEvent { e ->
                when {
                    e.key == Key.Menu -> { if (e.type == KeyEventType.KeyUp) onMenu(); true }
                    carousel && (e.key == Key.MediaPrevious || e.key == Key.MediaNext) -> {
                        if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) {
                            if (e.key == Key.MediaPrevious) onPrev() else onNext()
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusGroup()
    ) {
        com.vyrk.tv.ui.components.VyrkMark(22.dp, accent = c.gold, highlight = c.goldHighlight,
            modifier = Modifier.padding(top = 19.dp))
        if (soundAvailable || soundFocused) {
            val muted = playback?.muted ?: true
            VyrkIconButton(
                if (muted) R.drawable.ic_banner_muted else R.drawable.ic_audio,
                str(if (muted) R.string.unmute_trailer else R.string.mute_trailer),
                onClick = { playback?.muted = !muted }, size = 34.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 17.dp)
                    .focusRequester(audioReq).onFocusChanged { soundFocused = it.isFocused }
                    .focusProperties { down = if (carousel) nextReq else watchReq; left = watchReq }
                    .traceFocus("hero:sound"),
            )
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxHeight().padding(top = 48.dp, bottom = 22.dp)
            .width(500.dp), verticalArrangement = Arrangement.Bottom) {
            if (art.logos.isEmpty() && !art.logosLoading) {
                Box(Modifier.weight(1f).width(410.dp), contentAlignment = Alignment.BottomStart) {
                    Text(title, style = Vyrk.type.cinematicL, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } else {
                HeroLogo(titleKey, title, art.logos, 330.dp, 112.dp, Vyrk.type.cinematicL, Modifier.weight(1f), loading = art.logosLoading)
            }
            Box(Modifier.height(10.dp))
            FeaturedFacts(meta, full)
            Box(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VyrkButton(
                    if (hasProgress) str(R.string.resume) else str(R.string.play),
                    onClick = onWatch, onLongClick = onMenu, icon = R.drawable.ic_play,
                    height = buttonHeight, horizontalPadding = 22.dp, shape = Dimens.pillShape,
                    modifier = Modifier.focusRequester(watchReq).traceFocus("hero:watch").onPreviewKeyEvent { e ->
                        if (carousel && e.key == Key.DirectionLeft) {
                            if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) onPrev()
                            true
                        } else false
                    },
                )
                VyrkButton(str(R.string.more_info), onClick = onInfo, onLongClick = onMenu, icon = R.drawable.ic_info,
                    height = buttonHeight, horizontalPadding = 16.dp, modifier = Modifier.traceFocus("hero:info"))
                VyrkIconButton(
                    if (inLibrary) R.drawable.ic_check else R.drawable.ic_plus,
                    str(if (inLibrary) R.string.remove_from_library else R.string.add_to_library),
                    onClick = onLibrary, onLongClick = onMenu, size = buttonHeight, active = inLibrary,
                    modifier = Modifier.focusProperties {
                        if (!carousel && soundAvailable) right = audioReq
                    }.traceFocus("hero:library"),
                )
            }
        }
        if (carousel) {
            Row(Modifier.align(Alignment.BottomEnd).padding(bottom = 22.dp).height(buttonHeight),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.padding(end = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items.indices.forEach { i ->
                        val selected = i == index
                        val width by androidx.compose.animation.core.animateDpAsState(
                            if (selected) 18.dp else 5.dp, motionSpec(Motion.STANDARD), label = "position")
                        Box(Modifier.size(width, 5.dp).background(if (selected) Color.White else Color.White.copy(alpha = 0.46f), CircleShape))
                    }
                }
                VyrkIconButton(R.drawable.ic_left, str(R.string.back) + " · " + items[(index + items.size - 1) % items.size].name,
                    onClick = onPrev, size = 34.dp, modifier = Modifier.traceFocus("hero:previous"))
                VyrkIconButton(R.drawable.ic_right, str(R.string.next) + " · " + items[(index + 1) % items.size].name,
                    onClick = onNext, size = 34.dp, modifier = Modifier.focusRequester(nextReq)
                        .focusProperties { if (soundAvailable) { up = audioReq; right = audioReq } }
                        .traceFocus("hero:next"))
            }
        }
    }
}
