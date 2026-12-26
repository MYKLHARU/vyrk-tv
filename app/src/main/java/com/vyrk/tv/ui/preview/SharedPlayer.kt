package com.vyrk.tv.ui.preview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * Cinema's one YouTube player. It is a web page and slow to start, so the banner, rows, preview card
 * and full-screen trailers take turns with it instead of each building their own. Only one of them
 * is on screen at a time; the last to [lend] has it. Unused for [IDLE_MS], it is closed, so it
 * doesn't hold memory during a film. Main thread only.
 */
internal class SharedPlayer private constructor(ctx: Context, private val lifecycle: Lifecycle) {
    private val main = Handler(Looper.getMainLooper())
    private var player: YouTubePlayer? = null
    private var holder: FrameLayout? = null
    private var listener: AbstractYouTubePlayerListener? = null

    private val view: YouTubePlayerView = trailerView(ctx, lifecycle, cinema = true, object : AbstractYouTubePlayerListener() {
        override fun onReady(youTubePlayer: YouTubePlayer) {
            player = youTubePlayer
            listener?.onReady(youTubePlayer)
        }
        override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
            // Left while it was still loading: don't let it start with nobody watching.
            if (holder == null && state == PlayerConstants.PlayerState.PLAYING) youTubePlayer.pause()
            listener?.onStateChange(youTubePlayer, state)
        }
        override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
            listener?.onError(youTubePlayer, error)
        }
    })

    private val close = Runnable { if (holder == null) { forget(); releaseTrailerView(view, lifecycle) } }

    // The view releases itself with the screen; only this reference is left to drop.
    private val gone = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) forget() }

    init { lifecycle.addObserver(gone) }

    fun lend(to: FrameLayout, events: AbstractYouTubePlayerListener) {
        main.removeCallbacks(close)
        (view.parent as? ViewGroup)?.removeView(view)
        holder = to
        listener = events
        to.addView(view)
        // Next frame: whoever had it before has let go by then. Not ready yet: onReady tells them.
        player?.let { ready -> main.post { if (holder === to) events.onReady(ready) } }
    }

    fun takeBack(from: FrameLayout) {
        if (holder !== from) return
        holder = null
        listener = null
        player?.mute()
        player?.pause()
        from.removeView(view)
        idle()
    }

    private fun idle() {
        main.removeCallbacks(close)
        if (live === this) main.postDelayed(close, IDLE_MS) // Otherwise it is closed already.
    }

    private fun forget() {
        main.removeCallbacks(close)
        lifecycle.removeObserver(gone)
        if (live === this) live = null
        player = null
    }

    companion object {
        private const val IDLE_MS = 90_000L
        private var live: SharedPlayer? = null

        fun of(ctx: Context, lifecycle: Lifecycle): SharedPlayer =
            live?.takeIf { it.lifecycle === lifecycle } ?: SharedPlayer(ctx, lifecycle).also { live = it }

        /** Start the player before a trailer is asked for. */
        fun warm(ctx: Context, lifecycle: Lifecycle) {
            if (lifecycle.currentState == Lifecycle.State.DESTROYED) return
            of(ctx, lifecycle).run { if (holder == null) idle() }
        }
    }
}
