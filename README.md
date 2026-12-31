<div align="center">

<p align="center">
  <img src=".github/assets/sonora_banner.png" alt="Sonora logo" width="70%">
</p>

A local-first, privacy-friendly music player for Android, built around your local library.

<p align="center">
  <img src="https://img.shields.io/badge/Android-API%2029%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 29+">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Sonora/main/.github/badges/kotlin.json&style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin version">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3 Expressive">
  <img src="https://img.shields.io/github/v/release/Darkstar085/Sonora?style=for-the-badge&label=Latest%20Release&color=FF6F00" alt="Latest Release">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Sonora/main/.github/badges/downloads.json&style=for-the-badge&label=APK%20Downloads" alt="APK Downloads">
  <img src="https://img.shields.io/github/license/Darkstar085/Sonora?style=for-the-badge&color=E91E63" alt="MIT License">
</p>

</div>

---

## Screenshots

### Getting Started

<p align="center">
  <img src=".github/assets/onboarding-welcome.png" width="31%" alt="Sonora welcome screen">
  <img src=".github/assets/onboarding-library.png" width="31%" alt="Sonora library onboarding">
  <img src=".github/assets/onboarding-permission.png" width="31%" alt="Sonora permission onboarding">
</p>

### Home

<p align="center">
  <img src=".github/assets/home-idle.png" width="31%" alt="Sonora Home with playback idle">
  <img src=".github/assets/home-now-playing.png" width="31%" alt="Sonora Home during playback">
  <img src=".github/assets/home-recent.png" width="31%" alt="Sonora recently added and listening history">
</p>

### Library

<p align="center">
  <img src=".github/assets/songs.png" width="31%" alt="Sonora songs list with index rail">
  <img src=".github/assets/albums.png" width="31%" alt="Sonora albums grid">
  <img src=".github/assets/artists.png" width="31%" alt="Sonora artists grid">
</p>

### Playback & Lyrics

<p align="center">
  <img src=".github/assets/now-playing.png" width="31%" alt="Sonora Now Playing screen with audio badges">
  <img src=".github/assets/now-playing-menu.png" width="31%" alt="Sonora Now Playing glass menu">
  <img src=".github/assets/lyrics.png" width="31%" alt="Sonora synced lyrics viewer">
</p>

### Settings & Personalization

<p align="center">
  <img src=".github/assets/settings.png" width="31%" alt="Sonora settings">
  <img src=".github/assets/settings-glass.png" width="31%" alt="Sonora liquid glass and Now Playing settings">
  <img src=".github/assets/about.png" width="31%" alt="Sonora About screen">
</p>

<details>
<summary>More screenshots</summary>

#### Album, Artist & Song Info

<p align="center">
  <img src=".github/assets/album-detail.png" width="31%" alt="Sonora album detail screen">
  <img src=".github/assets/artist-detail.png" width="31%" alt="Sonora artist detail screen">
  <img src=".github/assets/song-info.png" width="31%" alt="Sonora Song Info dialog">
</p>

#### More Settings

<p align="center">
  <img src=".github/assets/settings-appearance.png" width="23%" alt="Sonora appearance and color settings">
  <img src=".github/assets/settings-playback.png" width="23%" alt="Sonora playback and audio settings">
  <img src=".github/assets/settings-folders.png" width="23%" alt="Sonora excluded folders dialog">
  <img src=".github/assets/settings-permissions.png" width="23%" alt="Sonora permissions settings">
</p>

</details>


---

## Features

### Local Music Library

- Scan and browse music stored on the device, with song, album, and artist detail pages
- Search songs by title, artist, and album
- Create and manage playlists, mark favorites, and sort library collections
- Jump across long song lists with a side index rail and frosted teardrop popup
- Home overview for recently added tracks, listening history, and recently played music
- Exclude selected folders from the library
- Display embedded album artwork and local audio metadata

### Playback

