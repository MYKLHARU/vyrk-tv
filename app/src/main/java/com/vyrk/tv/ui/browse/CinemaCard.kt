package com.vyrk.tv.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.RuntimeText
import com.vyrk.core.catalog.CardFacts
import com.vyrk.core.art.Artwork
import com.vyrk.core.library.LibraryItem
import com.vyrk.tv.R
import com.vyrk.tv.ui.LocalGraph
import com.vyrk.tv.ui.overlays.continueLabel
import com.vyrk.tv.ui.str
import com.vyrk.tv.ui.theme.Dimens
import com.vyrk.tv.ui.theme.Vyrk

internal data class CinemaFace(
    val meta: MetaPreview?,
    val index: Int,
    val kind: RowKind? = null,
    val item: LibraryItem? = null,
    val newEpisodes: Set<String> = emptySet(),
    val airs: Airs? = null,
    val action: String? = null,
) {
    @Composable
    fun spoken(): String {
        val title = meta ?: return action.orEmpty()
        val state = posterState(item, newEpisodes)
        return listOfNotNull(title.name, spokenFacts(rememberCardFacts(title)),
            if (airs != null) airsLabel(airs) else continueLabel(item?.takeIf { it.isInContinueWatching }),
            if (state.isNew) str(R.string.badge_new) else null,
            if (state.progress > 0f) "${(state.progress * 100).toInt()}%" else null,
            if (state.watched) "✓" else null).filter(String::isNotBlank).joinToString(", ")
    }
}

@Composable
internal fun CinemaCard(face: CinemaFace, width: Dp, height: Dp, wide: Boolean) {
    val c = Vyrk.colors
    val meta = face.meta
    Box(Modifier.fillMaxSize().clip(Dimens.posterShape).background(c.raised)) {
        if (meta == null) {
            Text(face.action.orEmpty(), style = Vyrk.type.titleL, color = c.text, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(12.dp))
            return@Box
        }
        val state = posterState(face.item, face.newEpisodes)
        val shared = if (wide) LocalFocusArt.current?.takeIf { it.type == meta.type && it.id == meta.id }?.art else null
        val ids = LocalGraph.current.animeArtIds
        val candidates = remember(meta, wide, shared?.backdrops, ids) {
            val poster = listOfNotNull(meta.poster, Artwork.metahubPoster(meta.id))
            val art = Artwork.forBackdrop(meta.background, "w1280")
            if (wide) {
                val lookup = Artwork.lookupId(meta) ?: ids.lookupId(meta.id, meta.type)
                (listOfNotNull(art) + shared?.backdrops.orEmpty() +
                    listOfNotNull(lookup?.let(Artwork::metahubBackground)) + poster).distinct()
            } else (poster + listOfNotNull(art)).distinct()
        }
        var failed by remember(meta.id, wide) { mutableStateOf(emptySet<String>()) }
        val url = candidates.firstOrNull { it !in failed }
        var landscapePoster by remember(url) { mutableStateOf(false) }
        if (url != null) {
            if (wide) {
                CardArtwork(url, 16f / 9f, onError = { failed = failed + url },
                    knownAspect = if (url == meta.poster && url != meta.background) 2f / 3f else 0f)
            } else {
                AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                    onSuccess = { landscapePoster = it.result.image.width > it.result.image.height },
                    onError = { failed = failed + url })
            }
        }
        val inset = if (wide) 16.dp else 9.dp
        val showName = wide || url == null || landscapePoster || Artwork.isKeyArt(url) ||
            (url == meta.background && url != meta.poster)
        if (showName) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0.36f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
            // Some providers bake lettering into the backdrop. Keep our logo small and
            // give it its own dark corner instead of laying it across the centre.
            if (wide) Box(Modifier.fillMaxSize().background(Brush.linearGradient(
                0f to Color.Black.copy(alpha = .62f), .52f to Color.Transparent,
                start = androidx.compose.ui.geometry.Offset(0f, Float.POSITIVE_INFINITY),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f))))
            val logos = shared?.logos?.takeIf { it.isNotEmpty() } ?: cardLogos(meta)
            val titleWidth = if (wide) width * 0.45f else width - inset * 2
            Box(Modifier.align(Alignment.BottomStart).padding(start = inset,
                bottom = inset + if (state.progress > 0f) 8.dp else 0.dp)) {
                CardTitle(meta, logos, titleWidth, height * 0.26f,
                    if (wide) Vyrk.type.headlineL else Vyrk.type.titleL,
                    Alignment.BottomStart, TextAlign.Start, decodeWidth = if (wide) 640 else 320)
            }
        }
        if (face.kind == RowKind.TOP10) {
            Box(Modifier.padding(7.dp).background(Color.Black.copy(alpha = 0.60f), RoundedCornerShape(6.dp)).padding(4.dp)) {
                RankNumber(face.index + 1, height * 0.18f)
            }
        }
        CardCorner(state.watched && (wide || face.airs == null), null, CardScale.Tv, tickSize = 20.dp)
        val badge = when {
            face.airs != null -> if (wide) airsLabel(face.airs) else airDay(face.airs.atMs) + " · " + face.airs.code
            state.progress > 0f -> continueLabel(face.item)
            state.isNew -> str(R.string.badge_new)
            else -> null
        }
        if (badge != null) Text(badge, style = Vyrk.type.labelM, color = Color.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier
                .align(if (wide) Alignment.BottomEnd else Alignment.TopEnd)
                .padding(end = 9.dp, top = 9.dp, bottom = 15.dp)
                .widthIn(max = if (wide) width * 0.38f else width - 18.dp)
                .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp))
        if (state.progress > 0f) {
            Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 9.dp, vertical = 7.dp)
                .fillMaxWidth().height(3.dp).clip(Dimens.pillShape).background(Color.White.copy(alpha = 0.36f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(state.progress.coerceIn(.03f, 1f)).background(c.accent))
            }
        }
    }
}

@Composable
internal fun CinemaCaption(meta: MetaPreview, full: MetaItem?) {
    val text = full?.description?.takeIf { it.isNotBlank() } ?: meta.description
    val facts = rememberCardFacts(meta, full)
    val genre = (full?.allGenres?.ifEmpty { meta.genres } ?: meta.genres).firstOrNull { it.isNotBlank() }
    val duration = RuntimeText.format(full?.runtime ?: meta.runtime)
    val certificate = (facts.certificate ?: full?.certification)?.takeIf { it.isNotBlank() }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(listOfNotNull(typeLabel(meta), genre, facts.year, duration).joinToString("  •  "),
                style = Vyrk.type.titleM, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false))
            if (certificate != null) CertificateBadge(certificate, CardScale.Tv)
            facts.imdb?.let {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.vyrk.tv.ui.components.Icon(R.drawable.ic_star, null, Modifier.size(12.dp), tint = Vyrk.colors.gold)
                    Text(CardFacts.formatImdb(it), style = Vyrk.type.labelL, color = Vyrk.colors.gold)
                }
            }
        }
        if (!text.isNullOrBlank()) Text(text.trim(), color = Vyrk.colors.text.copy(alpha = 0.92f),
            style = Vyrk.type.bodyL.copy(lineBreak = LineBreak.Heading), maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp).widthIn(max = 690.dp))
    }
}
