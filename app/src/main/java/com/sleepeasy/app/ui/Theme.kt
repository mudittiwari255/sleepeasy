package com.sleepeasy.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Warm night palette. Amber + warm greys on near-black: readable in a dark
 * room, very little blue light.
 */
object C {
    val Bg = Color(0xFF0B0908)
    val Surface = Color(0xFF16110F)
    val SurfaceHi = Color(0xFF211915)
    val Line = Color(0xFF2E241F)
    val Amber = Color(0xFFE9A65D)
    val AmberDeep = Color(0xFFB9783A)
    val AmberGlow = Color(0xFF3B2A1A)
    val Text = Color(0xFFEDE0D2)
    val TextDim = Color(0xFFAE9886)
    val TextFaint = Color(0xFF6F5F53)
    val Stop = Color(0xFFDB7B62)
}

private val scheme = darkColorScheme(
    primary = C.Amber,
    onPrimary = C.Bg,
    primaryContainer = C.AmberGlow,
    onPrimaryContainer = C.Amber,
    secondary = C.AmberDeep,
    onSecondary = C.Bg,
    secondaryContainer = C.AmberGlow,
    onSecondaryContainer = C.Amber,
    tertiary = C.AmberDeep,
    background = C.Bg,
    onBackground = C.Text,
    surface = C.Bg,
    onSurface = C.Text,
    surfaceVariant = C.Surface,
    onSurfaceVariant = C.TextDim,
    surfaceContainer = C.Surface,
    surfaceContainerLow = C.Surface,
    surfaceContainerLowest = C.Bg,
    surfaceContainerHigh = C.SurfaceHi,
    surfaceContainerHighest = C.SurfaceHi,
    surfaceBright = C.SurfaceHi,
    outline = C.Line,
    outlineVariant = C.Line,
    error = C.Stop,
)

private val Serif = FontFamily.Serif

private val type = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 40.sp, color = C.Text),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 23.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.6.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
)

@Composable
fun SleepTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
