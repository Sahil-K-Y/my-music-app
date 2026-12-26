package com.ankush.spotify.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.ankush.spotify.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

val FigtreeFamily = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal),
    Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold),
    Font(R.font.figtree_700, FontWeight.Bold),
    Font(R.font.figtree_800, FontWeight.ExtraBold),
)

object SpotifyTokens {
    // True AMOLED pure black base with authentic Spotify charcoal surface steps
    val Bg = Color(0xFF000000)
    val Elevated = Color(0xFF121212)
    val Sheet = Color(0xFF181818)
    val Card = Color(0xFF242424)
    val CardActive = Color(0xFF2E2E2E)
    val Green = Color(0xFF1ED760)
    val GreenDeep = Color(0xFF1DB954)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFFB3B3B3)
    val TextMuted = Color(0xFF7F7F7F)
    val Divider = Color.White.copy(alpha = 0.08f)
    val Error = Color(0xFFF3727F)
    val Gutter = 16.dp

    val ArtShape = RoundedCornerShape(4.dp)
    val CardShape = RoundedCornerShape(6.dp)
    val LyricsCardShape = RoundedCornerShape(12.dp)
    val SheetShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    val PillShape = RoundedCornerShape(999.dp)

    val LikedGradient = Brush.linearGradient(
        listOf(Color(0xFF450AF5), Color(0xFF8E8EE5), Color(0xFFC4EFD9)),
    )
    val DownloadsGradient = Brush.linearGradient(
        listOf(Color(0xFF045143), Color(0xFF009D74)),
    )
    val LocalGradient = Brush.linearGradient(
        listOf(Color(0xFF943615), Color(0xFFF89B3E)),
    )
    val HistoryGradient = Brush.linearGradient(
        listOf(Color(0xFF2E3757), Color(0xFF7464AC)),
    )
}

private val SpotifyColorScheme = darkColorScheme(
    primary = SpotifyTokens.Green,
    onPrimary = Color.Black,
    secondary = SpotifyTokens.GreenDeep,
    onSecondary = Color.Black,
    background = SpotifyTokens.Bg,
    onBackground = SpotifyTokens.TextPrimary,
    surface = SpotifyTokens.Elevated,
    onSurface = SpotifyTokens.TextPrimary,
    surfaceVariant = SpotifyTokens.Card,
    onSurfaceVariant = SpotifyTokens.TextSecondary,
    error = SpotifyTokens.Error,
)

private val SpotifyTypography = Typography(
    displaySmall = TextStyle(fontFamily = FigtreeFamily, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = FigtreeFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FigtreeFamily, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = FigtreeFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontFamily = FigtreeFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = FigtreeFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontFamily = FigtreeFamily, fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = FigtreeFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontFamily = FigtreeFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontFamily = FigtreeFamily, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = FigtreeFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun SpotifyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpotifyColorScheme,
        typography = SpotifyTypography,
        content = content,
    )
}

private val colorCache = ConcurrentHashMap<String, Color>()

@Composable
fun rememberDominantColor(
    imageUrl: String?,
    fallback: Color = Color(0xFF1F3B2B),
): Color {
    val context = LocalContext.current
    var color by remember(imageUrl, fallback) {
        mutableStateOf(imageUrl?.let { colorCache[it] } ?: fallback)
    }
    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            color = fallback
            return@LaunchedEffect
        }
        colorCache[imageUrl]?.let {
            color = it
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val req = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req) as? SuccessResult ?: return@runCatching null
                sampleRichColor(res.image.toBitmap())
            }.getOrNull()
        }
        if (extracted != null) {
            colorCache[imageUrl] = extracted
            color = extracted
        }
    }
    return color
}

private fun sampleRichColor(bitmap: Bitmap): Color {
    val scaled = Bitmap.createScaledBitmap(bitmap, 12, 12, true)
    var rSum = 0.0
    var gSum = 0.0
    var bSum = 0.0
    var wSum = 0.0
    for (x in 0 until 12) {
        for (y in 0 until 12) {
            val px = scaled.getPixel(x, y)
            val r = ((px shr 16) and 0xFF) / 255.0
            val g = ((px shr 8) and 0xFF) / 255.0
            val b = (px and 0xFF) / 255.0
            val hi = max(r, max(g, b))
            val lo = min(r, min(g, b))
            val sat = if (hi > 0.0) (hi - lo) / hi else 0.0
            val lum = 0.299 * r + 0.587 * g + 0.114 * b
            val midBoost = if (lum in 0.14..0.84) 1.4 else 0.45
            val w = (0.18 + sat * 3.0) * midBoost
            rSum += r * w
            gSum += g * w
            bSum += b * w
            wSum += w
        }
    }
    if (wSum <= 0.0) return Color(0xFF282828)
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        ((rSum / wSum) * 255).toInt().coerceIn(0, 255),
        ((gSum / wSum) * 255).toInt().coerceIn(0, 255),
        ((bSum / wSum) * 255).toInt().coerceIn(0, 255),
        hsv,
    )
    hsv[1] = hsv[1].coerceIn(0.36f, 0.84f)
    hsv[2] = hsv[2].coerceIn(0.40f, 0.68f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun vibrantLyricsTint(base: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (base.red * 255).toInt().coerceIn(0, 255),
        (base.green * 255).toInt().coerceIn(0, 255),
        (base.blue * 255).toInt().coerceIn(0, 255),
        hsv,
    )
    hsv[1] = (hsv[1] * 1.08f).coerceIn(0.48f, 0.82f)
    hsv[2] = (hsv[2] * 1.15f).coerceIn(0.52f, 0.72f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
