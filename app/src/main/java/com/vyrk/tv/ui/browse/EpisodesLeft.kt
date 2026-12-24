package com.vyrk.tv.ui.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.vyrk.core.library.LibraryItem
import com.vyrk.tv.data.ProfileSession
import kotlinx.coroutines.delay

/** [item]'s episodes left to watch, asked for once its card has stayed on screen: -1 until known, 0 when none are left, the count can't be found or it isn't a started series. */
@Composable
fun rememberEpisodesLeft(session: ProfileSession, item: LibraryItem): Int {
    fun now(): Int = if (item.type != "series" || !item.state.anyEpisodeWatched) 0 else session.facts.left(item) ?: -1
    val left by produceState(now(), item.id, item.state.watched) {
        value = now()
        if (value < 0) { delay(250); value = session.facts.loadLeft(item) ?: 0 }
    }
    return left
}
