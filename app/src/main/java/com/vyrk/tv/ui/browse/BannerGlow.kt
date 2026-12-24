package com.vyrk.tv.ui.browse

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.vyrk.core.art.Tint
import com.vyrk.tv.ui.LocalActivity
import com.vyrk.tv.ui.components.AmbientTint
import com.vyrk.tv.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Split the visible portion of our own banner into three colour zones. Sample 30 x 12 pixels
 * locally, once for the artwork and at most twice a second for playback. No frames are saved.
 * Older TVs or unavailable video surfaces use VYRK's decoded artwork colour.
 */
@Composable
internal fun BannerGlow(art: String?, playing: Boolean) {
    val window = LocalActivity.current.window
    var bounds by remember { mutableStateOf<Rect?>(null) }
    var samples by remember(art, playing) { mutableStateOf<List<Color?>?>(null) }
    val fallback = AmbientTint.color ?: Color.Transparent
    val reduce = LocalReduceMotion.current
    LaunchedEffect(art, bounds, playing) {
        val rect = bounds ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT < 26 || rect.isEmpty || (art == null && !playing)) return@LaunchedEffect
        delay(if (playing) 470 else if (reduce) 120 else 800)
        val tiny = Bitmap.createBitmap(30, 12, Bitmap.Config.ARGB_8888)
        val handler = Handler(Looper.getMainLooper())
        val block = IntArray(120)
        do {
            if (!window.decorView.hasWindowFocus()) return@LaunchedEffect
            val copied = suspendCancellableCoroutine { result ->
                try {
                    PixelCopy.request(window, Rect(rect), tiny, { status ->
                        if (result.isActive) result.resume(status == PixelCopy.SUCCESS)
                    }, handler)
                } catch (_: IllegalArgumentException) { result.resume(false) }
            }
            if (copied) {
                samples = List(3) { i ->
                    tiny.getPixels(block, 0, 10, i * 10, 0, 10, 12)
                    Tint.of(block)?.let { Color(it) }
                }
            }
            if (playing && !reduce) delay(650)
        } while (playing && !reduce)
    }
    val colors = List(3) { i ->
        animateColorAsState(samples?.getOrNull(i) ?: fallback, tween(if (reduce) 0 else 720), label = "banner hue")
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {
        val b = it.boundsInWindow()
        bounds = Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
    }.drawBehind {
        val w = size.width
        val h = size.height
        val spread = 72.dp.toPx()
        fun light(x: Float, y: Float, rx: Float, ry: Float, tint: Color) {
            if (tint.alpha == 0f) return
            val origin = Offset(x, y)
            scale(rx / ry, 1f, origin) {
                drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = tint.alpha * .54f),
                    tint.copy(alpha = tint.alpha * .19f), Color.Transparent), origin, ry), ry, origin)
            }
        }
        colors.forEachIndexed { i, value ->
            val x = w * (0.09f + 0.41f * i)
            light(x, 0f, w * .37f, spread, value.value)
            light(x, h, w * .37f, spread, value.value)
        }
        light(0f, h/2, spread, h * .75f, colors.first().value)
        light(w, h/2, spread, h * .75f, colors.last().value)
    })
}
