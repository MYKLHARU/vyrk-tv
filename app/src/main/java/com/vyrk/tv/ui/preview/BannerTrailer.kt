package com.vyrk.tv.ui.preview

import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.vyrk.core.catalog.BannerSource
import com.vyrk.tv.ui.theme.motionSpec
import kotlinx.coroutines.delay

internal const val CINEMA_VOLUME_PERCENT = 50
internal const val CINEMA_ZOOM = 1.08f

/** A new instance belongs to one visible feature only. Never carry audio into another title. */
class BannerPlayback(sources: List<BannerSource>) {
    private var remaining by mutableStateOf(sources)
    val source get() = remaining.firstOrNull()
    var playing by mutableStateOf(false)
    fun stop(source: BannerSource, failed: Boolean) {
        if (this.source != source) return
        playing = false
        remaining = if (failed) remaining.drop(1) else emptyList()
    }
}

/** Keep the still under the video until its first frame. Failed embeds fall back to the next source. */
@Composable
fun BannerTrailer(playback: BannerPlayback) {
    val source = playback.source ?: return
    var ready by remember(playback) { mutableStateOf(false) }
    LaunchedEffect(playback) { delay(1_600); ready = true }
    if (!ready) return
    key(playback, source) {
        var ratio by remember { mutableFloatStateOf(16f / 9f) }
        val alpha by animateFloatAsState(if (playback.playing) 1f else 0f, motionSpec(430), label = "trailer reveal")
        LaunchedEffect(playback.playing) {
            if (!playback.playing) {
                delay(13_000L + if (source.youtube) EMBED_STARTUP_MS else 0L)
                playback.stop(source, failed = true)
            }
        }
        fun started() { if (source == playback.source) playback.playing = true }
        fun stopped(failed: Boolean) = playback.stop(source, failed)
        BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().graphicsLayer { this.alpha = alpha },
            contentAlignment = Alignment.Center) {
            // Preserve aspect ratio and crop the excess at the rounded banner edges.
            val w = maxOf(maxWidth, maxHeight * ratio)
            Box(Modifier.requiredSize(w, w / ratio)) {
                if (source.youtube) {
                    YouTubeTrailer(source.value, muted = false, modifier = Modifier.fillMaxSize(), cinema = true, onEnd = { stopped(false) }) {
                        when (it) {
                            TrailerState.PLAYING -> started()
                            TrailerState.REFUSED -> stopped(true)
                            else -> Unit
                        }
                    }
                } else {
                    FileTrailer(source.value, { ratio = it }, ::started, ::stopped)
                }
            }
        }
    }
}

/** TextureView keeps the parent crop, corner radius, fade and foreground Compose controls. */
@Composable
private fun FileTrailer(url: String, onRatio: (Float) -> Unit, onFrame: () -> Unit, onStop: (Boolean) -> Unit) {
    val context = LocalContext.current
    val player = remember(url) { ExoPlayer.Builder(context.applicationContext).build() }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val r = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                    if (r.isFinite() && r in 0.25f..6f) onRatio(r)
                }
            }
            override fun onRenderedFirstFrame() = onFrame()
            override fun onPlayerError(error: PlaybackException) = onStop(true)
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onStop(false)
            }
        }
        player.volume = CINEMA_VOLUME_PERCENT / 100f
        player.addListener(listener)
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.playWhenReady = true
        onDispose {
            player.removeListener(listener)
            player.volume = 0f
            player.release()
        }
    }
    AndroidView(
        factory = { ctx -> TextureView(ctx).apply {
            isFocusable = false
            isClickable = false
            player.setVideoTextureView(this)
        } },
        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = CINEMA_ZOOM; scaleY = CINEMA_ZOOM },
    )
}