- Media3-powered playback with queue, previous/next, shuffle, and repeat controls (including built-in ALAC decoding)
- Gapless playback and adjustable crossfade transitions
- Optional resume playback, playback-position memory, and listening history
- Optional ReplayGain volume normalization (Off, Track, or Album) with preamp gain slider and peak limiting
- Optional keep-screen-awake setting
- Playback speed controls, background playback, and system media controls
- Resume playback after transient audio-focus interruptions, including phone calls
- Now Playing seek bar with tactile thumb lift and audio format badges (including ALAC, bit depth, and CBR/VBR)
- Mini player with full-height feathered progress tide
- Media notification and 4×2, 4×1, and 2×2 artwork-tinted frosted glass home-screen widgets
- Open audio files directly from compatible file managers

### Lyrics

- Fetch lyrics from LRCLIB, with fast timeouts and targeted matching
- Cache lyrics on disk and show cached results immediately while refreshing online in the background
- Fall back to matching local `.lrc` sidecar files and lyrics embedded in audio tags
- Parse synced, enhanced word-timestamped, and plain-text lyrics, including signed LRC offset
  metadata
- Keep the active synced line centered during playback, with tap-to-seek and soft fading edges
- Save fetched lyrics directly into the audio file's tag manually or with the optional auto-embed toggle

### Metadata

- Inspect detailed track info in one shared glass dialog (file size, duration, bit depth, sample rate, CBR/VBR, channels, encoder, ReplayGain, lyrics status, artworks, and copyable path)
- Edit title, artist, album artist, genre, year, track/disc number, composer, comments, grouping,
  lyrics, copyright, and BPM
- Manage multiple embedded artwork slots (front cover, back cover, disc art, and artist photo) without overwriting untouched pictures

### Themes & Personalization

- Follow the system theme or choose light, dark, and pure-black dark modes
- Use Android dynamic color with selectable palette styles
- Choose solid accent colors or gradient presets, including custom gradient colors
- Enable Liquid Glass with a live Clear-to-Tinted strength slider across cards, buttons, popups, dialogs, and sheets
- Toggle animated album art, full-screen album art, and cover-tinted Now Playing colors when Liquid Glass is enabled
- Album and artist detail pages with a grouped glass song card and concentric action pills
- Consistent typography and tactile spring sliders across Home, Settings, lyrics, and supporting UI

### Android Integration

- First-launch onboarding and guided media-permission setup
- Battery-optimization exemption prompt to help support reliable background playback
- Manage media, notification, metadata-editing, and related permissions
- Use Android MediaStore confirmation requests when deleting audio on Android 11 and newer
- Automatic update checks on app open and in the background, verified APK installation with resume-after-permission support, temporary APK cleanup after install, and update notifications
- About page with in-app update check, MIT license sheet, and support links (UPI, PayPal, and Ko-fi)
- Theme-aware settings and dialogs throughout the app

---

## Download

