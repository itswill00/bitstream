# Changelog

All notable changes to this project are documented here.
Version format: `YYYY.MM.DD-HHMM` (full date + time).

## Unreleased

### Added
- Host-compatibility layer for extensions: `CloudStreamApp`, `CommonActivity`,
  `MainActivity`, `CloudflareKiller`, `WebViewResolver`, `DataStore`, `Event`,
  `UiText`, `SyncAPI`, `SyncRepo`, `AuthUser`, `AccountManager`, `AniListApi`.
- Bundled default providers in `assets/plugins/` (MegaProvider + StreamPlay) so
  they install deterministically on first launch.
- In-app engine log (Settings) for diagnosing plugin loading.
- i18n: English (default) and Bahasa Indonesia, with a runtime language switch.
- Micro-interactions: press-scale buttons, animated bottom navigation.
- Shimmer skeletons for loading states.
- Crossfade route transitions.
- Working share / add-to-list actions.

### Fixed
- Double status-bar inset that pushed the top header down.
- Providers failing to register because host classes were missing.

## 2026.12.10-2152 — Initial public build

### Added
- Bitstream app (Kotlin + Jetpack Compose, Material 3, dark-first).
- Design system, navigation, onboarding, home, search, detail, player, settings.
- CloudStream extension engine (repository registry + plugin loader).
- Prebuilt megarepo and automatic provider install.
- Live provider search, live detail, ExoPlayer playback.
- Smart build script (incremental by default, date-time versioning).