package com.vyrk.tv.ui.preview

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import kotlinx.coroutines.delay

/** Trailer playback state for callers that show artwork until the video actually plays. */
enum class TrailerState { LOADING, PLAYING, REFUSED, NONE }

/** Set gain before unmuting or loading. Never change the TV's media volume. */
internal fun YouTubePlayer.trailerAudio(muted: Boolean, cinema: Boolean) {
    if (muted) mute()
    if (cinema) setVolume(CINEMA_VOLUME_PERCENT)
    if (!muted) unMute()
}

private fun Modifier.trailerFrame(cinema: Boolean) = if (cinema) scale(CINEMA_ZOOM) else this

// Mobile YouTube can briefly draw a central pause symbol even with controls=0.
// Start the clock on PLAYING, not on creation of the web view. Leaving the
// title cancels the reveal before either the video or its sound is presented.
internal const val EMBED_STARTUP_MS = 4_000L

@Composable
private fun presentTrailer(playing: String?, cinema: Boolean, replayFromStart: YouTubePlayer? = null): Boolean {
    if (!cinema) return playing != null
    var ready by remember(playing) { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (playing != null) {
            delay(EMBED_STARTUP_MS)
            // Keep the opening of a featured or explicitly selected trailer.
            // The player has already buffered those frames during startup.
            replayFromStart?.seekTo(0f)
            ready = true
        }
    }
    return ready
}

/**
 * Official YouTube IFrame player (android-youtube-player). It never takes focus; the caller
 * owns all keys. Reports [TrailerState.REFUSED] when embedding is blocked so the caller can
 * offer "Open in YouTube".
 */
@Composable
fun YouTubeTrailer(videoId: String, muted: Boolean, modifier: Modifier = Modifier, cinema: Boolean = false,
                   onEnd: () -> Unit = {}, onState: (TrailerState) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var player by remember { mutableStateOf<YouTubePlayer?>(null) }
    val quiet by androidx.compose.runtime.rememberUpdatedState(muted)
    val report by androidx.compose.runtime.rememberUpdatedState(onState)
    val finished by androidx.compose.runtime.rememberUpdatedState(onEnd)
    val alive = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    var playing by remember { mutableStateOf(false) }
    val visible = presentTrailer(videoId.takeIf { playing }, cinema, player)
    AndroidView(
        modifier = modifier.trailerFrame(cinema).then(if (cinema && !visible) Modifier.alpha(0f) else Modifier),
        factory = { ctx ->
            trailerView(ctx, lifecycle, cinema, object : AbstractYouTubePlayerListener() {
                override fun onReady(youTubePlayer: YouTubePlayer) {
                    if (!alive.get()) return
                    player = youTubePlayer
                    youTubePlayer.trailerAudio(muted = cinema || quiet, cinema = cinema)
                    youTubePlayer.loadVideo(videoId, 0f)
                }
                override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                    if (!alive.get()) return
                    if (state == PlayerConstants.PlayerState.PLAYING) playing = true
                    if (state == PlayerConstants.PlayerState.ENDED) {
                        playing = false
                        if (cinema) report(TrailerState.NONE)
                        finished()
                    }
                }
                override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                    if (alive.get()) {
                        playing = false
                        report(TrailerState.REFUSED)
                    }
                }
            })
        },
        onRelease = { releaseTrailerView(it, lifecycle) },
    )
    LaunchedEffect(player, muted, cinema, visible) { player?.trailerAudio(muted || (cinema && !visible), cinema) }
    LaunchedEffect(visible) { if (visible && alive.get()) report(TrailerState.PLAYING) }
    DisposableEffect(Unit) { onDispose { alive.set(false); player?.mute(); player?.pause() } }
}

/**
 * A YouTube player view without controls that never takes focus. It follows [lifecycle] (pauses
 * in the background) until [releaseTrailerView].
 */
