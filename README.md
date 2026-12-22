<p align="center">
  <img src="assets/readme/hero.png" alt="Bitstream: an extension-based Android media center" width="100%">
</p>

<p align="center">
  <a href="#download"><strong>Download</strong></a> ·
  <a href="#highlights"><strong>Highlights</strong></a> ·
  <a href="#architecture"><strong>Architecture</strong></a> ·
  <a href="#build-from-source"><strong>Build</strong></a> ·
  <a href="#credits"><strong>Credits</strong></a> ·
  <a href="#license"><strong>License</strong></a>
</p>

<p align="center">
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-22D3EE?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-5B8CFF?style=for-the-badge&logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Compose-1.12-22D3EE?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  <img alt="Media3" src="https://img.shields.io/badge/Media3-1.11-A78BFA?style=for-the-badge">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-A78BFA?style=for-the-badge">
  <a href="https://github.com/itswill00/bitstream/releases/latest">
    <img alt="Latest release" src="https://img.shields.io/github/v/release/itswill00/bitstream?style=for-the-badge&label=Release&color=22D3EE">
  </a>
</p>

<p align="center">
  <strong>A modern, extension-based Android media center and a CloudStream alternative.</strong><br>
  Install the APK, pick the providers you want, and start watching. No repository setup, no manual plugin hunting.<br>
  <sub>Runs CloudStream <code>.cs3</code> extensions. Android 7.0+. Free and open source under GPL-3.0.</sub>
</p>

---

## At a glance

| | |
|:--|:--|
| **Zero setup**<br>The megarepo is planted and a default provider set installs itself on first sync. Toggle sources on or off; the rest stay in the catalog. | **Liquid glass**<br>A floating glass navigation bar with real blur and refraction on Android 12+, plus a clean solid fallback on older devices. |
| **Player first**<br>One Media3 player that swaps sources, qualities and episodes without losing your place. Gestures, subtitles, PiP and offline downloads included. | **Subtitles are first class**<br>Four online providers, side-loaded and embedded tracks, per-title delay, live style editing and a dedicated sync screen. |
| **Dense, adaptive UI**<br>Poster grids and shelves scale to your screen, with shimmer skeletons, a collapsing nav bar and reusable glass components. | **Bring your own identity**<br>System language by default, an in-app override, backup and restore, Trakt scrobbling and a built-in updater. |

## Download

<p align="center">
  <a href="https://github.com/itswill00/bitstream/releases/latest">
    <img alt="Download the latest APK" src="https://img.shields.io/badge/Download%20APK-Releases-22D3EE?style=for-the-badge&logo=github&logoColor=white">
  </a>
</p>

