package com.ankush.spotify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankush.spotify.BuildConfig
import com.ankush.spotify.data.YtAccountState
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.ui.components.AppAvatar
import com.ankush.spotify.ui.components.SheetRow
import com.ankush.spotify.ui.theme.SpotifyTokens

@Composable
fun SettingsScreen(
    quality: AudioQuality,
    autoplay: Boolean,
    speed: Float,
    offlineSizeLabel: String,
    cacheSizeLabel: String,
    sleepRemaining: String?,
    ytAccountState: YtAccountState,
    ytSyncing: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenYtLogin: () -> Unit,
    onOpenSpotifyLogin: () -> Unit,
    onSyncYt: () -> Unit,
    onSignOutYt: () -> Unit,
    onOpenLinkDialog: () -> Unit,
    onCycleQuality: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onScanLocal: () -> Unit,
    onClearCache: () -> Unit,
    onClearDownloads: () -> Unit,
    onClearHistory: () -> Unit,
    onExportBackup: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(SpotifyTokens.Bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(SpotifyTokens.Sheet)
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Text("Settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding + 24.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppAvatar(size = 50.dp, onClick = {})
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Spotify", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (ytAccountState.isSignedIn) "Connected: ${ytAccountState.displayName}" else "Personal standalone player",
                            color = if (ytAccountState.isSignedIn) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
                HorizontalDivider(color = SpotifyTokens.Divider)
                Spacer(Modifier.height(6.dp))
            }

            item {
                if (ytAccountState.isSignedIn) {
                    SheetRow(
                        Icons.Outlined.Cached,
                        if (ytSyncing) "Syncing YouTube Music…" else "Sync YouTube Music library",
                        ytAccountState.lastError
                            ?: "${ytAccountState.syncedLikedCount} likes • ${ytAccountState.syncedPlaylistCount} playlists • ${ytAccountState.syncedAlbumCount} albums • ${ytAccountState.syncedArtistCount} artists",
                        if (ytAccountState.lastError != null) SpotifyTokens.Error else SpotifyTokens.Green,
                    ) { if (!ytSyncing) onSyncYt() }
                    SheetRow(
                        Icons.Outlined.AutoAwesome,
                        "Switch / re-login YouTube Music",
                        "Refresh session cookies or pick another channel",
                    ) { onOpenYtLogin() }
                    SheetRow(
                        Icons.Outlined.DeleteOutline,
                        "Disconnect YouTube Music",
                        "Sign out & clear local session cookies",
                        SpotifyTokens.Error,
                    ) { onSignOutYt() }
                } else {
                    SheetRow(
                        Icons.Outlined.AutoAwesome,
                        "Sign in to YouTube Music",
                        "Personalized feed, Likes, Playlists, Albums, Artists, History & live writes",
                        SpotifyTokens.Green,
                    ) { onOpenYtLogin() }
                }
                SheetRow(
                    Icons.Outlined.Share,
                    "Spotify Login & Import",
                    "Import playlists & likes from Spotify (plays ad-free via YT Music)",
                    SpotifyTokens.Green,
                ) { onOpenSpotifyLogin() }
                HorizontalDivider(color = SpotifyTokens.Divider, modifier = Modifier.padding(vertical = 4.dp))
                SheetRow(Icons.Rounded.Link, "Open / import link (YT Music or Spotify)", "Paste song, album, or playlist URL", SpotifyTokens.Green) { onOpenLinkDialog() }
                SheetRow(Icons.Outlined.GraphicEq, "Audio quality", "${quality.label} (tap to cycle)") { onCycleQuality() }
                SheetRow(Icons.Outlined.Speed, "Playback speed", "${"%.2f".format(speed).trimEnd('0').trimEnd('.')}x") { onOpenSpeed() }
                Row(
                    Modifier.fillMaxWidth().clickable { onToggleAutoplay(!autoplay) }.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Autoplay similar songs", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                        Text("Keep music playing after queue ends", color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
                    }
                    Switch(
                        checked = autoplay,
                        onCheckedChange = onToggleAutoplay,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = SpotifyTokens.Green),
                    )
                }
                SheetRow(Icons.Outlined.Equalizer, "Equalizer, bass & loudness", "5-band EQ + bass + boost") { onOpenEqualizer() }
                SheetRow(Icons.Outlined.NightlightRound, "Sleep timer", sleepRemaining ?: "Off") { onOpenSleepTimer() }
                SheetRow(Icons.Outlined.FolderOpen, "Scan local files", "Refresh MP3/M4A songs from device") { onScanLocal() }
                SheetRow(Icons.Outlined.DownloadForOffline, "Offline downloads storage", "$offlineSizeLabel used") {}
                SheetRow(Icons.Outlined.Cached, "Clear streaming cache", "$cacheSizeLabel cached (max 150 MB)") { onClearCache() }
                SheetRow(Icons.Outlined.Share, "Export library backup (JSON)", "Share Liked Songs & playlists") { onExportBackup() }
                SheetRow(Icons.Outlined.DeleteOutline, "Clear all downloads", "Delete offline audio files", SpotifyTokens.Error) { onClearDownloads() }
                SheetRow(Icons.Outlined.History, "Clear listening history", "Remove recently played list") { onClearHistory() }
            }

            item {
                Spacer(Modifier.height(18.dp))
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                    Text("Version ${BuildConfig.VERSION_NAME}", color = SpotifyTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("Standalone build • YouTube Music + LRCLIB synced lyrics", color = SpotifyTokens.TextSecondary.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    }
}
