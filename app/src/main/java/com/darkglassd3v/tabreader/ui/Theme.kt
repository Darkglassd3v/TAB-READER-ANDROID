package com.darkglassd3v.tabreader.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Ambra su nero: si legge bene con le luci del palco e non abbaglia chi è in sala. */
val Amber = Color(0xFFFFC107)

private val colors = darkColorScheme(
    primary = Amber,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFBDBDBD),
)

@Composable
fun TabReaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