private fun trailerView(ctx: Context, lifecycle: Lifecycle, cinema: Boolean, listener: AbstractYouTubePlayerListener): YouTubePlayerView =
    YouTubePlayerView(ctx).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        isFocusable = false
        isFocusableInTouchMode = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        enableAutomaticInitialization = false
        lifecycle.addObserver(this)
        val options = IFramePlayerOptions.Builder(ctx).controls(0).rel(0).ivLoadPolicy(3).ccLoadPolicy(0)
        if (cinema) options.fullscreen(0).mute(1)
        initialize(listener, true, options.build())
    }

/** Stops observing the screen's lifecycle too: otherwise it keeps every released player (a web page) alive. */
private fun releaseTrailerView(view: YouTubePlayerView, lifecycle: Lifecycle) {
    lifecycle.removeObserver(view)
    view.release()
}

fun openInYouTube(ctx: android.content.Context, videoId: String) {
    val app = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$videoId"))
    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
    runCatching { ctx.startActivity(app) }.onFailure { runCatching { ctx.startActivity(web) } }
}

/** How long focus rests on a title before its trailer starts in the header. */
private const val HEADER_TRAILER_REST_MS = 2_000L

/**
 * Muted trailer on the right of the title header once focus has rested on a title for 2 s.
 * One player serves every title while the header is up (a YouTube player is a web page, far too
 * heavy to start afresh for each title passed); it's paused and hidden while focus moves on.
 * The header artwork stays visible until the trailer actually plays.
 */
@Composable
fun HeaderTrailer(meta: MetaPreview, full: MetaItem?, sound: Boolean, modifier: Modifier = Modifier, cinema: Boolean = false) {
    val yt = full?.youtubeTrailerId ?: meta.trailerStreams.firstNotNullOfOrNull { it.ytId }
    var armed by remember(meta.id) { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<String?>(null) }
    var refused by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(meta.id, yt) { armed = false; if (yt != null) { delay(HEADER_TRAILER_REST_MS); armed = true; started = true } }
    if (!started) return
    val want = yt?.takeIf { armed && it !in refused }
    val visible = presentTrailer(want?.takeIf { playing == it }, cinema)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
        Box(modifier.alpha(if (visible) 1f else 0f).size(352.dp, 198.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Color.Black)) {
            SharedYouTubeTrailer(want, muted = !sound || (cinema && !visible), modifier = Modifier.fillMaxSize(), cinema = cinema, onPlaying = { playing = it }, onRefused = { refused = refused + it })
        }
    }
}

/**
 * One YouTube player kept for a run of titles: [videoId] loads in place (null pauses it), so moving
 * between titles doesn't build and tear down a web page each time.
 */
@Composable
private fun SharedYouTubeTrailer(videoId: String?, muted: Boolean, modifier: Modifier, cinema: Boolean, onPlaying: (String?) -> Unit, onRefused: (String) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var player by remember { mutableStateOf<YouTubePlayer?>(null) }
    val current by androidx.compose.runtime.rememberUpdatedState(videoId)
    val playingNow by androidx.compose.runtime.rememberUpdatedState(onPlaying)
    val refusedNow by androidx.compose.runtime.rememberUpdatedState(onRefused)
    AndroidView(
        modifier = modifier.trailerFrame(cinema),
        factory = { ctx ->
            trailerView(ctx, lifecycle, cinema, object : AbstractYouTubePlayerListener() {
                override fun onReady(youTubePlayer: YouTubePlayer) { player = youTubePlayer }
                override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                    if (state == PlayerConstants.PlayerState.PLAYING) playingNow(current)
                    if (cinema && state == PlayerConstants.PlayerState.ENDED) playingNow(null)
                }
                override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                    current?.let(refusedNow)
                }
            })
        },
        onRelease = { releaseTrailerView(it, lifecycle) },
    )
    LaunchedEffect(player, muted, cinema) { player?.trailerAudio(muted, cinema) }
    LaunchedEffect(player, videoId) {
        val p = player ?: return@LaunchedEffect
        playingNow(null)
        if (videoId == null) p.pause() else {
            p.trailerAudio(muted, cinema)
            p.loadVideo(videoId, 0f)
        }
    }
    DisposableEffect(Unit) { onDispose { player?.pause() } }
}
