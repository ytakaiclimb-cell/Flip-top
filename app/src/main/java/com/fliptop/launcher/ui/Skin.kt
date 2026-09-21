package com.fliptop.launcher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle

/** One palette for all three postures, tuned for an AMOLED panel. */
object Skin {
    val ink = Color(0xFF06070A)
    val panel = Color(0xFF12151B)
    val panelHigh = Color(0xFF1B202A)
    val line = Color(0xFF272C36)
    val text = Color(0xFFECEFF4)
    val dim = Color(0xFF8A94A6)
    val faint = Color(0xFF4A5261)
    val amber = Color(0xFFFFB454)
    val amberSoft = Color(0x33FFB454)
    val danger = Color(0xFFE2584D)

    val mono = FontFamily.Monospace

    val gutter = 18.dp
    val tileRadius = 0.26f

    fun caption(color: Color = dim) = TextStyle(
        color = color,
        fontFamily = mono,
        fontSize = 11.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium,
    )

    fun label(color: Color = text, size: Int = 11) = TextStyle(
        color = color,
        fontSize = size.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    )

    fun clock(size: Int) = TextStyle(
        color = text,
        fontFamily = mono,
        fontSize = size.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-2).sp,
    )
}
