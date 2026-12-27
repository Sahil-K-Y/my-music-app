# Spotify (`com.ankush.spotify`)

Standalone Android music player featuring a **100% redesigned Spotify Android AMOLED UI** (`#000000` pure black, `#121212` / `#282828` surfaces, `#1ED760` Spotify Green, genuine `SpotifyMixUI` + `SpotifyMixUITitle` typography — zero Apple Music / Liquid Glass chrome) powered by the full open-source GPL-3.0 BitChord backend engine (with all external BitChord updaters, telemetry pings, servers, and branding links removed).

## Highlights (`v6.0.0`)
- **Authentic Spotify Android AMOLED UI (`spotifyui/`):**
  - **Genuine Typography & Icons:** Uses `SpotifyMixUI` + `SpotifyMixUITitle` fonts and custom Spotify vector icons (slanted Library icon, Home house, Search glass, `+`/check, Shuffle/Repeat/Prev/Next/Play/Pause, Devices, Share, Dots, View Grid/List).
  - **Translucent Bottom Navigation & Mini-Player:** Edge-to-edge vertical gradient fade overlapping scrolling shelves (`Home`, `Search`, `Your Library`) + compact artwork-tinted rounded mini-player with white bottom progress hairline and swipe-to-skip.
  - **Home:** Orange/photo profile avatar + green pills (`All` + live YouTube Music mood chips), compact `2×4` `#282828` shortcut grid, horizontal square/artist/video shelves & `LIST` track columns.
  - **Search:** Solid white search pill, live suggestions & typeahead with cover art, YT Music / Spotify link detection, recent searches, Top Result card, and 2-column rotated-art **Browse all** genre cards.
  - **Your Library:** Inline `"Filter your library…"` bar, pinned **Liked Songs** purple-mint gradient tile, **Downloads**, **Recents**, synced **Spotify** playlists & Liked Songs, YT Music playlists/albums/artists, offline device playlists, Sort, and Grid/List toggle.
  - **Detail & Artist Pages:** Full-bleed artist hero with `Follow` + Shuffle + big green Play circle; gradient album/playlist headers with track numbers, save, download, rename/delete.
  - **Now Playing:** Opaque `#000000` AMOLED base with vertical color wash, crisp square cover (swipe skip, double-tap like), **pixel-thin custom Canvas scrubber** (zero Material3 gaps), big white circular Play/Pause, inline scrollable palette-tinted **Lyrics Card** + fullscreen synced lyrics, and pure black burn-in-safe **AOD clock mode** (moon icon).
  - **Account Drawer & Settings:** Multi-account & brand-channel YouTube Music switcher, Spotify login (`sp_dc` WebView & manual fallback), Audio/Download quality, Crossfade, Automix Smart Fade, Karaoke, Equalizer, Sleep Timer, 90/120 Hz mode.
- **No BitChord Runtime Links:** Auto-updater disabled, live Presence pings disabled, default external servers blanked, Settings footer links removed, manifest domain removed (`spotifyapp://`), and HTTP User-Agents updated.
- **Full YouTube Music & Spotify Backend Engine:** InnerTubeX + QuackJS + NewPipe v0.26.3, bundled offline ONNX Automix/Karaoke models (`beat_this_final0_q8.onnx` + `vocals_umxhq_int8.onnx`), `libffmpegJNI.so`, synced lyrics, equalizer, offline downloads.

## License
Distributed under the GNU General Public License v3.0 — see [LICENSE](LICENSE) and `licenses/`.
