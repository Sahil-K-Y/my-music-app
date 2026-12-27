# Spotify (`com.ankush.spotify`)

Standalone Android music player featuring a **100% redesigned Spotify Android AMOLED UI** (`#000000` pure black, `#121212` / `#242424` surfaces, `#1ED760` Spotify Green, `Figtree` typography — zero Apple Music / Liquid Glass chrome) powered by the full open-source GPL-3.0 BitChord backend engine (with all external BitChord updaters, telemetry pings, servers, and branding links removed).

## Highlights (`v5.0.0`)
- **Authentic Spotify Android AMOLED UI (`spotifyui/`):**
  - **Bottom Navigation & Mini-Player:** Edge-to-edge black 3-tab bar (`Home`, `Search`, `Your Library`) + artwork-tinted floating rounded mini-player with white bottom progress hairline, green check/like toggle, and swipe-to-skip.
  - **Home:** Profile avatar + green filter pills (`All` + live YouTube Music mood chips), subtle top artwork wash fading to pure `#000000`, `2×4` quick-picks grid, horizontal square/artist/video shelves & `LIST` track columns.
  - **Search:** Solid white search pill, live suggestions & typeahead with cover art, YT Music / Spotify link detection, recent searches, and 2-column rotated-art **Browse all** genre cards.
  - **Your Library:** Pinned **Liked Songs** purple-mint gradient tile, **Downloads**, **Recents**, synced **Spotify** playlists & Liked Songs, YT Music playlists/albums/artists, offline device playlists, filter pills, Sort, and Grid/List toggle.
  - **Detail & Artist Pages:** Full-bleed artist hero with `Follow` + Shuffle + big green Play circle; gradient album/playlist headers with track numbers, save, download, rename/delete.
  - **Now Playing:** Opaque `#000000` base with vertical color wash, crisp square cover (swipe skip, double-tap like), slim white seekbar, big white circular Play/Pause, inline scrollable palette-tinted **Lyrics Card** + fullscreen synced lyrics, and pure black burn-in-safe **AOD clock mode** (moon icon).
  - **Account Drawer & Settings:** Multi-account & brand-channel YouTube Music switcher, Spotify login (`sp_dc` WebView & manual fallback), Audio/Download quality, Crossfade, Automix Smart Fade, Karaoke, Equalizer, Sleep Timer, 90/120 Hz mode.
- **No BitChord Runtime Links:** Auto-updater disabled, live Presence pings disabled, default external servers blanked, Settings footer links removed, manifest domain removed (`spotifyapp://`), and HTTP User-Agents updated.
- **Full YouTube Music & Spotify Backend Engine:** InnerTubeX + QuackJS + NewPipe v0.26.3, bundled offline ONNX Automix/Karaoke models (`beat_this_final0_q8.onnx` + `vocals_umxhq_int8.onnx`), `libffmpegJNI.so`, synced lyrics, equalizer, offline downloads.

## License
Distributed under the GNU General Public License v3.0 — see [LICENSE](LICENSE) and `licenses/`.
