# Spotify (Personal Standalone Android Music Player)

Built 100% from scratch in Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer.

## Features
- **Live YouTube Music Search & Streaming** powered by `NewPipeExtractor`
- **Spotify-inspired Dark UI** (`#121212`, `#181818`, `#282828`, `#1ED760`), artwork-tinted mini-player & header washes
- **Home**: Inline avatar + mood chips, 2×4 quick picks grid, horizontal shelves
- **Search**: Crisp white search bar, live autocomplete, recent searches, Browse All tiles, category filters
- **Your Library**: Pinned purple Liked Songs, Downloads, Local Files, Recently Played, custom playlists, sort & list/grid toggle
- **Scrollable Now Playing**: Large cover with swipe skip & double-tap like, scrubber, shuffle/repeat, queue sheet
- **Synced Lyrics**: Live scrolling LRC lyrics via `LRCLIB` with fullscreen expand & tap-to-seek
- **Offline Downloads & Local Files**: Download songs to app storage and scan device MP3/M4A files via `MediaStore`
- **Built-in Equalizer & Sleep Timer**: Real Android 5-band `Equalizer` + `BassBoost` presets and countdown timer
- **Lock Screen & AOD Controls**: Media3 `MediaSessionService` with public transport notification

## Package Details
- Application ID: `com.ankush.spotify`
- Min SDK: `26` (Android 8.0+) · Target/Compile SDK: `35`
- Launcher icon: Custom cropped group photo

## Build
```bash
./gradlew :app:assembleDebug
```
