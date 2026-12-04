package com.supremo.app.ui.theme

import androidx.compose.ui.graphics.Color

data class Palette(
    val bg: Color,
    val fg: Color,
    val maroon: Color,
    val board: Color,
    val line: Color,
    val setup: Color,
    val sel: Color,
    val enemy: Color,
    val note: Color,
    val chip: Color
)

val LightPalette = Palette(
    bg = Color(0xFFFBF6F6),
    fg = Color(0xFF3A2F31),
    maroon = Color(0xFF7A1F2B),
    board = Color.White,
    line = Color(0xFFD9C4C6),
    setup = Color(0xFFFBF6F6),
    sel = Color(0xFFF3DADD),
    enemy = Color(0xFF3A2F31),
    note = Color(0xFFF3DADD),
    chip = Color(0xFFF3DADD)
)

val DarkPalette = Palette(
    bg = Color(0xFF1E1719),
    fg = Color(0xFFF3DADD),
    maroon = Color(0xFFC2505F),
    board = Color(0xFF2B2225),
    line = Color(0xFF4A3A3E),
    setup = Color(0xFF261C1F),
    sel = Color(0xFF5A2A33),
    enemy = Color(0xFF15100F),
    note = Color(0xFF3A2D31),
    chip = Color(0xFF3A2D31)
)