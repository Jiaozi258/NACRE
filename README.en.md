<div align="center">

# NACRE 🐚

**Android audio player · ASMR and MUSIC modes · v0.30**

<p>
  🌏 English &nbsp;|&nbsp; <a href="README.md">中文</a>
</p>

</div>

---

## About this project

NACRE (mother-of-pearl) is a personal Android project developed by a student in their spare time with assistance from Claude Code and Codex.

---

## 🎯 What it is

NACRE is an Android audio app built around **two modes**:

| Mode | What it does | Great for |
|------|--------------|-----------|
| 🌙 **ASMR mode** | Local audio + white noise + binaural beats + sleep tools | Relaxing, meditating, focusing, sleeping |
| 🎵 **MUSIC mode** | Online music (NetEase / QQ Music / KuGou Concept / Bilibili / YouTube) + lyrics + charts & recommendations | Everyday listening |

Both modes share one audio engine (Media3 ExoPlayer dual-player mixing), so you can layer a background ambient sound on top of the main audio for an immersive feel.

---

## ✨ Features

### 🎵 Online music (MUSIC mode)

| Feature | Description |
|---------|-------------|
| **Online platforms** | NetEase Cloud Music, QQ Music, KuGou Concept, Bilibili and YouTube. Search, sign-in and playback options vary by service. |
| **Search** | Cross-platform search for songs / artists / playlists / albums / podcasts (Bilibili: uploaders) |
| **Discover** | Two-column charts, daily recommendations, Personal FM and personal playlists. The floating player collapses to the album cover as you scroll. |
| **Accounts and sync** | NetEase supports password, verification code and QR sign-in. QQ Music and Bilibili use web sign-in. KuGou Concept supports QR sign-in, playlist sync and an optional daily membership claim, subject to eligibility. |
| **Listen Together** | Open NetEase Listen Together from the MUSIC menu to sync playback in a room. |
| **Album covers** | Choose square, edge-to-edge or vinyl artwork. Effects for 98 selected album entries are matched by album metadata and cover edition. |
| **Immersive scenes** | Original, Depth, Glow, Monet, Clock, Fragments, Radiance, Mist and Street. Custom backgrounds are supported. |
| **Lyrics** | Word-by-word / line-by-line lyrics, scroll lyrics (flat / fisheye styles), offset calibration, per-mode font size & line spacing (immersive / normal) |
| **Podcasts / radio** | Podcast search & details (radio programs); Bilibili uploader search and their videos |
| **Explore module** | Discover "Explore": roaming / daily podcasts / playlist recommendations (platform switch moved into Settings) |

### 🌙 ASMR mode (sleep · relaxation)

| Feature | Description |
|---------|-------------|
| **Local audio library** | Auto-scans device storage; manual import also supported |
| **Built-in nature sounds** | 🌧️ Rain · 🌊 Stream · 🔥 Campfire · 💨 Wind · ⚡ Thunder · 🌊 Ocean waves (6 free OGGs) |
| **Sound timeline** | Layer multiple sounds, schedule playback on a timeline or pick sounds at random. |
| **Ambient mixing** | Ambient sound can play alongside main audio with independent volume; crossfades at loop boundaries |
| **Binaural beats** | Delta / Theta / Alpha / Beta / Gamma presets |
| **Noise generator** | White / pink / brown noise, independent volume |
| **3D spatial audio** | Left-right sweep / surround rotation / spatial expansion |
| **Pomodoro timer** | Focus / break cycles |
| **Sleep journal and resume** | Review sleep sessions and resume your last bedtime audio. |

### 🎛️ Audio effects

| Effect | Description |
|--------|-------------|
| **10-band equalizer** | Adjust band gains, choose a headphone profile and configure reverb in the MUSIC effects panel. |
| **Playback controls** | Stereo balance, speed and pitch, limiter, noise gate and optional fade-out on pause. |
| **Volume-triggered effects** | Spray / sparkle / fountain animations with customizable colors & emoji |
| **Audio visualizer** | Mirror, Aurora, Orbit, Stellar Pulse, Wave Peaks, Neon Peaks and Vinyl Gravity. Expand the controls to adjust parameters. |

### ✨ Visuals & themes

| Feature | Description |
|---------|-------------|
| **Interface styles** | Both Android and iOS layouts support all six themes. The iOS style includes adjustable glass effects. |
| **Themes and motion** | Classic, Neumorphism, Jelly Era, Japanese Fresh, Acid Graphics and Vaporwave. The last four offer animated backgrounds. |
| **16 theme colors** | Apple Blue / Night Purple / Warm Orange / Forest Green / Ocean Blue / Rose Gold / Monochrome / Klein Blue / Dark Gold / Brilliant Red / Mint Green / Cyan Teal / Lavender / Sakura Pink / Rose Red / Dark Gentian Purple |
| **Custom font** | Import `.ttf` / `.otf`, applied globally |
| **Image slideshow** | Full-screen image carousel for visual relaxation |

### 📂 Content management

| Feature | Description |
|---------|-------------|
| **Playlists** | Create, edit, play, import and export playlists. |
| **Bookmarks and clips** | Name playback positions and save audio clips. |
| **Video audio** | Extract audio from local videos. Select a Bilibili video part to stream or save its audio using ranged requests. |
| **Selective backup** | Back up and merge layouts, themes, mixes, timelines, playlists, bookmarks, clips and listening positions by category. JSON backups exclude credentials, caches and original media. |

