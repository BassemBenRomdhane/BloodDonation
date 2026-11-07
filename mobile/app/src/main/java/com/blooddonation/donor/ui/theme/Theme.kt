package com.blooddonation.donor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Colours sampled from the "Don du Sang Tunisie" logo
val Crimson = Color(0xFFCC000F)
val DarkCrimson = Color(0xFF8F010B)
val Ink = Color(0xFF1E1D1D)
val Muted = Color(0xFF6B6466)
val Blush = Color(0xFFFFF1F2)
val AppBackground = Color(0xFFFAF6F7)
val Border = Color(0xFFE6DCDE)
val ErrorBg = Color(0xFFFDE8EA)
val SuccessBg = Color(0xFFDDF1E6)
val SuccessFg = Color(0xFF1B6B43)

val BrandGradient = Brush.linearGradient(listOf(Crimson, DarkCrimson))
val AuthBackground = Brush.verticalGradient(listOf(Color.White, Blush))

private val Colors = lightColorScheme(
    primary = Crimson,
    onPrimary = Color.White,
    secondary = DarkCrimson,
    background = AppBackground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    error = Crimson,
    outline = Border,
    outlineVariant = Border,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun DonorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, shapes = AppShapes, content = content)
}
