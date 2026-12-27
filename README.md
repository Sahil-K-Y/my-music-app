# Spotify (`com.ankush.spotify`)

Clean, standalone AMOLED Android music player inspired by Spotify's UI and powered directly by YouTube Music.

## Key Architecture (`v3.0.0` Ground-Up Rebuild)
- **Zero BitChord fork/code** — written cleanly from scratch for Android (`minSdk 26`, `targetSdk 35`, `arm64-v8a`).
- **Direct YouTube Music Engine**:
  - Stream extraction via public **InnerTubeX** (`v0.14.0`) with pure-Kotlin **QuackJS** cipher solving and **NewPipeExtractor** (`v0.26.3`) failsafe on an isolated 6s-timeout pool.
  - Client-matched `googlevideo.com` headers & bounded byte-range chunking, URL byte-probe, request coalescing, and 200 MB LRU disk cache.
  - Multi-domain WebView login with live `ytcfg` session scoping (`DATASYNC_ID`, `DELEGATED_SESSION_ID`, `SESSION_INDEX`, `VISITOR_DATA`, `INNERTUBE_CLIENT_VERSION`), multi-scheme `SAPISIDHASH` signing, and Brand Channel switcher.
  - Full account sync (Home feed, Likes, Playlists, Albums, Subscriptions, History), two-way writes (Like, Create/Rename/Delete Playlist, Add/Remove Track, Follow Artist), and 3-ping `PlaybackTracker` history reporting.
- **Spotify Account & Link Integration**:
  - In-app Spotify login capturing `sp_dc`, Web Player token & `Client-Token` minting, and GraphQL library browsing (all private playlists + Liked Songs) matched and played **ad-free via YouTube Music**.
  - Zero-auth public embed link importer for pasted/shared Spotify links.
- **Spotify AMOLED UI & Playback**:
  - True `#000000` AMOLED black + Figtree font family + R8-optimized release builds for smooth 90 Hz scrolling.
  - Dynamic palette gradients, crossfading artwork, multi-source synced Lyrics (LRCLIB, YouTube Music timed lyrics, KuGou), Queue sheet, Speed/Sleep Timer, Bass/Loudness Boost, Offline Downloads, and burn-in-safe pure black AOD clock mode.

## Third-Party Open Source Libraries
Built with [InnerTubeX](https://github.com/MetrolistGroup/innertubex) (GPL-3.0), NewPipeExtractor, AndroidX Media3/ExoPlayer, Ktor, OkHttp, Coil 3, and Jetpack Compose.
