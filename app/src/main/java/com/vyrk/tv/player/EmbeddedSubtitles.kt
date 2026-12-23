package com.vyrk.tv.player

import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.toArgb
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ForwardingRenderer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.ui.SubtitleView
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * How subtitles inside the video file are drawn, from the same settings as add-on subtitles.
 * [textArgb] is null for white, the default: the file's own colours stay, and uncoloured text is white.
 */
data class SubtitleLook(val textArgb: Int? = null, val backgroundArgb: Int = DEFAULT_BACKGROUND, val scale: Float = 1f) {
    /** The colour or background was changed in Settings, so it wins over the file's own styling. */
    val overridesFile: Boolean get() = textArgb != null || backgroundArgb != DEFAULT_BACKGROUND

    companion object {
        /** Black at 30 %: "Shadow" in Settings, as [subtitleStyleOf] draws it. */
        const val DEFAULT_BACKGROUND = 0x4D000000
    }
}

fun subtitleLookOf(color: String?, background: String?, size: Int?): SubtitleLook {
    val (fg, bg, scale) = subtitleStyleOf(color, background, size)
    val text = fg.toArgb()
    return SubtitleLook(text.takeIf { it != android.graphics.Color.WHITE }, bg.toArgb(), scale)
}

/** ExoPlayer's embedded text: its size when the file gives none ([styled] scales the sizes a file does give). */
@OptIn(UnstableApi::class)
internal fun SubtitleView.applySize(look: SubtitleLook) {
    // At 100 % the view keeps following Android's own caption size, as it always has.
    if (look.scale != 1f) setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * look.scale)
}

/** Passes ExoPlayer's cues on in the user's colour, background and size. */
@OptIn(UnstableApi::class)
internal class StyledTextOutput(private val out: TextOutput, private val look: SubtitleLook) : TextOutput {
    override fun onCues(cueGroup: CueGroup) = out.onCues(CueGroup(cueGroup.cues.map { it.styled(look) }, cueGroup.presentationTimeUs))
}

/** Picture subtitles (PGS, VobSub) and signs placed over the picture are left as the file has them. */
@OptIn(UnstableApi::class)
internal fun Cue.styled(look: SubtitleLook): Cue {
    val source = text ?: return this
    if (isPlacedSign(position, line, lineType)) return this
    val styled = SpannableString(source)
    if (look.textArgb != null) {
        styled.getSpans(0, styled.length, ForegroundColorSpan::class.java).forEach(styled::removeSpan)
        styled.setSpan(ForegroundColorSpan(look.textArgb), 0, styled.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    styled.getSpans(0, styled.length, BackgroundColorSpan::class.java).forEach(styled::removeSpan)
    // The box is the cue's window, not a BackgroundColorSpan: a span is drawn with the text's paint,
    // whose drop shadow fell on the box too and turned 30 % black into nearly solid black.
    val b = buildUpon().setText(styled).setWindowColor(look.backgroundArgb)
    // The window is as wide as the cue: one allowed the whole width (WebVTT's default) shrinks to its text.
    if (size == 1f) b.setSize(Cue.DIMEN_UNSET)
    if (textSize != Cue.DIMEN_UNSET) b.setTextSize(textSize * look.scale, textSizeType)
    return b.build()
}

/**
 * Anime files place translated signs anywhere on the picture. Ordinary lines sit at a standard
 * margin or the middle on at least one axis (Media3's SubRip and SSA parsers use only these
 * fractions), or have no position at all.
 */
@OptIn(UnstableApi::class)
internal fun isPlacedSign(position: Float, line: Float, lineType: Int): Boolean =
    position != Cue.DIMEN_UNSET && line != Cue.DIMEN_UNSET && lineType == Cue.LINE_TYPE_FRACTION &&
        STANDARD_PLACES.none { abs(it - position) < 0.001f } && STANDARD_PLACES.none { abs(it - line) < 0.001f }

private val STANDARD_PLACES = floatArrayOf(0.05f, 0.08f, 0.5f, 0.92f, 0.95f)

/**
 * The subtitle delay for subtitles inside the file: the text renderer is told an earlier time, so
 * its lines come [delayUs] later (sooner when negative). Changes apply at once. The text renderer
 * is final, so this wraps it. ExoPlayer then can't tell it where the stream ends, and a delayed one
 * would hold up the end of the video; having read all its lines counts as ended instead.
 */
@OptIn(UnstableApi::class)
internal class DelayedTextRenderer(renderer: Renderer, private val delayUs: AtomicLong) : ForwardingRenderer(renderer) {
    override fun render(positionUs: Long, elapsedRealtimeUs: Long) = super.render(positionUs - delayUs.get(), elapsedRealtimeUs)
    override fun isEnded(): Boolean = super.isEnded() || hasReadStreamToEnd()
}

/** The look as mpv's options (colours are #AARRGGBB). mpv draws embedded subtitles itself. */
internal fun mpvSubtitleOptions(look: SubtitleLook): Map<String, String> = buildMap {
    put("sub-scale", String.format(Locale.US, "%.2f", look.scale))
    // "scale" resizes styled (ASS) subtitles but keeps their colours; "force" puts these on them too.
    put("sub-ass-override", if (look.overridesFile) "force" else "scale")
    look.textArgb?.let { put("sub-color", mpvColor(it)) }
    if (look.backgroundArgb ushr 24 != 0) {
        put("sub-border-style", "background-box")
        put("sub-back-color", mpvColor(look.backgroundArgb))
    }
}

/** mpv's sub-delay, in seconds: positive shows subtitles later, as VYRK's delay does. */
internal fun mpvDelay(delayMs: Long): String = String.format(Locale.US, "%.3f", delayMs / 1000.0)

private fun mpvColor(argb: Int) = String.format(Locale.US, "#%08X", argb)