Grab the latest signed APK from **[Releases](https://github.com/itswill00/bitstream/releases/latest)**
(`bitstream-<version>-release.apk`), then allow installation from unknown sources
when Android asks.

<p align="center">
  <a href="https://itswill00.github.io/bitstream"><img alt="Project site" src="https://img.shields.io/badge/site-itswill00.github.io-5B8CFF?style=flat-square&logo=googlechrome&logoColor=white"></a>
  <a href="https://t.me/bitstreamapp"><img alt="Telegram channel" src="https://img.shields.io/badge/Telegram-@bitstreamapp-22D3EE?style=flat-square&logo=telegram&logoColor=white"></a>
  <a href="https://t.me/bitstreamsupport"><img alt="Telegram support" src="https://img.shields.io/badge/Telegram-@bitstreamsupport-A78BFA?style=flat-square&logo=telegram&logoColor=white"></a>
</p>

| Option | How it works |
|:--|:--|
| **Direct APK** | Download the latest release and install it with your file manager or browser. |
| **In-app update** | Open Settings, then **Check for updates**. The app downloads the next build and verifies its signing certificate before installing. |
| **Automatic updates** | Track `https://github.com/itswill00/bitstream` with [Obtainium](https://github.com/ImranR98/Obtainium). |

- **Android 7.0+** (API 24). The liquid-glass blur needs **Android 12+**; older
  devices get a solid fallback.
- **This project ships no media sources.** Content comes from third-party
  extensions installed at runtime.

## Highlights

### Zero setup

- A community **megarepo** is planted and a broad set of providers is installed
  on first sync. You only choose **which providers to use** (toggle on/off); the
  rest stay available in the catalog.
- Existing **CloudStream `.cs3` extensions** keep working through a vendored
  extension API and a host-compatibility layer.
- **Stremio addons** can be installed by manifest URL in Settings; catalog,
  meta and direct HTTP/HLS/DASH stream addons are combined into one Stremio
  source. Torrent-only streams are skipped for now.
- Provider search, filters (including language/country and content type),
  installed/not-installed tabs, update checks and bulk enable/disable live in
  **Sources**.

### Interface

- Five-tab layout: **Home · Search · Library · Sources · Settings**.
- **Liquid-glass floating navigation** with real backdrop blur and refraction,
  a draggable selection pill and a graceful solid fallback.
- **Animated page transitions**: tabs and pushed pages slide in the direction
  you moved, with depth, fading and an incoming-only glass backdrop. Player and
  picker sheets leave back to the side they came from.
- Home opens with an **auto-advancing hero**, followed by **Continue watching**,
  **My list** and provider shelves.
- Search has **genre browsing** with a Film/Series switch, sort options, recent
  searches and provider/type filters without leaving the screen.
- **Library** with continue watching, a searchable/sortable **My list**,
  multi-select removal and a live **Downloads** tab.
- **34 languages**, following the system by default with an in-app picker
  (Settings → App language). Missing translations fall back to English.
- Shimmer skeletons mirror the real layouts instead of showing a blank screen.

### Player

- ExoPlayer (Media3) with **HLS and DASH**.
- **Gestures**: double-tap sides to seek, double-tap center to play/pause, drag
  to seek with a live frame preview, swipe for brightness/volume with a HUD,
  long-press for a temporary 2× speed boost, pinch to zoom and a **lock** control.
- Auto-landscape, immersive controls, resolution indicator, aspect modes, audio
  track picker and playback speed.
- **Switch source or quality while watching** without losing your position.
- **Offline downloads** through Media3's download service, with pause, resume,
  retry and storage usage in Library.
- **Picture in picture** with play/pause and next-episode actions, auto-enter on
  Android 12+ and a source-rect transition.
- **Smooth motion (experimental) - unstable**: optional GPU frame interpolation
  with 60/90/120 fps caps and a tuning page. Off by default.
- **Lock-screen and notification controls** through a media session, plus
  play-in-another-app hand-off.
- Sleep timer, volume boost, software decoding preference, a replayable
  first-run gesture guide, playback error details that can be copied for a bug
  report, and a live playback stats overlay.

### Subtitles

- Track picker for **side-loaded and embedded** subtitles, with per-title delay
  and the **left/right sync screen** for millisecond nudges.
- Separate **subtitle style** editor: size, colour, bold, uppercase, outline,
  background and position, previewed live.
- **Four online providers**: OpenSubtitles, SubDL, and the keyless SubSource and
  subtitles.website. Credentials are stored only on the device and excluded from
  backups.
- **Import a subtitle** from a local file or a pasted URL.
- Automatic subtitle selection based on your preferred language, with a
  downloaded-file cache and format detection for SRT, VTT, ASS and TTML.
- **Skip intro / recap / credits** from TheIntroDB and AniSkip, including a
  configurable auto-skip countdown.

### Library and settings

- **Trakt** device-code sign-in with scrobble start/pause/stop and token refresh.
- **New-episode notifications** backed by WorkManager and TMDB.
- **Backup and restore** as a readable JSON document, with credentials left out.
- **Data and storage**: a storage panel with cache, download and free-space
  sizes, plus clear history, searches, cache and list. Clearing cache keeps
  offline downloads, history, lists and settings.
- **Connections**, network (DNS over HTTPS and HTTP/SOCKS proxy), interface,
  player, subtitle and smooth-motion pages.
- In-app **logs and bug report** with clipboard and GitHub issue helpers.

## Design language

<p align="center">
  <img src="assets/readme/design.png" alt="Bitstream design language: ink surfaces, blue, cyan and violet accents, spring and eased motion" width="100%">
</p>

- **Ink first**: every surface sits on near-black ink, with one grey scale and
  three accents (blue, cyan, violet). Cards use flat, explicit surfaces instead
  of Material elevation tints.
- **Glass where it counts**: real backdrop blur and lens refraction are reserved
  for floating surfaces such as the navigation bar and the selection pill.
- **Motion with intent**: press feedback and dialogs use springs; page
  transitions use eased tweens so the incoming and outgoing halves finish on the
  same frame.
- **Adaptive by default**: poster grids compute their columns from a user-chosen
  minimum width, so the layout is dense on a phone and airy on a tablet.

## Architecture

```mermaid
flowchart LR
    subgraph UI["Compose UI"]
        Home["Home"]
        Search["Search + genres"]
        Detail["Detail"]
        Player["Player"]
        Library["Library"]
    end

    Nav["AppNavigator<br/>tabs + overlay stack"] --> UI
    UI --> Engine["Engine"]

    Engine --> Plugins["CloudStream .cs3 extensions"]
    Plugins --> Providers["Community providers"]
    Engine --> Resolver["PlaybackResolver + LinkCache"]
    Resolver --> Providers
    Resolver --> Media3["Media3 ExoPlayer"]
    Media3 --> Player
    Engine --> Meta["TMDB metadata + genres"]
    Engine --> Subs["Subtitle sources"]
    Subs --> Player
    Engine --> Store["Local stores<br/>watch, list, prefs, cache"]
```

- **`Engine`** loads bundled and installed extensions on every launch, throttles
  the network repository sync to once per 24 hours, and exposes engine state as
  a `StateFlow`.
- **`PlaybackResolver`** runs a provider's `loadLinks` incrementally and pushes
  the first working link to the UI while the rest keep resolving. Sessions and
  resolved links are cached with bounded lifetimes.
- **`AppNavigator`** keeps the five bottom tabs and a pushed overlay stack.
  Every route shares the same directional motion and saveable-state retention.
- **`ui/glass/`** is a vendored liquid-glass engine; **`library/`** is the
  vendored CloudStream extension API. Both retain their upstream notices.
- **Local first**: watch history, watchlist, episode progress, searches,
  settings and caches live in local stores. No account is required to use the
  app.

### Playback pipeline

```mermaid
flowchart LR
    Tap["Tap episode"] --> Session["Resolution session"]
    Session --> Load["Provider loadLinks"]
    Load --> First["First link ready"]
    Load --> Rest["Remaining links + subtitles"]
    First --> Play["ExoPlayer plays"]
    Rest --> Picker["Source / quality picker"]
    Picker --> Play
    Play --> Save["Watch progress saved"]
```

## Quality gates

| Gate | Command | What it protects |
|:--|:--|:--|
| App unit tests | `./gradlew :app:testDebugUnitTest` | Subtitle format detection and cue timing, TMDB genre parsing, motion tuning |
| Library tests | `./gradlew :library:jvmTest` | Extension API helpers, date parsing, JS interpreter and serializers |
| Android lint | `./gradlew :app:lintRelease` | Manifest, permissions, API-level and resource defects |
| DEX register guard | `scripts/dex_guard.py <apk>` | Methods past the 255 `ins` verifier limit that once caused a player `VerifyError` |
| Signed release | `scripts/build.sh -t release -s` | ABI splits, signing, APK verification and embedded dex digest |

Every `scripts/build.sh` run executes the DEX guard on the produced APK. Lint and
unit tests are run before a release, and all commits follow Conventional
Commits via `scripts/check-commit-msg.py`.

## First run

1. Open the app. The engine loads bundled extensions and syncs the planted repo.
2. Go to **Sources** and enable the providers you like (or install more from
   **Available**).
3. Search or browse Home, open a title, pick a source, and play.

> The first sync can take a little while while it downloads plugins; bundled
> providers are already usable during that time.

## Build from source

| Requirement | Value |
|:--|:--|
| JDK | 17 toolchain, `jvmTarget` 11 |
| Android SDK | `compileSdk 37`, `minSdk 24`, `targetSdk 36` |
| Toolchain | Kotlin 2.4.0, AGP 9.1.1, Media3 1.11.0, Compose Multiplatform 1.12.0 |
| Environment | `ANDROID_HOME` set to your Android SDK |

All builds go through one script. **Dirty / incremental builds are the default**
(Gradle daemon + build cache, so they are fast).

```bash
# Incremental debug build
scripts/build.sh

# Incremental release build + auto-sign (when a keystore exists)
scripts/build.sh -t release -s

# Explicit version (format: YYYY.MM.DD-HHMM)
scripts/build.sh -t release -v 2026.12.10-2230 -s

# Build then install on a connected device
scripts/build.sh -i

# Other options
scripts/build.sh --config-cache    # enable Gradle configuration cache
scripts/build.sh --clean           # explicit clean build (slower, opt-in)
```

Output: `dist/bitstream-<version>-<type>.apk`.

Release builds emit **ABI variants** (Gradle ABI splits), each signed:

| Artifact | ABI |
|:--|:--|
| `bitstream-<version>-arm64-v8a-release.apk` | 64-bit ARM |
| `bitstream-<version>-armeabi-v7a-release.apk` | 32-bit ARM |
| `bitstream-<version>-release.apk` | Universal, contains every ABI |

The in-app updater reads the release assets and picks the APK matching the
device's `Build.SUPPORTED_ABIS`, falling back to the universal APK.

Signing is read from `$BITSTREAM_KEYSTORE` / `$BITSTREAM_KEY_ALIAS` /
`$BITSTREAM_KEY_PASS` (or `~/.bitstream-keys/bitstream-release.jks`), and is never
committed. Add your own keystore to build release APKs. Forked release builds
must also update the pinned certificate in `app/src/main/cpp/guard.cpp`, because
the tamper guard degrades release playback when the signing certificate differs.

### Versioning

Default format **`YYYY.MM.DD-HHMM`** (full date + time), generated at build time;
override with `-v`. The in-app updater compares these stamps.

### Release notes

GitHub already prints the release **title** above the body, so the notes body
must **not** repeat it. Start the body directly with the summary sentence, with
no `## Bitstream <version>` heading, or the title shows up twice on the page.

## Project structure

```text
app/src/main/java/com/bitstream/app/
  BitstreamApp.kt          Application: starts the engine
  MainActivity.kt          root Compose, navigation, locale, updater host
  data/                    models and local stores (watch, list, prefs)
  engine/                  sync, search, link resolution, subtitles, updater
  ui/glass/                vendored liquid-glass engine (Kyant0/backdrop)
  ui/components/           design system primitives + skeletons
  ui/i18n/                 34 languages (English default, in-app override)
  ui/navigation/           tab + overlay navigator
  ui/screens/              onboarding, home, search, detail, player, library,
                           providers, settings, update
  ui/theme/                color, type, shape, motion

app/src/main/java/com/lagradost/cloudstream3/
  plugins/                 extension loader + registry (host compatibility)
  syncproviders/ utils/    compatibility stubs for extensions

app/src/main/assets/plugins/   bundled default extensions (.cs3)
library/                       vendored CloudStream extension API (GPL-3.0)
scripts/build.sh               smart build script
assets/readme/                 README visuals
```

## Community and support

Bitstream is **free and ad-free**. If it helps you, you can support development
on **[Saweria](https://saweria.co/noticesa)**; the same link is in the app under
Settings and About.

<p align="center">
  <a href="https://itswill00.github.io/bitstream"><img alt="Project site" src="https://img.shields.io/badge/Project%20site-Visit-5B8CFF?style=flat-square"></a>
  <a href="https://t.me/bitstreamapp"><img alt="Telegram channel" src="https://img.shields.io/badge/Telegram-Channel-22D3EE?style=flat-square&logo=telegram&logoColor=white"></a>
  <a href="https://t.me/bitstreamsupport"><img alt="Telegram support" src="https://img.shields.io/badge/Telegram-Support-A78BFA?style=flat-square&logo=telegram&logoColor=white"></a>
  <a href="https://saweria.co/noticesa"><img alt="Support on Saweria" src="https://img.shields.io/badge/Support-Saweria-5B8CFF?style=flat-square"></a>
</p>

## Credits

| Project | Role | License |
|:--|:--|:--|
| **[BitChord](https://github.com/kushagrasinghx/BitChord)** | The liquid-glass UI idea this app builds on; this implementation is independent and uses Kyant0/backdrop. | GPL-3.0 |
| **[CloudStream](https://github.com/recloudstream/cloudstream)** | Extension API and compatible extensions. | GPL-3.0 |
| **[Kyant0/backdrop](https://github.com/Kyant0/backdrop)** | Liquid-glass engine, vendored under `com.bitstream.app.ui.glass`. | Apache-2.0 |
| **[AndroidX Media3](https://github.com/androidx/media)** | ExoPlayer and the offline download machinery. | Apache-2.0 |
| **Community repositories** | The video providers themselves. | Their own licenses |

See [`NOTICE.md`](NOTICE.md) for the full list of runtime dependencies and their
licenses.

### Contributors

- **itswill00** - maintainer and developer.
- **OpenCode assistant** - engineering support: implementation, review and
  tooling during development.

Credit also goes to the maintainers of every dependency listed in `NOTICE.md`
and to the community extension authors whose providers make the app useful.

## Disclaimer

Bitstream ships **no media sources**. Video content comes from third-party
extensions installed at runtime; their code and content are the responsibility of
their authors. Bitstream is not affiliated with CloudStream or any extension
author. Distribute via sideload / your own release APKs, not the Play Store.

<details>
<summary><strong>Why Play Protect may warn about the APK</strong></summary>

On first install Android Play Protect sometimes shows a warning that Bitstream
is an unrecognized or harmful app. A warning can appear on a new build even when
the previous release installed cleanly: Play Protect evaluates each APK hash,
and every release is a new hash. This is expected for any sideloaded app that
loads third-party code at runtime, and it is not a sign the APK is malware:

- **Bitstream loads `.cs3` extensions at runtime** (`PathClassLoader`). This is
  how CloudStream extensions work, and it is also the exact pattern Play Protect
  uses to recognise "apps that download and run code". Any extension-based player
  trips it, CloudStream included.
- **The APK installs itself** through the in-app updater, so it declares
  `REQUEST_INSTALL_PACKAGES`. Apps that can install APKs are scanned more
  strictly.
- **Plain HTTP is allowed** (`usesCleartextTraffic="true"`) because some providers
  serve streams over `http://`.

None of this means the app is malicious. The signature is a single, consistent
release key (APK Signature Scheme v2 and v3), the build is not debuggable, and the
source is public under GPL-3.0.

What to do when the warning appears:

1. Tap **More details** and read why Play Protect flagged it.
2. If it says **Play Protect hasn't seen this app before** or **App scan
   recommended**, tap **Scan app**, then install. This is normal for a new APK
   hash and can reappear on every release.
3. If it says **Harmful app blocked**, leave Play Protect on, verify the APK
   SHA-256 from the release page, and file an appeal. Do not ask users to disable
   Play Protect.
4. If it says the app is from an **unverified developer**, the package needs to
   be registered in Android's developer verification console. See
   [`docs/developer-verification.md`](docs/developer-verification.md).
5. You may also need to allow "Install unknown apps" for the app you are
   installing from (file manager or browser).

Verify the APK signature yourself before installing:

```bash
apksigner verify --print-certs bitstream-<version>-release.apk
```

The certificate should match the one listed in the release notes.

If you believe a harmful-app warning is a false positive, submit an appeal to
Google:

- **Play Protect appeal form**:
  https://support.google.com/googleplay/android-developer/contact/protectappeals
- Include the APK's SHA-256, the release notes link, and a pointer to this
  repository so the reviewer can verify the app is open source.
  A ready-to-paste appeal is in [`docs/play-protect-appeal.md`](docs/play-protect-appeal.md).

</details>

## License

[GPL-3.0](LICENSE). The `library/` module is derived from CloudStream under the
same license; all upstream notices are retained.

<p align="center">
  <sub>Built with Kotlin, Jetpack Compose and Media3. If Bitstream is useful to you, consider giving the repository a star.</sub>
</p>
