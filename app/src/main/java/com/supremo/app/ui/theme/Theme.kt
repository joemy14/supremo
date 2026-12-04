package com.supremo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun SupremoTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.maroon, background = p.bg, surface = p.board,
            onSurface = p.fg, onBackground = p.fg, onPrimary = Color.White
        )
    } else {
        lightColorScheme(
            primary = p.maroon, background = p.bg, surface = p.board,
            onSurface = p.fg, onBackground = p.fg, onPrimary = Color.White
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}