# Bitstream

**Bitstream** is an Android media center that works **out of the box** — no
manual repository setup. Install the APK, open it, start watching.

<p align="left"><img src="https://img.shields.io/badge/status-testing-22D3EE" /> <img src="https://img.shields.io/badge/license-GPL--3.0-5B8CFF" /></p>

## Features

- **Zero setup** — the community **megarepo** ships preconfigured and is non-removable.
- **Providers ready on first launch** — the engine installs `MegaProvider` and `StreamPlay` automatically.
- **CloudStream extension compatible** — uses the official CloudStream `library`, so existing `.cs3` extensions keep working.
- **Custom UI/UX** — Kotlin + Jetpack Compose, Material 3, dark-first, fluid animations.
- **i18n** — English (default) and Bahasa Indonesia with a runtime language switch.
- **Modern player** — ExoPlayer (Media3) with HLS/DASH.
- **Live provider data** — cross-provider search, real detail pages, episode lists, link resolution.

## Build

All builds go through one smart script. **Dirty / incremental builds are the
default** (Gradle daemon + build cache, so they are fast).

```bash
# Incremental debug build
scripts/build.sh

# Incremental release build + auto-sign (when a keystore exists)
scripts/build.sh -t release

# Explicit version (format: YYYY.MM.DD-HHMM)
scripts/build.sh -t release -v 2026.12.10-2230 -s

# Build then install on a connected device
scripts/build.sh -i

# Other options
scripts/build.sh --config-cache    # enable Gradle configuration cache
scripts/build.sh --clean           # explicit clean build (slower, opt-in)
```

Output goes to `dist/bitstream-<version>-<type>.apk`.

### Versioning

Default format: **`YYYY.MM.DD-HHMM`** (full date + time), generated at build
time. Override it with `-v`.

## Structure

```
app/src/main/java/com/bitstream/app/
  BitstreamApp.kt        # Application: starts the engine
  MainActivity.kt        # navigation, locale, root Compose
  data/                  # models and demo content
  engine/                # engine orchestration, live search, link resolution
  ui/i18n/               # English / Indonesian strings + language pref
  ui/theme/              # color, type, shape, theme
  ui/components/         # logo, buttons, poster cards, effects, bottom bar
  ui/screens/            # onboarding, home, search, detail, player, settings
  ui/navigation/         # saveable back stack

app/src/main/java/com/lagradost/cloudstream3/
  plugins/               # extension host compatibility (loader + registry)
  syncproviders/         # sync API compatibility stubs
  utils/                 # DataStore / Event / UiText compatibility
  network/               # CloudflareKiller / WebViewResolver stubs

app/src/main/assets/plugins/   # bundled default extensions (.cs3)
library/                       # vendored CloudStream extension API
scripts/build.sh               # smart build script
```

## Safety & legal

- Bitstream ships **no media sources**; providers are third-party extensions.
- Distribute via sideload / APK, not the Play Store.
- `library/` is derived from CloudStream (GPL-3.0) — see `LICENSE` and `NOTICE.md`.