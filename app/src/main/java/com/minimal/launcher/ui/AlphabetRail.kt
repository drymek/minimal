package com.minimal.launcher.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.sp

/** Press or drag along the rail; [onLetter] gets the letter under the finger, then null on release. */
@Composable
fun AlphabetRail(letters: List<Char>, active: Char?, onLetter: (Char?) -> Unit, modifier: Modifier = Modifier) {
    if (letters.isEmpty()) return
    var height by remember { mutableIntStateOf(1) }
    fun letterAt(y: Float) = letters[(y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)]

    Column(
        modifier
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onLetter(letterAt(down.position.y))
                    while (true) {
                        val change = awaitPointerEvent().changes.first()
                        if (!change.pressed) break
                        change.consume()
                        onLetter(letterAt(change.position.y))
                    }
                    onLetter(null)
                }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { c ->
            Text(c.toString(), fontSize = 11.sp, color = if (c == active) Color.White else Dim)
        }
    }
}
