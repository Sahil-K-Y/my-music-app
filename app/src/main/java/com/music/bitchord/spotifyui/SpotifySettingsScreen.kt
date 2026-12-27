package com.music.bitchord.spotifyui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.BuildConfig
import com.music.bitchord.auth.clearSpotifyWebSession
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.DownloadQuality
import com.music.bitchord.playback.smart.AutomixModels

/** Authentic Spotify Android AMOLED Settings screen — ZERO BitChord links, branding, or updater. */
@Composable
fun SpotifySettingsScreen(
    account: Account?,
    signedIn: Boolean,
    downloadedCount: Int,
    onBack: () -> Unit,
    onSignInYouTube: () -> Unit,
    onSignOutYouTube: () -> Unit,
    onConnectSpotify: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val autoplay by AppSettings.autoplay.collectAsStateWithLifecycle()
    val loudnessNorm by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val karaoke by AppSettings.karaokeFeature.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val highPerf by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val automixState by AutomixModels.state.collectAsStateWithLifecycle()

    var showSpdcDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpColors.White)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Settings",
                color = SpColors.White,
                fontFamily = FigtreeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        }
        HorizontalDivider(color = SpColors.Divider)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            item { SpSectionLabel("ACCOUNT") }
            item {
                SpSettingActionRow(
                    icon = Icons.Rounded.AccountCircle,
                    title = if (signedIn) account?.name ?: "YouTube Music connected" else "Sign in to YouTube Music",
                    subtitle = if (signedIn) account?.email?.ifBlank { "Tap to add or switch account" } ?: "Tap to switch account" else "Connect your Google account for full library sync",
                    accent = if (signedIn) SpColors.Green else SpColors.White,
                    onClick = onSignInYouTube,
                )
            }
            if (signedIn) {
                item {
                    SpSettingActionRow(
                        icon = Icons.Rounded.Logout,
                        title = "Sign out of YouTube Music",
                        subtitle = "Keep local & offline playlists on this phone",
                        onClick = onSignOutYouTube,
                    )
                }
            }
            item {
                SpSettingActionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (spotifyToken.isNotBlank()) "Spotify account connected" else "Connect Spotify account",
                    subtitle = if (spotifyToken.isNotBlank()) "Library & Liked Songs sync active" else "Sign in with Spotify to browse & play your playlists",
                    accent = if (spotifyToken.isNotBlank()) SpColors.Green else SpColors.White,
                    onClick = onConnectSpotify,
                )
            }
            item {
                SpSettingActionRow(
                    icon = Icons.Rounded.Key,
                    title = "Enter Spotify sp_dc token manually",
                    subtitle = if (spotifyToken.isNotBlank()) "Token saved (tap to update or clear)" else "Optional fallback if WebView login is blocked",
                    onClick = { showSpdcDialog = true },
                )
            }

            item { SpSectionLabel("AUDIO QUALITY") }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Wi-Fi streaming", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(wifiQuality.detail, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AudioQuality.entries) { q ->
                            SpFilterPill(q.label, wifiQuality == q, { AppSettings.setAudioQualityWifi(q) })
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Mobile data streaming", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(cellQuality.detail, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AudioQuality.entries) { q ->
                            SpFilterPill(q.label, cellQuality == q, { AppSettings.setAudioQualityCellular(q) })
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Download quality", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(downloadQuality.detail, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DownloadQuality.entries) { q ->
                            SpFilterPill(q.label, downloadQuality == q, { AppSettings.setDownloadQuality(q) })
                        }
                    }
                }
            }
            item {
                SpToggleRow(
                    title = "Download over Wi-Fi only",
                    subtitle = "Save mobile data when saving offline songs",
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                )
            }

            item { SpSectionLabel("PLAYBACK & AUTOMIX") }
            item {
                SpToggleRow(
                    title = "Autoplay",
                    subtitle = "Keep playing similar songs when your queue ends",
                    checked = autoplay,
                    onCheckedChange = AppSettings::setAutoplay,
                )
            }
            item {
                SpToggleRow(
                    title = "Volume normalization",
                    subtitle = "Balance loudness across songs",
                    checked = loudnessNorm,
                    onCheckedChange = AppSettings::setLoudnessNormalization,
                )
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade", color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(if (crossfade == 0) "Off" else "${crossfade}s", color = SpColors.Green, fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Slider(
                        value = crossfade.toFloat(),
                        onValueChange = { AppSettings.setCrossfadeSeconds(it.toInt()) },
                        valueRange = 0f..12f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = SpColors.White,
                            activeTrackColor = SpColors.Green,
                            inactiveTrackColor = SpColors.CardActive,
                        ),
                    )
                }
            }
            item {
                val modelStatus = if (automixState is AutomixModels.State.Ready) {
                    "Offline AI beat & vocal models bundled & ready"
                } else {
                    "Smart beat-matched DJ transitions between songs"
                }
                SpToggleRow(
                    title = "Automix Smart Fade",
                    subtitle = modelStatus,
                    checked = smartFade,
                    onCheckedChange = AppSettings::setSmartFadeEnabled,
                )
            }
            item {
                SpToggleRow(
                    title = "Karaoke vocal control",
                    subtitle = "Enable offline vocal reduction powered by bundled AI",
                    checked = karaoke,
                    onCheckedChange = AppSettings::setKaraokeFeature,
                )
            }
            item {
                SpSettingActionRow(
                    icon = Icons.Outlined.Equalizer,
                    title = "Equalizer",
                    subtitle = "Fine-tune frequency bands & presets",
                    onClick = onOpenEqualizer,
                )
            }
            item {
                SpSettingActionRow(
                    icon = Icons.Outlined.Timer,
                    title = "Sleep timer",
                    subtitle = "Auto-pause playback after a set duration",
                    onClick = onOpenSleepTimer,
                )
            }

            item { SpSectionLabel("DISPLAY & LYRICS") }
            item {
                SpToggleRow(
                    title = "Synced lyrics",
                    subtitle = "Real-time scrolling lyrics inside Now Playing",
                    checked = syncedLyrics,
                    onCheckedChange = AppSettings::setSyncedLyrics,
                )
            }
            item {
                SpToggleRow(
                    title = "High refresh rate (90/120 Hz)",
                    subtitle = "Silky smooth scrolling on AMOLED displays",
                    checked = highPerf,
                    onCheckedChange = AppSettings::setHighPerformanceMode,
                )
            }

            item { SpSectionLabel("STORAGE") }
            item {
                SpSettingActionRow(
                    icon = Icons.Rounded.DownloadDone,
                    title = "Downloads",
                    subtitle = "$downloadedCount offline songs saved on device",
                    onClick = onOpenDownloads,
                )
            }

            item { SpSectionLabel("ABOUT") }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(
                        text = "Spotify v${BuildConfig.VERSION_NAME}",
                        color = SpColors.White,
                        fontFamily = FigtreeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Package: ${BuildConfig.APPLICATION_ID} • AMOLED Standalone Edition",
                        color = SpColors.TextSecondary,
                        fontFamily = FigtreeFamily,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }

    if (showSpdcDialog) {
        var input by remember(spotifyToken) { mutableStateOf(spotifyToken) }
        AlertDialog(
            onDismissRequest = { showSpdcDialog = false },
            containerColor = SpColors.Card,
            titleContentColor = SpColors.White,
            title = { Text("Spotify sp_dc token", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Paste sp_dc cookie value", color = SpColors.TextTertiary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpColors.Green,
                        unfocusedBorderColor = SpColors.TextTertiary,
                        focusedTextColor = SpColors.White,
                        unfocusedTextColor = SpColors.White,
                        cursorColor = SpColors.Green,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = input.trim()
                        AppSettings.setSpotifySpdcToken(cleaned)
                        if (cleaned.isEmpty()) clearSpotifyWebSession()
                        showSpdcDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = SpColors.Background),
                    shape = CircleShape,
                ) {
                    Text("Save", fontFamily = FigtreeFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppSettings.setSpotifySpdcToken("")
                    clearSpotifyWebSession()
                    showSpdcDialog = false
                }) {
                    Text("Clear", color = SpColors.Danger, fontFamily = FigtreeFamily)
                }
            },
        )
    }
}

@Composable
private fun SpSectionLabel(text: String) {
    Text(
        text = text,
        color = SpColors.TextTertiary,
        fontFamily = FigtreeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
    )
}

@Composable
private fun SpSettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = SpColors.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
            Text(subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SpColors.TextTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SpToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = SpColors.White, fontFamily = FigtreeFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
            Text(subtitle, color = SpColors.TextSecondary, fontFamily = FigtreeFamily, fontSize = 12.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpColors.White,
                checkedTrackColor = SpColors.Green,
                uncheckedThumbColor = SpColors.TextSecondary,
                uncheckedTrackColor = SpColors.CardActive,
            ),
        )
    }
}
