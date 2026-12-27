package com.ankush.spotify.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ankush.spotify.R

object SpColors {
    val Black = Color(0xFF000000)       // True AMOLED base
    val Elevated = Color(0xFF121212)    // Primary surface step
    val Sheet = Color(0xFF181818)       // Bottom sheets / drawers
    val Card = Color(0xFF242424)        // Tiles / chips
    val CardActive = Color(0xFF2E2E2E)  // Pressed / selected
    val Divider = Color(0xFF2A2A2A)
    val Green = Color(0xFF1ED760)       // Authentic Spotify Green
    val GreenDeep = Color(0xFF1DB954)
    val White = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextMuted = Color(0xFF727272)
    val Error = Color(0xFFE91429)
}

val FigtreeFamily = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal),
    Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold),
    Font(R.font.figtree_700, FontWeight.Bold),
    Font(R.font.figtree_800, FontWeight.ExtraBold),
)

private val SpotifyDarkColors = darkColorScheme(
    primary = SpColors.Green,
    onPrimary = Color.Black,
    secondary = SpColors.GreenDeep,
    onSecondary = Color.Black,
    background = SpColors.Black,
    onBackground = SpColors.White,
    surface = SpColors.Elevated,
    onSurface = SpColors.White,
    surfaceVariant = SpColors.Card,
    onSurfaceVariant = SpColors.TextSecondary,
    error = SpColors.Error,
    outline = SpColors.Divider,
)

private val SpotifyTypography = Typography(
    displaySmall = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    titleSmall = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    bodyLarge = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, color = SpColors.TextSecondary),
    bodySmall = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = SpColors.TextSecondary),
    labelLarge = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp),
)

@Composable
fun SpotifyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpotifyDarkColors,
        typography = SpotifyTypography,
        content = content,
    )
}
