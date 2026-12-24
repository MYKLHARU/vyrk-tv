package com.vyrk.tv.ui.browse

import com.vyrk.core.addon.Descriptor
import com.vyrk.core.catalog.CatalogRef
import com.vyrk.core.catalog.CatalogRules
import com.vyrk.core.catalog.RowOrder

/** The ID all "Because you watched …" rows share: they change with what you watch, so they move and hide together. */
const val REC_ROWS = "rec"

/** Ends the keys of Home's catalogue rows, which leave anime titles out and so aren't the other tabs' rows. */
internal const val NO_ANIME = ":noanime"

/** A row's ID in Home's order: a catalogue's own key, whichever tab the row is on. */
fun rowId(key: String): String =
    if (key.startsWith("$REC_ROWS:")) REC_ROWS
    else key.removeSuffix(NO_ANIME).removeSuffix(RowKind.CATALOG.name).removeSuffix(RowKind.TOP10.name)

/** What hiding a row saves. From Home it hides the row there only; from another tab, on every tab. */
fun hiddenKey(rowKey: String): String = if (rowKey.endsWith(NO_ANIME)) rowKey else rowId(rowKey)

/** [hiddenKey] of a catalogue's row on Home. */
fun homeHiddenKey(ref: CatalogRef): String = ref.key + RowKind.CATALOG + NO_ANIME

/** The add-on catalogues Home shows, in add-on order: no live channels, and no anime (the Anime tab has it). */
fun homeCatalogs(addons: List<Descriptor>): List<CatalogRef> {
    val (top, rest) = CatalogRules.homeRows(addons)
    return (top + rest.filter { it.catalog.type != "tv" && it.catalog.type != "channel" }).filterNot { CatalogRules.isAnimeCatalog(it) }
}

/**
 * The IDs of everything Home can show, in order: the one [saved] by Arrange Home rows, else VYRK's
 * own. [catalogs] are the add-ons' in add-on order; the [hidden] ones keep their place.
 */
fun homeRowOrder(catalogs: List<String>, hidden: Set<String>, saved: List<String>): List<String> {
    // "Because you watched" comes after the first two catalogues that show.
    val second = catalogs.filter { it !in hidden }.getOrNull(1)
    val cut = if (second == null) catalogs.size else catalogs.indexOf(second) + 1
    val all = listOf(CW_ROW, UPCOMING_ROW, Top10.MOVIES, Top10.SHOWS, Seasonal.CHRISTMAS) + catalogs.take(cut) + REC_ROWS + catalogs.drop(cut)
    return RowOrder.merge(saved, all).filter(all.toSet()::contains)
}
