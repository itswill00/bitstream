# Android TV support

Bitstream ships one adaptive APK. Phones keep the existing touch UI; Android TV
devices get a dedicated 10-foot shell, D-pad navigation and remote-first player
controls while sharing the engine, stores, subtitles and playback core.

## Goals

- Install and launch from the Android TV launcher with a proper banner.
- Reach every core flow with a standard remote: browse, search, detail, play,
  subtitles, audio, sources, episodes, providers and settings.
- Stay responsive on low-end TV boxes with 1 to 2 GB of RAM.
- Keep the phone experience unchanged and keep the build at zero Kotlin compiler
  and dex guard warnings.

## Non-goals for the first pass

- No separate TV application id or TV flavor.
- No phone companion app, voice search or TV launcher Watch Next integration yet.
- No touch emulation and no remote pointer.

## Device detection

TV mode is decided once at the Compose root from the platform:

- `UiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION`, or
- `PackageManager.FEATURE_LEANBACK` is present.

Layout must branch on this explicit TV flag, not on window size. A 1080p TV is
about 960 dp wide in landscape, which looks like a large phone to the existing
`BitWindow` breakpoints.

## Architecture

- `ui/tv/` holds TV-only composables: shell, navigation rail, focus primitives,
  cards, dialogs and the TV player controls.
- `ui/tv/TvFocus.kt` provides the shared focus visuals and focus restoration
  helpers. Every interactive TV element must show a clear focus ring and scale.
- `ui/tv/TvShell.kt` wraps the route destination with a left navigation rail and
  owns TV back behavior.
- `MainActivity` keeps one navigator and one route tree. TV mode swaps the
  navigation chrome, disables predictive back and glass effects, and passes the
  same routes to the existing screens until a screen has a TV layout.
- Engine and data layers are shared. TV-specific code reads the same
  `WatchStore`, `WatchlistStore`, `ProviderPrefs`, `InterfacePrefs` and subtitle
  stores.

## Navigation map

- Left rail: Home, Search, Library, Sources, Settings.
- Focus starts on the first item of the active page. Returning from a pushed page
  restores focus to the element that opened it.
- Back: close the top dialog or sheet first, then pop the overlay stack, then
  return to the previous tab, then exit with a double-back guard on Home.
- D-pad center activates. Long press opens the context action sheet where the
  phone UI uses long press. Menu or play/pause keys do not navigate tabs.

## Remote key map

| Key | Browse and detail | Player |
| --- | --- | --- |
| D-pad center | Activate focused item | Play/pause when controls are hidden; activate focused control when shown |
| D-pad left/right | Move focus | Seek back/forward; hold repeats faster |
| D-pad up/down | Move focus | Move focus inside controls or open panels |
| Back | Close sheet, then pop page | Close panel, then hide controls, then leave player |
| Media play/pause | No-op | Toggle playback |
| Media next/previous | No-op | Next/previous episode when available |
| Media rewind/forward | No-op | Seek back/forward |

Any remote key while the player controls are hidden reveals them. Controls hide
again after the configured timeout only when no panel is open and focus is not
inside the controls.

## Screen inventory

| Area | Phone implementation | TV plan |
| --- | --- | --- |
| Shell | Glass bottom bar or landscape rail | Dedicated left rail with focusable tabs |
| Home | Auto-advancing 3D hero and touch rows | Static focused featured card, poster rows, explicit refresh |
| Search | Touch field, chips, grid | Focusable field with remote keyboard, recent queries, grid |
| Library | Selection and swipe actions | Focusable tabs, grid, action dialog |
| Detail | Hero, chips, episodes, sources | Focusable primary action, episode and source pickers |
| Settings | Scroll column and sheets | Focusable rows, switches, selectors and dialogs |
| Providers | Toggle rows | Focusable toggle rows with search |
| Onboarding | Multi-step touch flow | Short TV flow with auto-installed providers |
| Player | Touch gestures and bottom sheets | Remote controls overlay and focusable panels |

## Player rules

- Keep the single ExoPlayer and existing source, quality and episode switching.
- Keep subtitle invariants: delay is per title, positive means earlier, side
  loaded tracks use the Compose overlay, and the sync screen stays left/right.
- Disable touch gestures, PiP and forced landscape orientation on TV. Smooth
  Motion is debug-only and stays disabled on TV, which is already landscape and
  does not need GPU frame interpolation.
- Controls use large 10-foot targets, a visible focus ring and readable contrast
  at 3 meters.

## Performance rules

- Glass and backdrop blur are disabled on TV through `GlassPolicy`.
- No auto-rotating carousel, parallax or long decorative transitions on TV.
- Use flat surfaces, static gradients and short fades.
- Keep lists lazy and avoid loading full detail payloads for every poster.

## Build naming

TV hand-off and TV test APKs use a distinct filename so they are never confused
with the regular phone/adaptive APK:

```bash
scripts/build.sh -t release -s -u --tv
# -> dist/bitstream-tv-<version>-release.apk
```

Release builds with `--tv` keep the same tag on every ABI variant:
`bitstream-tv-<version>-<abi>-release.apk` and
`bitstream-tv-<version>-release.apk`. Do not publish a TV build under the plain
`bitstream-*` name. The official adaptive release stays on the standard names
so the in-app updater keeps matching its assets.

## Testing

### Unit tests

- TV detection from UI mode and leanback feature.
- Remote key to player action mapping.
- Focus order helpers where logic is not tied to the Android view tree.

### Emulator and device matrix

- Android TV API 30 and API 34 emulator if x86_64 is enabled for debug builds.
- Real Android TV or box on ARM when available, at 720p and 1080p.
- Low RAM device or emulator with 1.5 GB RAM.
- Remote input through `adb shell input keyevent KEYCODE_DPAD_*`.
- Phone regression pass on portrait and landscape.

### Manual checklist

- Launch from the TV launcher and from `adb shell am start`.
- Browse Home rows and reach every rail tab with D-pad only.
- Open detail, switch episode, pick source, start playback and exit cleanly.
- Pause, seek, change audio track, open subtitles, adjust delay and pick a source.
- Toggle providers, edit a text setting with the remote keyboard, sign in to
  Trakt with the displayed code and run a backup export.
- Check overscan margins, focus visibility and text size from a couch distance.
- Confirm the phone UI is unchanged and unit tests pass.
