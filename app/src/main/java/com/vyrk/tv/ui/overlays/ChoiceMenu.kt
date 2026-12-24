package com.vyrk.tv.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.vyrk.tv.ui.components.VyrkButton
import com.vyrk.tv.ui.theme.Vyrk
import com.vyrk.tv.ui.traceFocus
import com.vyrk.tv.ui.tryRequestFocus

/**
 * One value to pick from a list, in the middle of the screen, opened at the [selected] one.
 * [key] keeps the remote on its row when [values] change while open; [note] sits under the title.
 */
@Composable
fun <T> ChoiceMenu(
    title: String, values: List<Pair<T, String>>, selected: T, trace: String,
    note: String? = null, key: ((T) -> Any)? = null, onDismiss: () -> Unit, onPick: (T) -> Unit,
) {
    val c = Vyrk.colors
    OverlayWindow(onDismiss = onDismiss) {
        val first = remember { FocusRequester() }
        val start = remember { values.indexOfFirst { it.first == selected }.coerceAtLeast(0) }
        val list = rememberLazyListState(start)
        LaunchedEffect(Unit) { withFrameNanos { }; first.tryRequestFocus() }
        Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
            Column(Modifier.width(520.dp).heightIn(max = 420.dp).background(c.panel, RoundedCornerShape(22.dp)).padding(24.dp)) {
                Text(title, style = Vyrk.type.headlineS, color = c.text)
                if (note != null) Text(note, style = Vyrk.type.bodyS, color = c.textMuted)
                Spacer(Modifier.height(12.dp))
                LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(values, key = key?.let { k -> { _: Int, v: Pair<T, String> -> k(v.first) } }) { index, (value, label) ->
                        VyrkButton((if (value == selected) "✓ " else "") + label, onClick = { onPick(value) },
                            modifier = Modifier.fillMaxWidth().then(if (index == start) Modifier.focusRequester(first) else Modifier).traceFocus("$trace#$index"))
                    }
                }
            }
        }
    }
}
