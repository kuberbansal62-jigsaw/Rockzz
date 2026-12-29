# Rockzz

**Rockzz** is a native Android music player built with **Kotlin**, **Jetpack Compose**, **Media3 (ExoPlayer)**, **YouTube Music (InnerTube)** integration, and a **built-in hardware Equalizer**.

## Features
- **Offline Listening & Smart Cache:** One-tap song downloads (audio + album art + synced lyrics) stored locally for airplane mode, a `512 MB` LRU streaming cache via Media3 `SimpleCache`, and a **Downloads** tab with storage limit slider.
- **Iridescent Liquid Glass Interface:** Multi-color prism Liquid Glass cards and borders, high-contrast crisp icons, dynamic artwork-tinted 4-orb fluid mesh background, floating pill MiniPlayer and navigation dock, blurred backdrop headers, and animated equalizer curves.
- **Multicolor Word-by-Word Synced Lyrics:** Real-time word-synced lyrics (enhanced LRC word tags + proportional timing fallback via LRCLIB & YouTube Music) with glowing multicolor highlights, tap-to-seek, and a crossfading song cover / singer photo Ken Burns backdrop.
- **YouTube Music Integration (InnerTube + Multi-Profile Sign-In):** Browse home recommendations, sign in with your YouTube Music profile (including Brand Account switching via local WebView cookies) to sync personalized Home feeds & playlists, search songs/artists/albums/playlists, explore full Artist profile pages (Top Songs, Albums, Singles & Related Artists), and stream audio directly via Media3.
- **Built-in Equalizer & Audio Effects:** Multi-band frequency faders attached to Media3's `audioSessionId`, presets (`Flat`, `Bass Boost`, `Rock`, `Pop`, `Jazz`, `Classical`, `Electronic`, `Custom`), Bass Boost, and 3D Virtualizer with persistent settings.
- **Background Playback & Media Controls:** Powered by `MediaSessionService` for lock-screen controls, notification playback controls, Bluetooth headset buttons, and queue management.
- **Personal Library:** Save Liked Songs and jump back into Recently Played tracks locally via Jetpack DataStore.

## Downloading from GitHub Releases
1. Open the **Releases** page on this GitHub repository.
2. Download the latest `Rockzz-v*.apk` asset.
3. On your Android device (Android 8.0+), open the `.apk` and allow installation from your browser/files app if prompted.

## Building & Publishing APKs with GitHub Actions
- **Every push/PR to `main`:** `.github/workflows/ci.yml` runs unit tests and builds a debug APK artifact.
- **Tagging a release (e.g. `git tag v1.0.0 && git push origin v1.0.0`):** `.github/workflows/release.yml` tests, builds `Rockzz-v1.0.0.apk`, and attaches it to a new GitHub Release.
  - Optional signing secrets for production releases: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. (If unset, it falls back to debug signing so test/personal APKs remain installable.)

## Tech Stack
- **UI:** Jetpack Compose + Material 3 + Coil 3 + Navigation Compose
- **DI:** Hilt (KSP)
- **Audio & Media:** AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `ResolvingDataSource`) + `android.media.audiofx` (`Equalizer`, `BassBoost`, `Virtualizer`)
- **Networking & Storage:** Ktor Client (`CIO`) + Kotlinx Serialization + Jetpack DataStore

## Disclaimer
Rockzz is an open-source project intended for personal and educational use. YouTube Music streaming relies on unofficial InnerTube endpoints and may be affected by upstream API changes.
