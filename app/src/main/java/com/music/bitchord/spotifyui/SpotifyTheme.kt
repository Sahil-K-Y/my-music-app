package com.music.bitchord.spotifyui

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
import com.music.bitchord.R

/** Authentic Spotify Android AMOLED palette — pure #000000 black for AMOLED displays. */
object SpColors {
    val Background = Color(0xFF000000)      // Pure AMOLED black
    val Surface = Color(0xFF121212)         // Elevated sheet / drawer base
    val Sheet = Color(0xFF1F1F1F)           // Bottom sheets & modals
    val Card = Color(0xFF282828)            // Quick-pick shortcut cards (Spotify exact)
    val CardActive = Color(0xFF333333)      // Pressed / active card
    val Chip = Color(0xFF2A2A2A)            // Unselected filter pills
    val Divider = Color(0xFF282828)         // Hairline dividers
    val Green = Color(0xFF1ED760)           // Signature Spotify Green
    val GreenDark = Color(0xFF1DB954)       // Pressed green
    val White = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextTertiary = Color(0xFF727272)
    val AvatarDefault = Color(0xFFE8622C)   // Spotify orange profile avatar default
    val Danger = Color(0xFFE91429)
    val LikedStart = Color(0xFF450AF5)      // Liked Songs purple
    val LikedEnd = Color(0xFF8E8EE5)        // Liked Songs soft lavender
    val LikedMint = Color(0xFFC4EFD9)       // Liked Songs bottom-right glow
    val DownloadGreen = Color(0xFF1ED760)
}

/** Genuine Spotify Mix UI font family for body, rows, pills, and navigation. */
val SpotifyMixFamily = FontFamily(
    Font(R.font.spotify_mix_ui_regular, FontWeight.Normal),
    Font(R.font.spotify_mix_ui_regular, FontWeight.Medium),
    Font(R.font.spotify_mix_ui_bold, FontWeight.SemiBold),
    Font(R.font.spotify_mix_ui_bold, FontWeight.Bold),
    Font(R.font.spotify_mix_ui_title_extrabold, FontWeight.ExtraBold),
)

/** Genuine Spotify Mix UI Title font family for bold headings, cards, and player titles. */
val SpotifyMixTitleFamily = FontFamily(
    Font(R.font.spotify_mix_ui_title_bold, FontWeight.Bold),
    Font(R.font.spotify_mix_ui_title_extrabold, FontWeight.ExtraBold),
    Font(R.font.spotify_mix_ui_title_extrabold, FontWeight.Black),
)

/** Alias kept so all screen references seamlessly render in genuine Spotify Mix UI. */
val FigtreeFamily = SpotifyMixFamily

private val SpotifyColorScheme = darkColorScheme(
    primary = SpColors.Green,
    onPrimary = SpColors.Background,
    secondary = SpColors.Green,
    onSecondary = SpColors.Background,
    background = SpColors.Background,
    onBackground = SpColors.White,
    surface = SpColors.Surface,
    onSurface = SpColors.White,
    surfaceVariant = SpColors.Card,
    onSurfaceVariant = SpColors.TextSecondary,
    outline = SpColors.TextTertiary,
    outlineVariant = SpColors.Divider,
    error = SpColors.Danger,
    onError = SpColors.White,
)

private val SpotifyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpotifyMixTitleFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.0).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = SpotifyMixTitleFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SpotifyMixTitleFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SpotifyMixTitleFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = SpColors.TextSecondary,
    ),
    bodySmall = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = SpColors.TextSecondary,
    ),
    labelLarge = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SpotifyMixFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun SpotifyAmoledTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpotifyColorScheme,
        typography = SpotifyTypography,
        content = content,
    )
}