---

## 🏗️ Tech stack

| Category | Tech |
|----------|------|
| Language | Kotlin 2.1.0 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Jetpack Navigation Compose (three-page horizontal swipe + sub-screens) |
| DI | Hilt + KSP |
| Database | Room + KSP |
| Playback | Media3 ExoPlayer + MediaSession (dual-instance mixing) |
| Network | OkHttp (music source layer) |
| Crypto | Self-implemented: NetEase weapi / xeapi (RSA, AES, X25519 ECDH, HMAC), QQ zzc signature |
| Images | Coil + Palette |
| Async | Kotlin Coroutines + StateFlow |
| Audio effects | Android Equalizer / Virtualizer / DynamicsProcessing + Media3 AudioProcessor / AudioTrack |

---

## 🧱 Project structure

```
app/src/main/java/com/asmrhelper/
├── data/                        # Data layer
│   ├── local/db/               # Room database, DAOs, entities
│   ├── local/scanner/          # Local audio scanning
│   ├── mapper/                 # Entity ↔ domain model mapping
│   ├── music/                  # Online music sources
│   │   ├── netease/            #   NetEase (weapi/xeapi/eapi)
│   │   ├── neteaselib/         #   X25519 / Xeapi / Weapi / Eapi crypto
│   │   ├── bilibili/           #   Bilibili
│   │   ├── kugou/              #   KuGou Concept
│   │   ├── youtube/            #   YouTube
│   │   └── qq/                 #   QQ Music (zzc signature)
│   └── repository/             # Repository implementations
├── di/                         # Hilt dependency injection
├── domain/
│   ├── model/                  # Domain models
│   └── repository/             # Repository interfaces
├── player/                     # Audio engine layer
│   ├── PlayerManager.kt        #   Playback orchestration (dual ExoPlayer)
│   ├── AsmrMediaService.kt     #   Foreground service + WakeLock + MediaSession
│   ├── ToneAudioProcessor.kt   #   10-band EQ
│   ├── V3ReverbController.kt   #   Reverb
│   ├── LayerMixer.kt           #   Multitrack mixing
│   ├── EqualizerController.kt  #   Equalizer
│   ├── BinauralBeatEngine.kt   #   Binaural beat synthesis
│   ├── NoiseGenerator.kt       #   White/pink/brown noise
│   ├── SpatialAudioController.kt # Spatial audio
│   ├── AudioVisualizerController.kt # FFT capture
│   ├── SceneEffectsController.kt   # Trigger effects
│   ├── AudioFocusManager.kt    #   Audio focus
│   ├── AudioDeviceMonitor.kt   #   Headphone/Bluetooth plug monitoring
│   └── VideoAudioExtractor.kt  #   Extract audio from video
├── ui/                         # Presentation layer (Compose)
│   ├── play/                   #   Player (ASMR + MUSIC)
│   ├── discover/               #   Discover (online music)
│   ├── profile/                #   Profile
│   ├── library/ playlist/ history/ background/ triggerpad/ sleep/ slideshow/
│   ├── studio/                 #   Mixing, timeline and backups
│   ├── settings/               #   Settings
│   ├── components/             #   Shared components
│   └── theme/                  #   Material 3 theme, color presets, fonts
├── util/                       # Utilities (battery optimization, privacy mask, fonts, i18n, etc.)
├── MainActivity.kt             # Single activity
├── AsmrApplication.kt          # Hilt application + notification channels
└── CrashHandler.kt             # Global crash handler
```

---

## 🚀 Build & run

| Requirement | Version |
|-------------|---------|
| OS | Android 8.0+ (API 26) |
| IDE | Android Studio (recent version) |
| Android SDK | 35 |
| JDK | 17 |
| Gradle | 8.11.1 |
| Kotlin | 2.1.0 |

```bash
# Clone the repo
git clone https://github.com/Jiaozi258/NACRE.git

# Open with Android Studio → sync Gradle → run
```

---

## ⚠️ Disclaimer

- This is a **personal learning project**. Please don't use it for production or commercial purposes.
- The built-in online music sources are implemented by **reverse-engineering public third-party APIs**, for study/research only. The APIs may break at any time or carry account risk — use at your own discretion.
- No cracking of paid/copyrighted content is provided; VIP songs and other rights-restricted content will simply report that they can't be played.

---

## 🙏 Acknowledgements and open-source data

- Thanks to Jetpack Compose, Media3, Room, Hilt, Coil, and the whole Android open-source ecosystem.

### Headphone profiles

NACRE includes 506 profiles across 49 brands selected from the [FixedBandEQ results](https://github.com/jaakkopasanen/AutoEq/tree/master/results) of Jaakko Pasanen’s [AutoEq](https://github.com/jaakkopasanen/AutoEq) project. Seven additional legacy presets are maintained separately.

Each AutoEq profile records the measurement source, preamp gain and ten band gains. If any band exceeds ±10 dB, the app scales all band gains and the preamp by the same factor.

[Profile data](app/src/main/assets/autoeq/profiles.tsv) · [MIT license and copyright notice](app/src/main/assets/autoeq/LICENSE.txt) · Copyright © 2018–2022 Jaakko Pasanen
