package com.ankush.spotify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.core.data.SettingsSnapshot
import com.ankush.spotify.core.model.AudioQuality
import com.ankush.spotify.core.spotify.SpotifySessionState
import com.ankush.spotify.core.ytmusic.YtSessionSnapshot
import com.ankush.spotify.ui.theme.SpColors

@Composable
fun SettingsScreen(
    settings: SettingsSnapshot,
    ytState: YtSessionSnapshot,
    spState: SpotifySessionState,
    onBack: () -> Unit,
    onOpenYtLogin: () -> Unit,
    onSyncYt: () -> Unit,
    onPickChannel: () -> Unit,
    onSignOutYt: () -> Unit,
    onOpenSpotifyLogin: () -> Unit,
    onPasteSpotifyToken: () -> Unit,
    onSyncSpotify: () -> Unit,
    onSignOutSpotify: () -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleAutoPlay: (Boolean) -> Unit,
    onToggleIpv4: (Boolean) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onBassChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onToggleAod: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onClearDownloads: () -> Unit,
    onClearSearchHistory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = SpColors.White)
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // YouTube Music Account Card
            SectionCard(title = "YouTube Music Account") {
                if (ytState.isSignedIn) {
                    Text(
                        ytState.activeChannelName ?: ytState.displayName.ifBlank { "Signed in" },
                        color = SpColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    ytState.handle?.let { Text(it, color = SpColors.TextSecondary, fontSize = 12.sp) }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${ytState.likedCount} likes • ${ytState.playlistCount} playlists • ${ytState.albumCount} albums • ${ytState.artistCount} artists",
                        color = SpColors.Green,
                        fontSize = 12.sp,
                    )
                    ytState.lastError?.let { Text(it, color = SpColors.Error, fontSize = 12.sp) }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSyncYt,
                            colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Sync, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sync", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onPickChannel, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SwitchAccount, null, tint = SpColors.White)
                            Spacer(Modifier.width(4.dp))
                            Text("Channel", color = SpColors.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = onOpenYtLogin, modifier = Modifier.weight(1f)) {
                            Text("Re-login", color = SpColors.White)
                        }
                        OutlinedButton(onClick = onSignOutYt, modifier = Modifier.weight(1f)) {
                            Text("Sign out", color = SpColors.Error)
                        }
                    }
                } else {
                    Text(
                        "Connect your Google / YouTube Music account for personalized Home, Likes, Playlists, Albums, Subscriptions, and real History sync.",
                        color = SpColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenYtLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Sign in to YouTube Music", fontWeight = FontWeight.Bold) }
                }
            }

            // Spotify Account Card
            SectionCard(title = "Spotify Account (Ad-Free via YT Music)") {
                if (spState.isConnected) {
                    Text("Connected (${spState.playlistCount} playlists + Liked Songs)", color = SpColors.Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    spState.lastError?.let { Text(it, color = SpColors.Error, fontSize = 12.sp) }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSyncSpotify,
                            colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                            modifier = Modifier.weight(1f),
                        ) { Text("Refresh", fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = onSignOutSpotify, modifier = Modifier.weight(1f)) {
                            Text("Disconnect", color = SpColors.Error)
                        }
                    }
                } else {
                    Text(
                        "Sign in directly with Spotify to load all your private playlists & Liked Songs inside Your Library. Every song plays ad-free through YouTube Music.",
                        color = SpColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenSpotifyLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Sign in with Spotify", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onPasteSpotifyToken, modifier = Modifier.fillMaxWidth()) {
                        Text("Paste sp_dc token manually", color = SpColors.White)
                    }
                }
            }

            // Audio Quality & Playback
            SectionCard(title = "Audio Quality & Playback") {
                AudioQuality.entries.forEach { q ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (settings.audioQuality == q) SpColors.CardActive else Color.Transparent)
                            .clickable { onSelectQuality(q) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(q.label, color = if (settings.audioQuality == q) SpColors.Green else SpColors.White, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingToggle("YouTube Music AutoPlay", "Continue playing radio songs when queue ends", settings.autoPlay, onToggleAutoPlay)
                SettingToggle("Prefer IPv4 for YouTube", "Helps on Jio/Airtel networks if streams stall", settings.preferIpv4, onToggleIpv4)
                SettingToggle("Always-On Display Mode", "Enable pure black OLED clock mode in player", settings.aodEnabled, onToggleAod)
            }

            // Audio Effects
            SectionCard(title = "Sound Effects") {
                SettingToggle("Bass Boost", "Hardware bass enhancer", settings.eqEnabled, onToggleEq)
                if (settings.eqEnabled) {
                    Text("Bass Strength: ${settings.bassBoostLevel / 10}%", color = SpColors.TextSecondary, fontSize = 12.sp)
                    Slider(
                        value = settings.bassBoostLevel.toFloat(),
                        onValueChange = { onBassChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = SpColors.Green, activeTrackColor = SpColors.Green),
                    )
                }
                Text("Loudness Gain: +${settings.loudnessBoostMb / 100f} dB", color = SpColors.TextSecondary, fontSize = 12.sp)
                Slider(
                    value = settings.loudnessBoostMb.toFloat(),
                    onValueChange = { onLoudnessChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = SpColors.Green, activeTrackColor = SpColors.Green),
                )
            }

            // Storage & Privacy
            SectionCard(title = "Storage & Privacy") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                        Text("Clear cache", color = SpColors.White, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onClearDownloads, modifier = Modifier.weight(1f)) {
                        Text("Clear downloads", color = SpColors.White, fontSize = 12.sp)
                    }
                }
                OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text("Clear search history", color = SpColors.White, fontSize = 12.sp)
                }
            }

            Text(
                "Spotify v3.0.0 (com.ankush.spotify) · Powered by InnerTubeX + QuackJS",
                color = SpColors.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 28.dp),
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SpColors.Elevated)
            .padding(14.dp),
    ) {
        Text(title, color = SpColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SpColors.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = SpColors.TextSecondary, fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = SpColors.Green),
        )
    }
}
