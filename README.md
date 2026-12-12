<p align="center">
  <img src="assets/logo.png" alt="Bitstream logo" width="128">
</p>

<h1 align="center">Bitstream</h1>

<p align="center">
  <strong>A modern, extension-based Android media center and a CloudStream alternative.</strong><br>
  Install the APK, pick the providers you want, and start watching. No repository setup, no manual plugin hunting.<br>
  <sub>Runs CloudStream <code>.cs3</code> extensions. Android 6.0+. Free and open source (GPL-3.0).</sub>
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android-22D3EE" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-5B8CFF" />
  <img alt="License" src="https://img.shields.io/badge/license-GPL--3.0-A78BFA" />
  <a href="https://github.com/itswill00/bitstream/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/itswill00/bitstream?label=download" /></a>
</p>

## Download

Grab the latest signed APK from **[Releases](https://github.com/itswill00/bitstream/releases/latest)**
(`bitstream-<version>-release.apk`), then allow installation from unknown sources
when Android asks.

🌐 **[Project site](https://itswill00.github.io/bitstream)** · 💬 **[Telegram](https://t.me/bitstreamapp)**

- **Android 6.0+** (API 23). The liquid-glass blur needs **Android 12+**; older
  devices get a solid fallback.
- The app can **update itself** from GitHub Releases (Settings → Check for updates).
- Prefer automatic updates? Track the repo with
  **[Obtainium](https://github.com/ImranR98/Obtainium)** by adding
  `https://github.com/itswill00/bitstream` as a source.

## Highlights

**Zero setup**
- A community **megarepo** is planted and a broad set of providers is installed on
  first sync. You only choose **which providers to use** (toggle on/off); the rest
  stay available in the catalog.
- Existing **CloudStream `.cs3` extensions** keep working through a vendored
  extension API and a host-compatibility layer.

**Interface**
- Five-tab layout: **Home · Search · Library · Sources · Settings**.
- **Liquid-glass floating navigation** (real backdrop blur and refraction, with a
  graceful fallback).
- Home opens with an **auto-advancing hero**, followed by **Continue watching** and
  provider shelves.
- **Library** with continue-watching and a personal **My list** (bookmarks).
- Shimmer skeletons that mirror the real layouts.
- **34 languages**, following the system by default with an in-app picker
  (Settings → App language).

**Player**
- ExoPlayer (Media3) with HLS/DASH.
- **Gestures**: double-tap sides to seek ±10s, double-tap center to play/pause,
  drag to seek with a live preview, swipe for brightness/volume with a HUD,
  long-press for a temporary 2× speed boost, plus a **lock** control.
- Auto-landscape, immersive controls, and a **resolution indicator**.
- **Lock-screen and notification controls** through a media session, a player
  orientation setting, and **play-in-another-app** hand-off.
- **Switch source and quality while watching**, without losing your position.
- **Episodes** are marked as watched or in-progress on the detail page, and the
  next one is preloaded near the end.
- **Subtitles**: track picker (side-loaded + embedded), separate **subtitle style**
  screen (size, color, outline, background, bold, position) and **sync** offset
  (millisecond steps, "earlier/later"), applied live.

**Settings**
- Engine status, provider management, player options.
- **App language** picker and **Backup & restore** (export/import a JSON file).
- **Data & storage**: clear history, searches, cache and list.
- **About** screen with developer card, credits and disclaimer.
- **In-app updater** with changelog, download progress and skip-version support.

## First run

1. Open the app. The engine loads bundled extensions and syncs the planted repo.
2. Go to **Sources** and enable the providers you like (or install more from
   **Available**).
3. Search or browse Home, open a title, pick a source, and play.

> The first sync can take a little while while it downloads plugins; bundled
> providers are already usable during that time.

## Build from source

Requirements: **JDK 17**, **Android SDK** (`compileSdk 37`), and `ANDROID_HOME` set.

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

- `bitstream-<version>-arm64-v8a-release.apk` (64-bit ARM)
- `bitstream-<version>-armeabi-v7a-release.apk` (32-bit ARM)
- `bitstream-<version>-release.apk` (universal, contains every ABI)

The in-app updater reads the release assets and picks the APK matching the
device's `Build.SUPPORTED_ABIS`, falling back to the universal APK.

Signing is read from `$BITSTREAM_KEYSTORE` / `$BITSTREAM_KEY_ALIAS` /
`$BITSTREAM_KEY_PASS` (or `~/.bitstream-keys/bitstream-release.jks`), and is never
committed. Add your own keystore to build release APKs.

### Versioning

Default format **`YYYY.MM.DD-HHMM`** (full date + time), generated at build time;
override with `-v`. The in-app updater compares these stamps.

### Release notes

GitHub already prints the release **title** above the body, so the notes body
must **not** repeat it. Start the body directly with the summary sentence, with
no `## Bitstream <version>` heading, or the title shows up twice on the page.

## Project structure

```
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
  ui/theme/                color, type, shape

app/src/main/java/com/lagradost/cloudstream3/
  plugins/                 extension loader + registry (host compatibility)
  syncproviders/ utils/    compatibility stubs for extensions

app/src/main/assets/plugins/   bundled default extensions (.cs3)
library/                       vendored CloudStream extension API (GPL-3.0)
scripts/build.sh               smart build script
```

## Support

Bitstream is **free and ad-free**. If it helps you, you can support development
on **[Sociabuzz](https://sociabuzz.com/noticesa/tribe)**; the same link is in the
app under Settings and About.

## Credits

- **[BitChord](https://github.com/kushagrasinghx/BitChord)**: the liquid-glass UI
  idea this app builds on (GPL-3.0; this implementation is independent and uses
  Kyant0/backdrop).
- **[CloudStream](https://github.com/recloudstream/cloudstream)**: extension API
  and compatible extensions (GPL-3.0).
- **[Kyant0/backdrop](https://github.com/Kyant0/backdrop)**: liquid-glass engine
  (Apache-2.0), vendored under `com.bitstream.app.ui.glass`.
- **Community repositories**: the video providers themselves.
- **[AndroidX Media3](https://github.com/androidx/media)**: ExoPlayer and the
  offline download machinery.

See [`NOTICE.md`](NOTICE.md) for the full list of runtime dependencies and their
licenses.

## Contributors

- **itswill00** — maintainer and developer.
- **OpenCode assistant** — engineering support: implementation, review and
  tooling during development.

Credit also goes to the maintainers of every dependency listed in `NOTICE.md`
and to the community extension authors whose providers make the app useful.

## Disclaimer

Bitstream ships **no media sources**. Video content comes from third-party
extensions installed at runtime; their code and content are the responsibility of
their authors. Bitstream is not affiliated with CloudStream or any extension
author. Distribute via sideload / your own release APKs, not the Play Store.

## Why Play Protect may warn about the APK

On first install Android Play Protect sometimes shows a warning that Bitstream
is an unrecognized or harmful app. This is expected for any sideloaded app that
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
release key (v1 + v2 + v3), the build is not debuggable, and the source is public
under GPL-3.0.

What to do when the warning appears:

1. Tap **More details** and read why Play Protect flagged it.
2. Tap **Install anyway** / **Allow anyway** to continue. You may also need to
   allow "Install unknown apps" for the app you are installing from (file manager
   or browser).
3. If Play Protect blocks it outright, install from a source you trust and review
   the APK signature yourself:
   ```bash
   apksigner verify --print-certs bitstream-<version>-release.apk
   ```
   The certificate should match the one listed in the release notes.

If you believe the warning is a false positive, submit an appeal to Google:

- **Play Protect appeal form**:
  https://support.google.com/googleplay/android-developer/contact/protectappeals
- Include the APK's SHA-256, the release notes link, and a pointer to this
  repository so the reviewer can verify the app is open source.
  A ready-to-paste appeal is in [`docs/play-protect-appeal.md`](docs/play-protect-appeal.md).

## License

[GPL-3.0](LICENSE). The `library/` module is derived from CloudStream under the
same license; all upstream notices are retained.