Get the latest available version from [**GitHub
Releases**](https://github.com/Darkstar085/Sonora/releases/latest).

For a development build, clone the repository and build the debug APK locally using the instructions
below.

---

## Tech Stack

| Area               | Technology                   |
|--------------------|------------------------------|
| Language           | Kotlin 2.5.0                 |
| UI                 | Jetpack Compose              |
| Design             | Material 3 / M3 Expressive   |
| Android foundation | AndroidX                     |
| Navigation         | Navigation Compose 2.10.2    |
| Playback           | AndroidX Media3 1.11.2       |
| Background work    | WorkManager 2.12.0           |
| Image loading      | Coil 3.7.0                   |
| Liquid glass       | Vitro 0.1.0                  |
| Animations         | Lottie 6.7.1                 |
| Lyrics             | LRCLIB                       |
| Metadata           | jaudiotagger-kt 1.0.2        |
| Serialization      | Kotlinx Serialization 1.13.0 |
| Build              | Gradle 9.9.4 + AGP 9.5.3     |
| Java               | Java 17                      |
| Minimum Android    | Android 10 / API 29          |
| Compile / Target   | Android API 37               |

---

## Design

Sonora is built with **Jetpack Compose**, **AndroidX**, and **Material 3 / M3 Expressive**.

The UI is designed around:

- Large, readable typography
- Clear visual hierarchy
- Expressive color and dynamic theming
- Rounded Material surfaces
- Simple, predictable navigation
- Responsive playback controls
- Theme-aware components
- Android-standard interaction patterns

Built on Jetpack Compose and Material 3, using Vitro for frosted glass surfaces and Lottie for the favorite heart animation.

### Inspiration

Sonora's design and UI direction is inspired by
[Gramophone](https://github.com/FoedusProgramme/Gramophone) for its clean music-player experience
and Android platform conventions, and by Accord from
[FoedusProgramme](https://github.com/FoedusProgramme) for its liquid glass UI direction.

Sonora is an independent implementation built with its own architecture, visual language, and
feature set.

---

## Project Structure

The layout below reflects the current source tree. Feature screens are grouped by user-facing area;
shared services and reusable UI live in their own packages.

```text
.
├── .github/
│   ├── assets/                         # README screenshots and banner
│   ├── badges/downloads.json           # Download badge data
│   ├── scripts/                        # Build, release, badge, and cleanup helpers
│   └── workflows/                      # Debug build, release, badge, and cleanup workflows
├── app/
│   ├── build.gradle.kts                # Android config, version, dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/beatofthedrum/alacdecoder/ # ALAC decoder implementation and renderer
│       │   ├── kotlin/com/sipun/sonora/
│       │   │   ├── MainActivity.kt
│       │   │   ├── core/update/         # Update checks, verification, installation, worker
│       │   │   ├── data/
│       │   │   │   ├── lyrics/          # LRCLIB client, parser, cache, repository
│       │   │   │   ├── media/           # Local music discovery and metadata editing
│       │   │   │   └── preferences/     # Library, playback, theme, onboarding settings
│       │   │   ├── domain/
│       │   │   ├── feature/
│       │   │   │   ├── album/
│       │   │   │   ├── artist/
│       │   │   │   ├── home/
│       │   │   │   ├── lyrics/
│       │   │   │   ├── nowplaying/
│       │   │   │   ├── playlists/
│       │   │   │   ├── settings/
│       │   │   │   └── sorting/
│       │   │   ├── navigation/          # App navigation and mini-player overlay
│       │   │   ├── player/              # Media3 controller, service, state, artwork
│       │   │   ├── ui/
│       │   │   │   ├── components/      # Reusable UI components and dialogs
│       │   │   │   ├── onboarding/
│       │   │   │   ├── theme/
│       │   │   │   └── update/
│       │   │   └── widget/              # Home-screen widgets (4x2, 4x1, 2x2)
│       │   └── res/                     # Drawables, layouts, strings, themes, XML resources
│       ├── test/                        # Local unit tests (update, lyrics, colors, UI helpers)
│       └── androidTest/                 # Instrumented and Compose UI tests with fixtures
├── gradle/
│   ├── libs.versions.toml               # Centralized dependency versions
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── README.md
└── LICENSE
```

### Package Responsibilities

- **`core/update`** handles release discovery, verification, scheduling, notifications, and
  installation.
- **`data`** contains local-media access, lyrics lookup/parsing/cache, metadata editing, and
  preference stores.
- **`domain`** defines the `Song` model and `MusicRepository` contract.
- **`feature`** contains screens organized around library, playback, lyrics, settings, and other app
  features.
- **`navigation`**, **`player`**, **`ui`**, and **`widget`** own app navigation, Media3 playback,
  shared visual components, and the home-screen widgets.
- **`app/src/test`** and **`app/src/androidTest`** contain local unit tests and Android
  instrumentation tests.

---

## Build from Source

Clone the repository:

~~~bash
git clone https://github.com/Darkstar085/Sonora.git
cd Sonora
~~~

Open the project in Android Studio and let Gradle sync.

For a debug build:

~~~bash
./gradlew assembleDebug
~~~

The release build is minified and resource-shrunk. Release signing is configured through environment
variables:

~~~text
ANDROID_KEYSTORE_FILE
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
~~~

After configuring the signing credentials, build the release APK with:

~~~bash
./gradlew assembleRelease
~~~

---

## Privacy & Network

Sonora is **local-first**: your music library and playback stay centered around media stored on your device, and no streaming account is required.

The app does use network access for specific features, including:

- Lyrics retrieval from LRCLIB
- Update-related functionality

Media permissions are requested according to the Android version and the features used by the app.
The music library permission is required for Sonora to discover and organize local music.

---

## License

Sonora is released under the **MIT License**.

See [LICENSE](LICENSE) for the full license text.

---

<div align="center">

**Sonora: Your music, simply.**

Made with ❤️ for local music.

</div>
