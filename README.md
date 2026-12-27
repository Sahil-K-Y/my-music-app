# Spotify (`com.ankush.spotify`)

Standalone Android music player styled with an AMOLED `#000000` + Spotify Green (`#1ED760`) dark theme and powered by the full open-source GPL-3.0 BitChord engine (with all external BitChord updaters, telemetry pings, servers, and branding links removed).

## Highlights (`v4.0.0`)
- **Standalone Package:** `com.ankush.spotify` (`Spotify`), custom launcher photo icon.
- **No BitChord Runtime Links:** Auto-updater disabled, live Presence pings disabled, Listen Together default server cleared, Addon auth server cleared, Settings footer links removed, manifest domain removed (`spotifyapp://`), and Lyrics/LastFM/MusicBrainz User-Agents updated.
- **Full YouTube Music & Spotify Integration:** InnerTubeX + QuackJS + NewPipe v0.26.3 failsafe, multi-account & brand-channel switching, real playback history pings, Spotify Web Player GraphQL library sync (all private playlists & Liked Songs played ad-free via YouTube Music).
- **Offline Audio & Native Engines Bundled:** `libffmpegJNI.so` (AC-4/ALAC/E-AC-3/Dolby Atmos/DTS/TrueHD), ONNX Runtime, and bundled `beat_this_final0_q8.onnx` + `vocals_umxhq_int8.onnx` models unpacked straight from APK assets (zero external downloads).

## License
Distributed under the GNU General Public License v3.0 — see [LICENSE](LICENSE) and `licenses/`.
