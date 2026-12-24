package com.vyrk.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Text
import com.vyrk.tv.ui.theme.Vyrk
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

/**
 * The time of day, in the device's own 12 or 24-hour format. Read again on every minute, and as soon
 * as the app is back: a wait doesn't count the time a TV spends asleep.
 */
@Composable
fun Clock(modifier: Modifier = Modifier, style: TextStyle = Vyrk.type.headlineS) {
    fun read(): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
    var time by remember { mutableStateOf(read()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { time = read(); delay(60_000 - System.currentTimeMillis() % 60_000) }
        }
    }
    Text(time, style = style, color = Vyrk.colors.text.copy(alpha = 0.9f), maxLines = 1, softWrap = false, modifier = modifier)
}
