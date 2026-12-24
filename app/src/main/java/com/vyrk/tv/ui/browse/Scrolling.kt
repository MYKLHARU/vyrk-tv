package com.vyrk.tv.ui.browse

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import com.vyrk.tv.ui.theme.LocalReduceMotion
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Scrolls only when the focused item would leave a comfort zone (12% leading, 10% trailing),
 * instead of the default 30% pivot. Used as is by horizontal rows.
 */
@OptIn(ExperimentalFoundationApi::class)
object ComfortZoneSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val lead = containerSize * 0.12f
        val trail = containerSize * 0.90f
        val end = offset + size
        return when {
            size > trail - lead -> offset - lead
            offset < lead -> offset - lead
            end > trail -> end - trail
            else -> 0f
        }
    }
}

/**
 * Flags read by [PageSpec] during a focus change. They are atomics, not snapshot state,
 * because the spec runs before recomposition.
 */
class PageFocusFlags {
    val heroFocused = AtomicBoolean(false)
    val top10CardFocused = AtomicBoolean(false)
    /** The Anime tab's Anime Kitsu card: like the Top 10 card, it keeps the page at the top. */
    val topItemFocused = AtomicBoolean(false)
    /** The Anime Kitsu card's button had focus last: when the card goes (Anime Kitsu added), focus moves to AniList's rows. */
    val offerFocused = AtomicBoolean(false)
    /** Distance from the list's top to where the focused poster's top should sit. */
    val posterTarget = AtomicReference(0f)
}

/**
 * Page scrolling: the hero, the Top 10 card and the Anime Kitsu card keep the page at the top (the
 * caller scrolls to item 0); otherwise the focused row sits just below the title header.
 */
@OptIn(ExperimentalFoundationApi::class)
class PageSpec(private val flags: PageFocusFlags) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        if (flags.heroFocused.get()) return 0f
        if (flags.top10CardFocused.get() || flags.topItemFocused.get()) {
            // Stay at the top while the focused button fits on screen.
            return if (offset + size <= containerSize) 0f else offset + size - containerSize
        }
        val target = flags.posterTarget.get()
        return offset - target
    }
}

internal const val ROW_CHANGE_MS = 165

/** The gap below the previous row closes as the new card expands. Measure the
 * remaining distance in the viewport each frame so that change is counted once. */
@OptIn(ExperimentalFoundationApi::class)
internal class CinemaScrollSpec(
    private val base: BringIntoViewSpec,
    private val list: LazyListState,
    reduceMotion: Boolean,
) : BringIntoViewSpec {
    val motion: FiniteAnimationSpec<Float> = if (reduceMotion) snap() else tween(ROW_CHANGE_MS)
    var viewport: LayoutCoordinates? = null
    private var moving = false

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        if (moving) 0f else base.calculateScrollDistance(offset, size, containerSize)

    suspend fun reveal(card: LayoutCoordinates) {
        val view = viewport ?: return
        fun distance(): Float = base.calculateScrollDistance(
            view.localPositionOf(card, Offset.Zero).y, card.size.height.toFloat(), view.size.height.toFloat()
        )
        list.scroll {
            // A fast reversal or a tab switch can detach either node while we
            // wait for the previous scroll to yield.
            if (!view.isAttached || !card.isAttached) return@scroll
            val start = distance()
            if (kotlin.math.abs(start) < 1f) return@scroll
            moving = true
            try {
                animate(0f, 1f, animationSpec = motion) { progress, _ ->
                    if (view.isAttached && card.isAttached) {
                        scrollBy(cinemaScrollStep(start, distance(), progress))
                    }
                }
                // A disabled system animation can put the entire outgoing
                // caption change in the final layout pass. Check the placed
                // position once that frame has completed.
                withFrameNanos { }
                if (view.isAttached && card.isAttached) {
                    val correction = distance()
                    if (kotlin.math.abs(correction) >= 1f) scrollBy(correction)
                }
            } finally {
                moving = false
            }
        }
    }
}

internal fun cinemaScrollStep(start: Float, remaining: Float, progress: Float) =
    remaining - start * (1f - progress)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberCinemaScrollSpec(base: BringIntoViewSpec, list: LazyListState): CinemaScrollSpec {
    val reduceMotion = LocalReduceMotion.current
    return remember(base, list, reduceMotion) { CinemaScrollSpec(base, list, reduceMotion) }
}
