package com.minimal.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Dim = Color(0xFF8A8A8A)
val Line = Color(0xFF2A2A2A)

@Composable
fun MinimalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            secondary = Color.White,
            onSecondary = Color.Black,
            background = Color.Black,
            onBackground = Color.White,
            surface = Color(0xFF111111),
            onSurface = Color.White,
            surfaceVariant = Line,
            onSurfaceVariant = Dim,
            outline = Line,
        ),
        content = content,
    )
}
