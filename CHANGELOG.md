# Changelog

All notable changes to this project are documented here.
Version format: `YYYY.MM.DD-HHMM` (full date + time).

## [2027.01.02-1033](https://github.com/itswill00/bitstream/releases/tag/v2027.01.02-1033)

> **Release focus:** the issue #5 feature batch, a smarter player and more reliable sources,
> with fewer redundant requests and better extension management.
>
> **Full diff:** [v2026.12.27-1047...v2027.01.02-1033](https://github.com/itswill00/bitstream/compare/v2026.12.27-1047...v2027.01.02-1033)

### Added

- **Player audio and sources**: a preferred audio language setting with a searchable full
  language list, a Pick best source action that probes every server, episode thumbnails in the
  episode sheet, hold-play to open the stream in another player, and seek recovery when a
  stream restarts at 00:00.
  Commits: [`5730475`](https://github.com/itswill00/bitstream/commit/5730475),
  [`ad55e63`](https://github.com/itswill00/bitstream/commit/ad55e63),
  [`1e525a1`](https://github.com/itswill00/bitstream/commit/1e525a1),
  [`86dc7e2`](https://github.com/itswill00/bitstream/commit/86dc7e2),
  [`1244ffa`](https://github.com/itswill00/bitstream/commit/1244ffa)
- **Downloads**: a Download action on titles and episodes opens the source list in download
  mode, and Download with another app sends the stream link to FDM, ADM or similar.
  Commits: [`492c59d`](https://github.com/itswill00/bitstream/commit/492c59d),
  [`5f40311`](https://github.com/itswill00/bitstream/commit/5f40311)
- **Sources**: repository icons, a per-repository filter, bulk install and update mode,
  `owner/repo` shortcode input, and opening a repository's extensions from the Repositories
  dialog.
  Commits: [`d09f1fb`](https://github.com/itswill00/bitstream/commit/d09f1fb),
  [`3e64c27`](https://github.com/itswill00/bitstream/commit/3e64c27),
  [`f81c6df`](https://github.com/itswill00/bitstream/commit/f81c6df),
  [`5349fa9`](https://github.com/itswill00/bitstream/commit/5349fa9)
- **Search**: results grouped under their extension name and a Live filter for live channels.
  Commits: [`b3b4dd3`](https://github.com/itswill00/bitstream/commit/b3b4dd3),
  [`6ac2241`](https://github.com/itswill00/bitstream/commit/6ac2241)
- **Home**: pinned sources (long-press a source, quick-switch chips on Home), shortcuts to
  installed streaming apps with a show/hide switch.
  Commits: [`e2ddf0e`](https://github.com/itswill00/bitstream/commit/e2ddf0e),
  [`6f08160`](https://github.com/itswill00/bitstream/commit/6f08160),
  [`fb2a8c2`](https://github.com/itswill00/bitstream/commit/fb2a8c2),
  [`54bf7e8`](https://github.com/itswill00/bitstream/commit/54bf7e8)
- **Look and feel**: six accent color palettes in Interface settings and 4K/360p in the
  default quality choices.
  Commits: [`18f5ed5`](https://github.com/itswill00/bitstream/commit/18f5ed5),
  [`65ffedc`](https://github.com/itswill00/bitstream/commit/65ffedc)

### Fixed

- **Player**: the chosen audio track survives duplicate track keys and falls back to the
  preferred audio language when the saved track is absent; manual source reload re-probes
  every row.
  Commits: [`37780f9`](https://github.com/itswill00/bitstream/commit/37780f9),
  [`e4d5b4a`](https://github.com/itswill00/bitstream/commit/e4d5b4a),
  [`5e1b07c`](https://github.com/itswill00/bitstream/commit/5e1b07c)
- **Source health**: probes retry transient failures, ignore range rejection, measure speed
  without response latency, and show Fast/OK/Slow/Offline with a legend.
  Commits: [`9a9ca94`](https://github.com/itswill00/bitstream/commit/9a9ca94),
  [`89807e3`](https://github.com/itswill00/bitstream/commit/89807e3)

### Changed

- **Performance**: extension repositories fetch in parallel, Home feed requests are capped at
  eight at a time, progressive search sends results outside the lock, and the player source
  sheet is split out of PlayerScreen.
  Commits: [`84af49b`](https://github.com/itswill00/bitstream/commit/84af49b),
  [`8bae71a`](https://github.com/itswill00/bitstream/commit/8bae71a),
  [`e7c423f`](https://github.com/itswill00/bitstream/commit/e7c423f)
- **Settings and sources**: searchable full language pickers for audio and subtitles and
  installed-extension search by repository, name and language.
  Commits: [`4e4ed12`](https://github.com/itswill00/bitstream/commit/4e4ed12),
  [`eb724a9`](https://github.com/itswill00/bitstream/commit/eb724a9)

## [2026.12.27-1047](https://github.com/itswill00/bitstream/releases/tag/v2026.12.27-1047)

> **Release focus:** a redesigned player and a complete UI/UX audit across phone and TV, with
> subtitle, download, search and library improvements and fixes for every screen.
>
> **Full diff:** [v2026.12.22-1639...v2026.12.27-1047](https://github.com/itswill00/bitstream/compare/v2026.12.22-1639...v2026.12.27-1047)

### Added

- **Player controls**: the bottom bar is split into screen controls on the left and content
  controls on the right, and the settings gear is always visible with one sheet for everything
  that has no button. Smooth Motion is debug only.
  Commits: [`4df34c0`](https://github.com/itswill00/bitstream/commit/4df34c0),
  [`c9d59d7`](https://github.com/itswill00/bitstream/commit/c9d59d7)
- **Skip intro and credits**: aligned with CloudStream, with an IntroDb fallback for missing
  stamps, auto-skip that survives buffering, and the skip chip back whenever controls show.
  Commits: [`b792c52`](https://github.com/itswill00/bitstream/commit/b792c52),
  [`3bcb814`](https://github.com/itswill00/bitstream/commit/3bcb814)
- **Media notification**: shows artwork, the title and a seek bar, and a download notification
  names the title, opens Downloads, reports completion or failure and can be translated.
  Commits: [`2948528`](https://github.com/itswill00/bitstream/commit/2948528),
  [`a211781`](https://github.com/itswill00/bitstream/commit/a211781)
- **TV shell**: the current tab is remembered for Back and Left, focus returns to the poster or
  episode you left, sheets open on their first option, lists keep their scroll position, text
  fields wait for OK before opening the keyboard, and pages keep an overscan margin.

### Changed

- **Player**: simpler groups for controls and gestures, live badge and active marks on the TV
  overlay, captions and Skip kept clear of the TV controls, system bars stay hidden behind
  dialogs, PiP button and window stay in sync, and the chosen subtitle language carries to the
  next episode.
  Commits: [`03092fc`](https://github.com/itswill00/bitstream/commit/03092fc),
  [`40eddfe`](https://github.com/itswill00/bitstream/commit/40eddfe),
  [`9435e0d`](https://github.com/itswill00/bitstream/commit/9435e0d)
- **Downloads and Library**: finished downloads play like the title they came from with poster,
  episode info and watch history, a downloaded episode keeps its place in Continue watching, and
  removing a Continue watching title removes every saved copy.
  Commits: [`0da39a8`](https://github.com/itswill00/bitstream/commit/0da39a8),
  [`058df8c`](https://github.com/itswill00/bitstream/commit/058df8c),
  [`2dcefea`](https://github.com/itswill00/bitstream/commit/2dcefea)
- **Detail**: episodes play in watch order and continue after the last one, sort, synopsis and
  dub choice survive navigation, the season follows the episode just played, related titles gain
  long-press actions, and synopsis and genres use the app language.
  Commits: [`11d5ef5`](https://github.com/itswill00/bitstream/commit/11d5ef5),
  [`af19e61`](https://github.com/itswill00/bitstream/commit/af19e61),
  [`b0cf9c5`](https://github.com/itswill00/bitstream/commit/b0cf9c5)
- **Search**: results appear as each source answers, the genre picker puts sort first and keeps
  the genre across Movies and Series, a search from a title stays apart from the tab, and saved
  filters, failed sources and offline Stremio searches are handled honestly.
  Commits: [`80a9ede`](https://github.com/itswill00/bitstream/commit/80a9ede),
  [`8485461`](https://github.com/itswill00/bitstream/commit/8485461),
  [`bd00713`](https://github.com/itswill00/bitstream/commit/bd00713)
- **Sources**: a removed repository stays removed, an extension that fails to load is dropped,
  installs keep running after leaving the screen, installing updates only the affected rows, and
  a newly added repository shows its extensions at once.
  Commits: [`314ca26`](https://github.com/itswill00/bitstream/commit/314ca26),
  [`df9cfc0`](https://github.com/itswill00/bitstream/commit/df9cfc0),
  [`8b4ea72`](https://github.com/itswill00/bitstream/commit/8b4ea72)
- **Settings**: TV keeps the update options, search finds subtitle style, backup and About,
  logs open on the newest line, the GitHub bug report keeps the crash trace, and long values
  survive rotation and large text.
  Commits: [`6280409`](https://github.com/itswill00/bitstream/commit/6280409),
  [`1dcab87`](https://github.com/itswill00/bitstream/commit/1dcab87),
  [`40ea297`](https://github.com/itswill00/bitstream/commit/40ea297)
- **Indonesian and translations**: rewrote awkward Indonesian wording, fixed English plurals,
  localized durations, air dates and ratings, and corrected the app name and the Chinese label.
  Commit: [`4c4b2d7`](https://github.com/itswill00/bitstream/commit/4c4b2d7)
- **Performance**: lazy rows for cast and similar titles, cached TMDB matches, brushes reused per
  surface, background polling paused, and search keys folded once per list.

### Fixed

- **App**: popped pages start fresh again with no stale scroll, the saved state no longer grows
  past the system limit, a second Back is not lost, a new deep link works after the activity is
  restored, side navigation bars no longer cover content, and the TV focus ring fits every
  control.
  Commits: [`bf79db0`](https://github.com/itswill00/bitstream/commit/bf79db0),
  [`a333251`](https://github.com/itswill00/bitstream/commit/a333251),
  [`675d5b6`](https://github.com/itswill00/bitstream/commit/675d5b6)
- **Subtitles**: imported subtitles are named instead of numbered, the delay field accepts a
  minus, outlined captions are announced once, and playback resumes when no file picker exists.
  Commits: [`e5f2653`](https://github.com/itswill00/bitstream/commit/e5f2653),
  [`edd47f4`](https://github.com/itswill00/bitstream/commit/edd47f4),
  [`a2c2ac3`](https://github.com/itswill00/bitstream/commit/a2c2ac3)
- **Home**: the hero stays stable, tapping its artwork opens the title, offline and startup feed
  states are clear, wide artwork stays wide in See all, and a refresh can no longer page forever.
- **Accessibility and right-to-left**: posters and episodes are read once, headings and selected
  states are exposed, slider focus and focus return work with a remote, the swipe to remove and
  the folding rail follow right-to-left layouts, and the error colour is red.
  Commits: [`4c03ee0`](https://github.com/itswill00/bitstream/commit/4c03ee0),
  [`500f2b5`](https://github.com/itswill00/bitstream/commit/500f2b5),
  [`b6d8220`](https://github.com/itswill00/bitstream/commit/b6d8220)

## [2026.12.22-1639](https://github.com/itswill00/bitstream/releases/tag/v2026.12.22-1639)

> **Release focus:** a full audit pass across the player, security, storage,
> extensions and release builds, plus a fix that stops the Extensions tab
> reloading its catalog after every install.
>
> **Full diff:** [v2026.12.21-2206...v2026.12.22-1639](https://github.com/itswill00/bitstream/compare/v2026.12.21-2206...v2026.12.22-1639)

### Added

- **Storage panel**: Settings > Data & storage > Storage shows temporary cache
  split into posters, subtitles and other, plus offline downloads and free space.
  Clearing the cache keeps downloads, watch history, lists and settings.
  Commits: [`1858001`](https://github.com/itswill00/bitstream/commit/1858001),
  [`ca8d924`](https://github.com/itswill00/bitstream/commit/ca8d924)
- **Player diagnostics**: the playback error screen can copy a redacted report
  with device info, error code, message, stream URL and the recent app log. The
  one-time gesture guide can be replayed from Player settings.
  Commit: [`1858001`](https://github.com/itswill00/bitstream/commit/1858001)

### Changed

- **Player**: the settings gear is always visible, with quick speed, aspect,
  subtitle, quality and audio controls, scroll fades on the bottom bar, haptics,
  a remembered aspect mode, a responsive error screen and a denser compact
  landscape HUD. Offline downloads now keep the stream's Referer, Cookies and
  User-Agent.
  Commits: [`fdd577d`](https://github.com/itswill00/bitstream/commit/fdd577d),
  [`e3d0b4a`](https://github.com/itswill00/bitstream/commit/e3d0b4a),
  [`23a1d4f`](https://github.com/itswill00/bitstream/commit/23a1d4f),
  [`cd414d6`](https://github.com/itswill00/bitstream/commit/cd414d6)
- **Sources and extensions**: installing, updating or uninstalling one extension
  now updates only that row instead of reloading the whole catalog. A full reload
  still runs from Reload plugins, repository changes and failed-fetch retries.
  Commit: [`7313983`](https://github.com/itswill00/bitstream/commit/7313983)
- **Security**: WebView extractors reject SSL errors and lose file/content
  access, system logs are filtered per process and URL-redacted, backups use a
  strict allow-list, FileProvider is narrowed, backup import is capped, secrets
  fail closed, deep links are validated, updater URLs and sizes are checked, and
  repository/plugin downloads require HTTPS with size caps. Release signing now
  fails closed instead of falling back to an unsigned APK.
  Commits: [`d3cb60c`](https://github.com/itswill00/bitstream/commit/d3cb60c),
  [`01758c8`](https://github.com/itswill00/bitstream/commit/01758c8),
  [`3893e98`](https://github.com/itswill00/bitstream/commit/3893e98),
  [`1152303`](https://github.com/itswill00/bitstream/commit/1152303)
- **Engine**: plugin loading is serialized, sync stamps only successful default
  installs, the catalog picks the highest provider version, episode notifications
  baseline the first sighting, proxy DNS resolves off the main thread, Trakt and
  subtitle tokens reset when credentials change, and TMDB, Stremio, preview and
  resolver caches are bounded.
  Commits: [`1aa572c`](https://github.com/itswill00/bitstream/commit/1aa572c),
  [`55f6450`](https://github.com/itswill00/bitstream/commit/55f6450),
  [`a2782d0`](https://github.com/itswill00/bitstream/commit/a2782d0)
- **App**: navigation state survives recreation and process death, settings search
  has an empty state, onboarding respects the keyboard, and action rows, bug
  report previews, accessibility labels and RTL arrows are more robust.
  Commits: [`16c954d`](https://github.com/itswill00/bitstream/commit/16c954d),
  [`fd43873`](https://github.com/itswill00/bitstream/commit/fd43873),
  [`b1ab146`](https://github.com/itswill00/bitstream/commit/b1ab146)
- **Release builds**: stripped the VCS metadata AGP embeds and documented Play
  Protect warnings, appeals and Android developer verification.
  Commits: [`9f9de26`](https://github.com/itswill00/bitstream/commit/9f9de26),
  [`f963872`](https://github.com/itswill00/bitstream/commit/f963872)

### Fixed

- **Home**: duplicate Compose keys and a forced cache bypass after pull-to-refresh.
  Commit: [`55f6450`](https://github.com/itswill00/bitstream/commit/55f6450)
- **Search**: a stale genre query no longer covers a new search.
  Commit: [`166e218`](https://github.com/itswill00/bitstream/commit/166e218)
- **Extensions**: uninstall now resolves the real internal name and clears saved
  metadata, and plugin load failures no longer leave providers behind.
  Commit: [`1aa572c`](https://github.com/itswill00/bitstream/commit/1aa572c)
- **Playback**: subtitle tokens are reset with credentials, resolver cache races
  are fixed, and the preview retriever no longer leaks.
  Commits: [`55f6450`](https://github.com/itswill00/bitstream/commit/55f6450)

## [2026.12.21-2206](https://github.com/itswill00/bitstream/releases/tag/v2026.12.21-2206)

> **Release focus:** remove the movable button layout editor and restore the
> default player HUD, including the top-right settings gear.
>
> **Full diff:** [v2026.12.21-1910...v2026.12.21-2206](https://github.com/itswill00/bitstream/compare/v2026.12.21-1910...v2026.12.21-2206)

### Removed

- **Player layout editor**: revert the movable button layout editor and its
  Settings shortcut so the default player band is back, with the centered title
  and direct aspect cycling kept. Existing custom layout preferences are ignored.
  Commit: [`cd5617d`](https://github.com/itswill00/bitstream/commit/cd5617d)

## [2026.12.21-1910](https://github.com/itswill00/bitstream/releases/tag/v2026.12.21-1910)

> **Release focus:** fix CloudStream extensions that depend on AndroidX
> `PreferenceManager` and make extension load failures easier to diagnose.
>
> **Full diff:** [v2026.12.21-1645...v2026.12.21-1910](https://github.com/itswill00/bitstream/compare/v2026.12.21-1645...v2026.12.21-1910)

### Fixed

- **Extensions**: bundle `androidx.preference` so extensions that call
  `PreferenceManager` during load no longer fail with `NoClassDefFoundError`,
  and record a separate failure reason for every extension in the engine log.
  Commit: [`16472d6`](https://github.com/itswill00/bitstream/commit/16472d6)

## [2026.12.21-1645](https://github.com/itswill00/bitstream/releases/tag/v2026.12.21-1645)

> **Release focus:** Android TV support, Stremio addons, the full button layout
> editor, TMDB actor photos, a compact player settings pass and a broad release
> audit across security, networking, backups and localization.
>
> **Full diff:** [v2026.12.20-2055...v2026.12.21-1645](https://github.com/itswill00/bitstream/compare/v2026.12.20-2055...v2026.12.21-1645)

### Added

- **Android TV**: TV mode detection, a focusable navigation rail and home layout,
  a remote-first player overlay, focus rings on shared controls and TV entry
  points across onboarding and pushed pages.
  Commits: [`dc87024`](https://github.com/itswill00/bitstream/commit/dc87024), [`2a1dbd9`](https://github.com/itswill00/bitstream/commit/2a1dbd9), [`57bad7f`](https://github.com/itswill00/bitstream/commit/57bad7f), [`f45ccf6`](https://github.com/itswill00/bitstream/commit/f45ccf6), [`eab1778`](https://github.com/itswill00/bitstream/commit/eab1778), [`8dc1d38`](https://github.com/itswill00/bitstream/commit/8dc1d38), [`0109a45`](https://github.com/itswill00/bitstream/commit/0109a45)
- **Stremio addons**: install addons by manifest URL, aggregate catalog, meta and
  direct HTTP/HLS/DASH stream addons into one provider, fall back to TMDB meta
  when needed, and manage addons from Settings.
  Commits: [`65a1387`](https://github.com/itswill00/bitstream/commit/65a1387), [`fb321a5`](https://github.com/itswill00/bitstream/commit/fb321a5), [`39ec984`](https://github.com/itswill00/bitstream/commit/39ec984), [`a5269eb`](https://github.com/itswill00/bitstream/commit/a5269eb), [`71f1a45`](https://github.com/itswill00/bitstream/commit/71f1a45), [`dcf11a1`](https://github.com/itswill00/bitstream/commit/dcf11a1)
- **Button layout editor**: move, resize, snap, remap and show/hide every player
  control, including the resolution badge, from the player or Settings. The
  Settings editor opens in landscape and mirrors the real HUD.
  Commits: [`44135a0`](https://github.com/itswill00/bitstream/commit/44135a0), [`08ebd1a`](https://github.com/itswill00/bitstream/commit/08ebd1a), [`75d6816`](https://github.com/itswill00/bitstream/commit/75d6816), [`eb8dcc7`](https://github.com/itswill00/bitstream/commit/eb8dcc7), [`a0e785d`](https://github.com/itswill00/bitstream/commit/a0e785d), [`1be99ad`](https://github.com/itswill00/bitstream/commit/1be99ad), [`2e2f1e1`](https://github.com/itswill00/bitstream/commit/2e2f1e1), [`10d0b3f`](https://github.com/itswill00/bitstream/commit/10d0b3f), [`bdc4c3a`](https://github.com/itswill00/bitstream/commit/bdc4c3a)
- **TMDB metadata**: fill missing actor photos from TMDB, merge provider and
  TMDB cast, and add a Settings page for a custom v3 API key or v4 read token.
  Commits: [`2253a98`](https://github.com/itswill00/bitstream/commit/2253a98)
- **Compact player dialogs**: ExoPlayer-style settings submenus, compact speed,
  quality and sleep pickers, and a redesigned smooth motion sheet.
  Commits: [`53f6068`](https://github.com/itswill00/bitstream/commit/53f6068), [`b1b73ee`](https://github.com/itswill00/bitstream/commit/b1b73ee), [`607ede7`](https://github.com/itswill00/bitstream/commit/607ede7), [`ae3fb7e`](https://github.com/itswill00/bitstream/commit/ae3fb7e), [`9e28a9f`](https://github.com/itswill00/bitstream/commit/9e28a9f)
- **Indonesian translations**: completed all remaining strings across every
  bucket, including network diagnostics, Stremio, smooth motion and player layout.

### Changed

- **Player top band**: the title and source are centred on the full band width
  and only slide aside when a long title would touch the side controls. Aspect
  and zoom now cycle directly without a dialog.
  Commits: [`ee60888`](https://github.com/itswill00/bitstream/commit/ee60888), [`bdc4c3a`](https://github.com/itswill00/bitstream/commit/bdc4c3a)
- **Smooth motion**: clearly marked as experimental and unstable, with updated
  presets, comparison tools and picture tuning controls.
  Commits: [`e8b6121`](https://github.com/itswill00/bitstream/commit/e8b6121), [`607ede7`](https://github.com/itswill00/bitstream/commit/607ede7)
- **Sources**: language and content-type filters, readable language names,
  stable installed rows during updates, and fresh installed flags in the catalog
  cache.
  Commits: [`f4263d9`](https://github.com/itswill00/bitstream/commit/f4263d9), [`a7daa08`](https://github.com/itswill00/bitstream/commit/a7daa08), [`b7c8fb9`](https://github.com/itswill00/bitstream/commit/b7c8fb9), [`f5d9a7a`](https://github.com/itswill00/bitstream/commit/f5d9a7a)
- **Adaptive settings**: network, Stremio and playback settings use balanced
  columns on wide windows and compact landscape layouts.

### Fixed

- **Player**: resume saved episode progress before switching, avoid duplicate
  foreground notification updates, infer HLS/DASH from `.m3u` and `.mpd` URLs,
  and split the oversized `PlayerScreen` method below ART's compiler limit.
  Commits: [`4f23f55`](https://github.com/itswill00/bitstream/commit/4f23f55), [`6a217db`](https://github.com/itswill00/bitstream/commit/6a217db), [`b4470b0`](https://github.com/itswill00/bitstream/commit/b4470b0), [`9f1e717`](https://github.com/itswill00/bitstream/commit/9f1e717)
- **Detail and Library**: resume the saved episode directly, clear Continue
  watching when marking episodes watched, and match last-watched entries by
  provider and title.
  Commits: [`a6569ed`](https://github.com/itswill00/bitstream/commit/a6569ed), [`a34b34a`](https://github.com/itswill00/bitstream/commit/a34b34a), [`efbe539`](https://github.com/itswill00/bitstream/commit/efbe539), [`91c218d`](https://github.com/itswill00/bitstream/commit/91c218d)
- **Engine and network**: stop retrying the full default sync when only one
  provider is missing, propagate coroutine cancellation through repository,
  plugin, subtitle, TMDB and notification requests, and refresh provider lists
  after extension changes.
  Commits: [`47d8d6e`](https://github.com/itswill00/bitstream/commit/47d8d6e), [`14c6d32`](https://github.com/itswill00/bitstream/commit/14c6d32)
- **Security and backups**: redact stream URLs and proxy details from logs and
  crash reports, exclude TMDB and Stremio secrets from device backups, and
  include player layout and search filters in manual backups.
  Commits: [`7ac5fe3`](https://github.com/itswill00/bitstream/commit/7ac5fe3), [`11b8e0a`](https://github.com/itswill00/bitstream/commit/11b8e0a)
- **Settings and Home**: clear provider caches from the data tool, reset the
  OpenSubtitles key field on sign out, refresh restored interface state, and
  remove a duplicate Home pull-to-refresh trigger.
  Commits: [`c70fce7`](https://github.com/itswill00/bitstream/commit/c70fce7), [`d4aebbb`](https://github.com/itswill00/bitstream/commit/d4aebbb)

## [2026.12.20-2055](https://github.com/itswill00/bitstream/releases/tag/v2026.12.20-2055)

> **Release focus:** predictive back navigation, a richer Home hero, the
> optional support prompt, a full audio picker fix and a broad audit pass across
> playback, search, settings, networking and accessibility.
>
> **Full diff:** [v2026.12.19-1301...v2026.12.20-2055](https://github.com/itswill00/bitstream/compare/v2026.12.19-1301...v2026.12.20-2055)

### Added

- **Predictive back**: back gestures preview the destination page, follow the
  swipe with rounded corners and shadow, and return through previously visited
  tabs before Home.
  Commits: [`4cf8840`](https://github.com/itswill00/bitstream/commit/4cf8840), [`533e23e`](https://github.com/itswill00/bitstream/commit/533e23e), [`c73af3f`](https://github.com/itswill00/bitstream/commit/c73af3f), [`415340e`](https://github.com/itswill00/bitstream/commit/415340e), [`426bb03`](https://github.com/itswill00/bitstream/commit/426bb03), [`4d101c4`](https://github.com/itswill00/bitstream/commit/4d101c4)
- **Support prompt**: an optional, dismissible Saweria support dialog appears only
  after a title has been used for a few days and after three real playback
  sessions, with permanent opt-out and cooldown.
  Commits: [`34b6ee1`](https://github.com/itswill00/bitstream/commit/34b6ee1), [`0fd1321`](https://github.com/itswill00/bitstream/commit/0fd1321), [`8907ee5`](https://github.com/itswill00/bitstream/commit/8907ee5), [`3d5f70b`](https://github.com/itswill00/bitstream/commit/3d5f70b)

### Changed

- **Home hero**: the 3D carousel has stronger depth, artwork parallax, a floating
  foreground layer for the title and genre chips, and wider genre chip spacing.
  Commits: [`70bb7dd`](https://github.com/itswill00/bitstream/commit/70bb7dd), [`0563d4a`](https://github.com/itswill00/bitstream/commit/0563d4a), [`7f08085`](https://github.com/itswill00/bitstream/commit/7f08085)
- **Search and navigation**: search results stay alive across tab switches,
  partial results are retried cleanly, filters update during loading, category
  and genre retries keep loaded pages, and the nav bar resets correctly after
  overlays.
  Commits: [`0bdc23b`](https://github.com/itswill00/bitstream/commit/0bdc23b), [`6ecf3ba`](https://github.com/itswill00/bitstream/commit/6ecf3ba), [`f346645`](https://github.com/itswill00/bitstream/commit/f346645), [`85267d1`](https://github.com/itswill00/bitstream/commit/85267d1)
- **Settings and onboarding**: SubDL, Trakt device sign-in, proxy validation,
  backup file I/O, log refresh and onboarding provider installs now behave
  correctly across cancellation, invalid input and step changes.
  Commits: [`0f99ee4`](https://github.com/itswill00/bitstream/commit/0f99ee4), [`ecef37a`](https://github.com/itswill00/bitstream/commit/ecef37a), [`a8dcdb6`](https://github.com/itswill00/bitstream/commit/a8dcdb6), [`320abaf`](https://github.com/itswill00/bitstream/commit/320abaf), [`eda1153`](https://github.com/itswill00/bitstream/commit/eda1153), [`b8795ef`](https://github.com/itswill00/bitstream/commit/b8795ef)
- **Accessibility and polish**: settings rows are proper switches, nav tabs and
  chips expose selected state, notices are announced, text contrast and large
  font handling improved, pages stay above the keyboard, and detail pages keep
  their cached response while returning from playback.
  Commits: [`025ab02`](https://github.com/itswill00/bitstream/commit/025ab02), [`f346645`](https://github.com/itswill00/bitstream/commit/f346645), [`9c2bf97`](https://github.com/itswill00/bitstream/commit/9c2bf97)

### Fixed

- **Audio picker**: every audio track is listed and selectable, including
  duplicate labels and track IDs with numeric prefixes.
  Commit: [`9c4a9f8`](https://github.com/itswill00/bitstream/commit/9c4a9f8)
- **Playback**: pause works while buffering, player landscape layout uses the
  real window metrics, skip stamps reload per episode and duration, subtitle
  state resets correctly, gesture cancellation clears speed boost and previews,
  remembered subtitles survive cache pruning and stale progress writes cannot
  move playback backwards.
  Commits: [`f36ace4`](https://github.com/itswill00/bitstream/commit/f36ace4), [`63350ad`](https://github.com/itswill00/bitstream/commit/63350ad), [`1f82c67`](https://github.com/itswill00/bitstream/commit/1f82c67), [`0b45729`](https://github.com/itswill00/bitstream/commit/0b45729), [`776d535`](https://github.com/itswill00/bitstream/commit/776d535), [`834d98b`](https://github.com/itswill00/bitstream/commit/834d98b)
- **Engine and network**: provider searches time out instead of hanging, DoH and
  proxy settings reach posters and downloads, TMDB and Trakt attribution is
  safer, SubDL language codes match, audio processing is isolated per sink,
  sync retries partial failures, corrupt saved JSON no longer wipes other
  entries and probe/subtitle requests are bounded and cancellation-safe.
  Commits: [`8014722`](https://github.com/itswill00/bitstream/commit/8014722), [`9e19290`](https://github.com/itswill00/bitstream/commit/9e19290), [`cd91dd6`](https://github.com/itswill00/bitstream/commit/cd91dd6), [`f326ace`](https://github.com/itswill00/bitstream/commit/f326ace), [`88d1ec0`](https://github.com/itswill00/bitstream/commit/88d1ec0), [`891cbf5`](https://github.com/itswill00/bitstream/commit/891cbf5), [`8d402ec`](https://github.com/itswill00/bitstream/commit/8d402ec), [`27e9264`](https://github.com/itswill00/bitstream/commit/27e9264)
- **Build health**: cleared all Kotlin compiler warnings and kept both extras
  string buckets below the dex register limit warning threshold.
  Commits: [`39e83b1`](https://github.com/itswill00/bitstream/commit/39e83b1), [`7772efd`](https://github.com/itswill00/bitstream/commit/7772efd)

## [2026.12.19-1301](https://github.com/itswill00/bitstream/releases/tag/v2026.12.19-1301)

> **Release focus:** faster adaptive search, a tighter detail hero, smoother
> playback controls and a broad UI/UX pass across every page.
>
> **Full diff:** [v2026.12.19-0203...v2026.12.19-1301](https://github.com/itswill00/bitstream/compare/v2026.12.19-0203...v2026.12.19-1301)

### Added

- **Progressive search**: provider results stream in as they arrive, repeated
  queries hit a cache, concurrent provider searches are capped, and the result
  list updates in batches. Provider and type filters are remembered, recent
  queries stay out of history until they settle, and filter/recent strips adapt
  to phone width. Immediate submit and recent taps skip the debounce.
  Commits: [`d0cd1b9`](https://github.com/itswill00/bitstream/commit/d0cd1b9), [`8fc3e0e`](https://github.com/itswill00/bitstream/commit/8fc3e0e), [`bfa2776`](https://github.com/itswill00/bitstream/commit/bfa2776), [`8e4f2c5`](https://github.com/itswill00/bitstream/commit/8e4f2c5), [`5a146da`](https://github.com/itswill00/bitstream/commit/5a146da), [`23daf55`](https://github.com/itswill00/bitstream/commit/23daf55), [`6866185`](https://github.com/itswill00/bitstream/commit/6866185), [`fb373fe`](https://github.com/itswill00/bitstream/commit/fb373fe), [`a61be46`](https://github.com/itswill00/bitstream/commit/a61be46), [`85a8233`](https://github.com/itswill00/bitstream/commit/85a8233), [`405ebfd`](https://github.com/itswill00/bitstream/commit/405ebfd)
- **Playback and subtitle tools**: the sleep timer fades audio before pausing,
  auto subtitles prefer release-matching files, smooth motion skips sources
  already at the target rate, downloads support pause-all and resume-all, and
  settings search now matches labels inside Player, Smooth Motion, Subtitle,
  Online Subtitles, Interface, Network and Connections.
  Commits: [`829eff7`](https://github.com/itswill00/bitstream/commit/829eff7), [`5d75842`](https://github.com/itswill00/bitstream/commit/5d75842), [`d3231d6`](https://github.com/itswill00/bitstream/commit/d3231d6), [`f8acefc`](https://github.com/itswill00/bitstream/commit/f8acefc), [`816c00e`](https://github.com/itswill00/bitstream/commit/816c00e)

### Changed

- **Detail hero**: the portrait hero scales with the viewport, genre links and
  metadata sit together on the poster's bottom edge, and loading skeletons
  mirror the adaptive height.
  Commits: [`d479bcd`](https://github.com/itswill00/bitstream/commit/d479bcd), [`92b26c3`](https://github.com/itswill00/bitstream/commit/92b26c3), [`198eafe`](https://github.com/itswill00/bitstream/commit/198eafe)
- **Adaptive UI across pages**: Home and detail heroes and skeletons follow the
  viewport, compact landscape poster grids and search empty states are tighter,
  Logs content width is aligned, action sheets scroll on short windows, picker
  overlays and bottom sheets are capped and centred, forms use window metrics,
  and low-end devices reduce decorative motion.
  Commits: [`51205ff`](https://github.com/itswill00/bitstream/commit/51205ff), [`eb450d8`](https://github.com/itswill00/bitstream/commit/eb450d8), [`a746c66`](https://github.com/itswill00/bitstream/commit/a746c66), [`87725bb`](https://github.com/itswill00/bitstream/commit/87725bb), [`47b1f1d`](https://github.com/itswill00/bitstream/commit/47b1f1d), [`db479dc`](https://github.com/itswill00/bitstream/commit/db479dc), [`64f6163`](https://github.com/itswill00/bitstream/commit/64f6163), [`a6242b6`](https://github.com/itswill00/bitstream/commit/a6242b6), [`8311916`](https://github.com/itswill00/bitstream/commit/8311916), [`edb2977`](https://github.com/itswill00/bitstream/commit/edb2977), [`40c1957`](https://github.com/itswill00/bitstream/commit/40c1957), [`5af4fa8`](https://github.com/itswill00/bitstream/commit/5af4fa8)
- **Player and pickers**: smooth motion runs on the library
  `ComputeMotionEngine`, player state is grouped into holders for verifier
  safety, overlay offsets follow window height, subtitle sync stacks controls on
  narrow panels, split pickers shrink on narrow portrait windows, and sheet
  width caps now apply before filling the window.
  Commits: [`df6f54d`](https://github.com/itswill00/bitstream/commit/df6f54d), [`a42d3c8`](https://github.com/itswill00/bitstream/commit/a42d3c8), [`235d2cc`](https://github.com/itswill00/bitstream/commit/235d2cc), [`a04077d`](https://github.com/itswill00/bitstream/commit/a04077d), [`17a11ba`](https://github.com/itswill00/bitstream/commit/17a11ba), [`a7a6222`](https://github.com/itswill00/bitstream/commit/a7a6222), [`e37a0ce`](https://github.com/itswill00/bitstream/commit/e37a0ce), [`06280c7`](https://github.com/itswill00/bitstream/commit/06280c7), [`f9b9834`](https://github.com/itswill00/bitstream/commit/f9b9834), [`1670b44`](https://github.com/itswill00/bitstream/commit/1670b44)
- **Home and Library**: the provider picker moves into the top bar, the hero
  drops the provider chip, Library keeps grid scroll across Continue, List and
  Downloads, and compact landscape grid spacing is tighter.
  Commits: [`c53de89`](https://github.com/itswill00/bitstream/commit/c53de89), [`1c0fcc8`](https://github.com/itswill00/bitstream/commit/1c0fcc8), [`384e4c3`](https://github.com/itswill00/bitstream/commit/384e4c3)

### Fixed

- **Smooth motion stability**: restored and rebuilt playback on the library
  engine, fixing flicker, stutter and washed-out picture.
  Commits: [`df6f54d`](https://github.com/itswill00/bitstream/commit/df6f54d), [`a42d3c8`](https://github.com/itswill00/bitstream/commit/a42d3c8), [`235d2cc`](https://github.com/itswill00/bitstream/commit/235d2cc), [`a04077d`](https://github.com/itswill00/bitstream/commit/a04077d)
- **Search history**: half-typed debounced queries no longer fill recent
  searches. Commit: [`85a8233`](https://github.com/itswill00/bitstream/commit/85a8233)
- **Sheets and layout**: fixed width cap ordering so bottom sheets actually cap
  and centre on wide windows and portrait tablets, aligned pushed-page bottom
  clearance, and grouped detail metadata with genres at the poster bottom.
  Commits: [`64f6163`](https://github.com/itswill00/bitstream/commit/64f6163), [`f9b9834`](https://github.com/itswill00/bitstream/commit/f9b9834), [`1670b44`](https://github.com/itswill00/bitstream/commit/1670b44), [`40c1957`](https://github.com/itswill00/bitstream/commit/40c1957), [`198eafe`](https://github.com/itswill00/bitstream/commit/198eafe)

## [2026.12.19-0203](https://github.com/itswill00/bitstream/releases/tag/v2026.12.19-0203)

> **Release focus:** adaptive landscape polish, smoother playback tools, opt-in
> NSFW controls and a deep backend and UI audit.
>
> **Full diff:** [v2026.12.18-1048...v2026.12.19-0203](https://github.com/itswill00/bitstream/compare/v2026.12.18-1048...v2026.12.19-0203)

### Added

- **Adaptive landscape UI**: size-aware window metrics, a labelled vertical nav
  rail, two-pane detail pages, balanced settings masonry, compact search,
  detail, library and source headers, and landscape-safe sheets, pickers and
  dialogs.
  Commits: [`cbfe3a4`](https://github.com/itswill00/bitstream/commit/cbfe3a4), [`5671d69`](https://github.com/itswill00/bitstream/commit/5671d69), [`4dbf841`](https://github.com/itswill00/bitstream/commit/4dbf841), [`f006ec7`](https://github.com/itswill00/bitstream/commit/f006ec7), [`16bd3cc`](https://github.com/itswill00/bitstream/commit/16bd3cc), [`4c26eec`](https://github.com/itswill00/bitstream/commit/4c26eec), [`f6d947f`](https://github.com/itswill00/bitstream/commit/f6d947f), [`56cc200`](https://github.com/itswill00/bitstream/commit/56cc200), [`40b07af`](https://github.com/itswill00/bitstream/commit/40b07af), [`f8f0573`](https://github.com/itswill00/bitstream/commit/f8f0573), [`f20a321`](https://github.com/itswill00/bitstream/commit/f20a321), [`6737bb2`](https://github.com/itswill00/bitstream/commit/6737bb2), [`8bd0594`](https://github.com/itswill00/bitstream/commit/8bd0594), [`5e3679f`](https://github.com/itswill00/bitstream/commit/5e3679f), [`dafce5d`](https://github.com/itswill00/bitstream/commit/dafce5d), [`81f9ee0`](https://github.com/itswill00/bitstream/commit/81f9ee0), [`f261a94`](https://github.com/itswill00/bitstream/commit/f261a94), [`53614d1`](https://github.com/itswill00/bitstream/commit/53614d1), [`7b8fa84`](https://github.com/itswill00/bitstream/commit/7b8fa84), [`c88df50`](https://github.com/itswill00/bitstream/commit/c88df50)
- **Smooth motion control surface**: a CPU interpolation backend, FlowSync
  comparison tools, motion vectors, film shutter blend, picture tuning, live
  FPS chart, presets and expanded diagnostics.
  Commits: [`7c50cd1`](https://github.com/itswill00/bitstream/commit/7c50cd1), [`6718e60`](https://github.com/itswill00/bitstream/commit/6718e60), [`a1fa48f`](https://github.com/itswill00/bitstream/commit/a1fa48f), [`076955b`](https://github.com/itswill00/bitstream/commit/076955b), [`4650f1e`](https://github.com/itswill00/bitstream/commit/4650f1e)
- **Seek previews**: thumbnails now follow seek-bar drags and resolve HLS
  segments instead of relying on the old gesture path.
  Commits: [`e3ad512`](https://github.com/itswill00/bitstream/commit/e3ad512)
- **Network diagnostics and encrypted secrets**: live connection and traffic
  cards, timed DNS/DoH/HTTPS/download/proxy checks, and AES-GCM Keystore
  encryption for stored account credentials.
  Commits: [`396ae6d`](https://github.com/itswill00/bitstream/commit/396ae6d), [`cc385a8`](https://github.com/itswill00/bitstream/commit/cc385a8), [`614ef37`](https://github.com/itswill00/bitstream/commit/614ef37)
- **Opt-in NSFW controls**: a Settings switch hides adult providers and results
  across catalog, Home, Search, Detail, Library and history while off, syncs
  `enableAdult` to extensions, marks NSFW providers, and adds an 18+ genre
  bucket to Browse by genre.
  Commits: [`05131ca`](https://github.com/itswill00/bitstream/commit/05131ca), [`7f27345`](https://github.com/itswill00/bitstream/commit/7f27345)
- **Cached extension catalog**: Available Extensions now paints from a 30-minute
  in-memory cache and refreshes installed flags immediately.
  Commits: [`aa4af51`](https://github.com/itswill00/bitstream/commit/aa4af51)

### Changed

- **Home and detail**: the featured hero is a 3D carousel with a reset timer,
  Continue watching uses CloudStream-style poster cards, episode play state sits
  on the thumbnail, merged feeds drop duplicate rows, and Home/Search reuse the
  in-memory feed while the nav glass stays stable across transitions.
  Commits: [`55b8f5f`](https://github.com/itswill00/bitstream/commit/55b8f5f), [`ddbb418`](https://github.com/itswill00/bitstream/commit/ddbb418), [`b1747c5`](https://github.com/itswill00/bitstream/commit/b1747c5), [`53a3e42`](https://github.com/itswill00/bitstream/commit/53a3e42), [`f6ef413`](https://github.com/itswill00/bitstream/commit/f6ef413), [`00eca14`](https://github.com/itswill00/bitstream/commit/00eca14), [`e617d2d`](https://github.com/itswill00/bitstream/commit/e617d2d), [`6933c8e`](https://github.com/itswill00/bitstream/commit/6933c8e), [`f07e546`](https://github.com/itswill00/bitstream/commit/f07e546), [`73f72c5`](https://github.com/itswill00/bitstream/commit/73f72c5), [`0645fa2`](https://github.com/itswill00/bitstream/commit/0645fa2)
- **Player and player chrome**: playback stays edge to edge in landscape, the
  page stays portrait while the player rotates out, and Settings spacing was
  corrected.
  Commits: [`b1747c5`](https://github.com/itswill00/bitstream/commit/b1747c5), [`53a3e42`](https://github.com/itswill00/bitstream/commit/53a3e42), [`32712ac`](https://github.com/itswill00/bitstream/commit/32712ac)

### Fixed

- **Sources and extensions**: raw GitHub `refs/heads` and `refs/tags` repository
  URLs now resolve, GitHub blob/raw/tree links work, pasted inputs get a scheme
  when missing, concurrent repository writes are serialized, removed repositories
  unload their plugins, plugin downloads reject HTTP errors/HTML, write
  atomically and recover stale files, failed loads clean provider registrations,
  catalog and genre fetch failures show Retry, and bundled/default extensions
  refresh safely.
  Commits: [`1ccc61a`](https://github.com/itswill00/bitstream/commit/1ccc61a), [`a1e5f84`](https://github.com/itswill00/bitstream/commit/a1e5f84), [`67309df`](https://github.com/itswill00/bitstream/commit/67309df)
- **Playback**: episode switching resolves before swapping state, stale switch
  jobs are cancelled, final positions persist for episode progress, source
  prefetch makes auto-next-source work on the first failure, and paused media
  notifications stay available.
  Commits: [`46f39e6`](https://github.com/itswill00/bitstream/commit/46f39e6), [`a1e5f84`](https://github.com/itswill00/bitstream/commit/a1e5f84)
- **Subtitles**: signed subtitle URLs use the correct parser, sync-screen
  Earlier/Later buttons apply the right offset direction, duplicate cue keys no
  longer crash, uppercase changes re-parse embedded tracks, stale side-loaded
  cues clear, in-flight auto-downloads cannot overwrite a manual pick, open-ended
  cues do not resurface, and offline subtitle reads are bounded.
  Commits: [`46f39e6`](https://github.com/itswill00/bitstream/commit/46f39e6), [`a1e5f84`](https://github.com/itswill00/bitstream/commit/a1e5f84), [`2f29f09`](https://github.com/itswill00/bitstream/commit/2f29f09)
- **Browse and onboarding**: onboarding toggles address registered API names,
  the provider grid remains usable in compact landscape, Back steps through the
  wizard, Search and Category keep results and scroll across detail pages, list
  scroll resets on new queries/sorts, one-character searches work, dialogs cap
  and scroll on short screens and with the keyboard, and NSFW history/list items
  stay hidden while off.
  Commits: [`67309df`](https://github.com/itswill00/bitstream/commit/67309df), [`2f29f09`](https://github.com/itswill00/bitstream/commit/2f29f09)
- **Reliability, data and security**: DoH and proxy settings combine correctly,
  offline downloads use the current network client, backup restore reapplies
  runtime settings, local JSON stores serialize writes, update cancellation
  keeps previous APKs and reports results, preview cleanup waits for in-flight
  decodes, CPU motion no longer corrupts bright pixels, and the security and
  data stores remain consistent.
  Commits: [`a1e5f84`](https://github.com/itswill00/bitstream/commit/a1e5f84), [`2f29f09`](https://github.com/itswill00/bitstream/commit/2f29f09), [`46f39e6`](https://github.com/itswill00/bitstream/commit/46f39e6), [`67309df`](https://github.com/itswill00/bitstream/commit/67309df)

## [2026.12.18-1048](https://github.com/itswill00/bitstream/releases/tag/v2026.12.18-1048)

> **Release focus:** genre browsing in Search, restored page motion, and a full
> security and reliability audit.
>
> **Full diff:** [v2026.12.17-1633...v2026.12.18-1048](https://github.com/itswill00/bitstream/compare/v2026.12.17-1633...v2026.12.18-1048)

### Added

- **Genre browsing in Search**: pick a genre from a sheet with a Film/Series
  switch, Popular/Top Rated/Newest sort, a provider-match sheet, a Home shortcut
  and genre links on detail pages.
  Commits: [`55db5f6`](https://github.com/itswill00/bitstream/commit/55db5f674e71d7d38fb44c7e2da41efe138b4652), [`373cf60`](https://github.com/itswill00/bitstream/commit/373cf60d3df3e2c604c50e90d56d169ccc5b399c), [`18ecea0`](https://github.com/itswill00/bitstream/commit/18ecea066e5178f305acc4d60466d3611fcde589), [`9abce5c`](https://github.com/itswill00/bitstream/commit/9abce5cd5ecf4a839275c271364191e555830855), [`87909ae`](https://github.com/itswill00/bitstream/commit/87909aeaf30dc6e5579536d4edc3ae8c525a179c), [`de7b3f0`](https://github.com/itswill00/bitstream/commit/de7b3f06f7822a7216eaf706f63dddf867fd7a4b), [`ec16b71`](https://github.com/itswill00/bitstream/commit/ec16b7164df7ce1550f9f99c00bfd463273a1a6f), [`186231b`](https://github.com/itswill00/bitstream/commit/186231b2fbc23bb3f77d3668796c3c4b5ad8ac87), [`0201d16`](https://github.com/itswill00/bitstream/commit/0201d16b163c609737816c32bafcf8a83e4e356f), [`b721fdb`](https://github.com/itswill00/bitstream/commit/b721fdba1cf1a46d1af06d3d40658943e78153e5)
- **Recent searches**: wrap in a grid, can be removed one by one, and scroll
  together with Trending instead of covering it.
  Commits: [`e1579eb`](https://github.com/itswill00/bitstream/commit/e1579ebfcc12ea7f99491210314ee61e79312697), [`4a0de8b`](https://github.com/itswill00/bitstream/commit/4a0de8b44eb90a6fba02f4c7a8341311c88b4290)
- **Provider filter**: a bottom sheet for the provider list, with wrapping type
  chips.
  Commits: [`62c4218`](https://github.com/itswill00/bitstream/commit/62c4218f3afeb3ceeeb31f8269041336ed003bbe)
- **Collapsing bottom navigation**: a switch in Interface settings lets the nav
  bar tuck away while scrolling.
  Commits: [`3f3f6c5`](https://github.com/itswill00/bitstream/commit/3f3f6c51892510fa2e7e232065d4be2144a6f076)

### Changed

- **Page transitions**: tab switches and pushed pages animate again with a
  directional slide, depth and staggered fade; the glass backdrop now records
  only the incoming page, sheets leave back to their side, and PiP uses a source
  rect.
  Commits: [`8c38b1d`](https://github.com/itswill00/bitstream/commit/8c38b1d7cbda0b75092619c0c4f91b782b1ff0d6), [`e93cc6a`](https://github.com/itswill00/bitstream/commit/e93cc6aa821daaf49b69ae4076120c1f6496dd5c)
- **Search row**: compact header, thin capsule field and fixed-width genre pill,
  with a single-line placeholder.
  Commits: [`512d40d`](https://github.com/itswill00/bitstream/commit/512d40d908a93e7775ec1707ba4c1c296d63459d), [`54c7fd9`](https://github.com/itswill00/bitstream/commit/54c7fd9ccb7ec06b651866ad95fc83938ff3df40), [`05a9b4e`](https://github.com/itswill00/bitstream/commit/05a9b4eebe53441dc8e0de5ba6abd857a4bb462a), [`f64e197`](https://github.com/itswill00/bitstream/commit/f64e1974b60f9dce6033ec6a5311807e9cc98ee8), [`19de08d`](https://github.com/itswill00/bitstream/commit/19de08d5ffefc4b5bd4faeb95278680a5948b77c), [`408a4ae`](https://github.com/itswill00/bitstream/commit/408a4aeb1deea7d6a309ee9492006605d67e617f)
- **Bottom sheets**: tap the empty area above a sheet to dismiss it.
  Commits: [`de1159b`](https://github.com/itswill00/bitstream/commit/de1159b24d023b4f8297c55d513da6bd3b863cfd)
- **Performance and data**: serialized watch-progress writes, bounded provider
  feed cache, no one-second polling for paused downloads, primitive Compose
  state, and download-index reads moved off the main thread.
  Commits: [`83b7f3a`](https://github.com/itswill00/bitstream/commit/83b7f3a93f4f8afe4ceb47c0529d9a1c9321488a), [`a2e33ad`](https://github.com/itswill00/bitstream/commit/a2e33ad85d8d3359192381ff53db0d5a23fa2694), [`f472ec0`](https://github.com/itswill00/bitstream/commit/f472ec04869eada0487da0c58916b98735709f07), [`cc74686`](https://github.com/itswill00/bitstream/commit/cc74686e3fe52ff8aa6b080f853c066723c2944d)

### Fixed

- **Episode dates**: offset-less dates now use the device timezone instead of
  UTC.
  Commits: [`9c3cd0f`](https://github.com/itswill00/bitstream/commit/9c3cd0fdab6ecd3bc89e3c92feea3fb6bdd49dd5)
- **Token safety**: Trakt tokens and subtitle credentials are excluded from
  backup and device transfer, and login/token bodies and signed subtitle URLs
  stay out of the app log.
  Commits: [`58192db`](https://github.com/itswill00/bitstream/commit/58192dbb691c2cb0abe4dd36cba9bce6d07ace1f)
- **Subtitle handling**: downloads and local imports are capped at 8 MB, zip
  extraction is bounded, and cache file names are sanitized.
  Commits: [`fe834b3`](https://github.com/itswill00/bitstream/commit/fe834b3154500e294a9ec7b352c8200bf4b9732f), [`9fc2d49`](https://github.com/itswill00/bitstream/commit/9fc2d49aa2099cc420927f4c22e5e37d2ea457ac)
- **Extension updates**: a failed download or load restores the previous
  extension instead of leaving the source broken.
  Commits: [`c1a6778`](https://github.com/itswill00/bitstream/commit/c1a6778d416061f0e866f4741b892a053497c1e5)
- **Search, detail and settings**: provider counts refresh after source toggles,
  TMDB stills refresh for new seasons, SubDL passwords clear on sign-out,
  Android 7 opens app details for notifications, and missing share targets are
  handled.
  Commits: [`77a0e05`](https://github.com/itswill00/bitstream/commit/77a0e05011f8558625c2c39b7e3ae44a6c26d7ab), [`a7d0c64`](https://github.com/itswill00/bitstream/commit/a7d0c646a16c961c26acf05fe95b32e6a3de7c0d), [`c1c48c2`](https://github.com/itswill00/bitstream/commit/c1c48c2fa446f5649ad6aa8c5c73a1677a41ed86), [`fa6750a`](https://github.com/itswill00/bitstream/commit/fa6750aed7a7e675b13c8bebb265f17b6317ecc0), [`0f7d61b`](https://github.com/itswill00/bitstream/commit/0f7d61b3e8d1119a7e400feebc2dd4909471f9c4)
- **Genre picker contrast**: unselected chips now have a visible surface and
  outline, and the selected chip uses solid white with dark text.
  Commits: [`9d43121`](https://github.com/itswill00/bitstream/commit/9d4312195ff1c11fbda99b0a2bd6022c052e12ad)

### Docs and tooling

- Correct the Android baseline and translation coverage, enrich the README with
  visuals and diagrams, allow the changelog commit scope and drop a redundant
  updater null check.
  Commits: [`c4912f5`](https://github.com/itswill00/bitstream/commit/c4912f547cc14c46cabe77d39991ddffb98bd090), [`f870e30`](https://github.com/itswill00/bitstream/commit/f870e30f8706f7e714544aea6f9a51aa00871551), [`dc0f16f`](https://github.com/itswill00/bitstream/commit/dc0f16f20efa1d5c680bc3744c3f884c9a7c0db1), [`bec4d2b`](https://github.com/itswill00/bitstream/commit/bec4d2b6b1fef73834e8ae7e98bc07e52001ba6e)

## 2026.12.17-1633

### Added
- Every settings entry has its own icon on a frosted tile, and each group and
  page header has one too, so a settings page reads by shape as well as by
  label.
- The detail page shows the key art: a poster beside the title, or the title's
  own logo when the provider sends one, with the runtime, the airing status, the
  content rating, the rating and the genres on one compact line, plus the
  alternate anime title.
- The detail page also gained a trailer button, a Sub and Dub selector for
  anime, a "next episode airs in" line for ongoing series, a collapsible
  synopsis, an episode sort menu, and each episode's air date and rating.
- Related titles fall back to TMDB when the provider sends none; picking one
  runs a search, because the app has no TMDB provider to open.
- Picture in picture shows only the video, adds Play/Pause and Next as window
  actions, sizes itself to the video and subtitles to the window, and can enter
  on its own when you leave a playing video.
- Community skip data now includes AniSkip next to TheIntroDB.
- The seek bar can show a frame thumbnail while scrubbing (Settings, Player,
  Performance).
- A "prefer software decoding" switch for streams whose hardware decoder is
  broken.
- The source picker filters by resolution and shows whether a source answers and
  how fast.
- The chosen audio track is remembered per title, and the detail page can mark a
  whole range of episodes watched.

### Changed
- The poster size setting now drives the Home rows and the detail page's similar
  row, not only the grids.
- The settings hub is grouped into themed sections, and Player settings is split
  into Playback, Controls, Skip, Subtitles, Performance and Gestures.
- Home's Continue watching row uses a progress ring instead of the remaining
  time, the percentage and the age, and its hero action is labelled "Details".
- The detail metadata is one dense line instead of a row of chips, and the
  trailer is a compact button in the action row.
- Picker overlays draw edge to edge behind the system bars.

### Fixed
- The detail poster sits below the backdrop instead of under it, and the
  metadata no longer runs across the art.
- The Logs action row wraps instead of pushing Clear off the screen.
- The subtitle picker no longer crashes when a provider returns the same link
  twice.
- The resolution badge shows the real value instead of spinning, and the scrub
  thumbnail loads again.
- Picture in picture no longer reopens after the player is closed.
- Signing out of OpenSubtitles clears the saved credentials.
- A failed extension now reports why in the app log, and the tamper guard no
  longer reads a proc file that SELinux always denies.
- The Sources page is titled after the tab, and the resume notice reads as a
  status.
- Every info chip on the detail page has the same height.

## 2026.12.16-1504

### Added
- Long-press a poster on Home, Search, the category grid or the Library for
  quick actions: save to or remove from My list, share a `bitstream://` link, or
  remove a title from Continue watching.
- Auto-subtitles can fetch a track when the stream ships none. With the option
  on, the player searches the enabled providers once per stream, downloads the
  best match, attaches it, and reuses the file on the next open.
- Tap a cast member on the detail page to search for them.
- Picture in picture enters automatically on a swipe home while a video plays
  (Android 12+), shaped like the video.
- A "Check for updates automatically" switch in Settings, so background update
  checks can be turned off.
- Resume keeps the release year, so a resumed title matches the right subtitles
  and the right series for episode alerts.
- Backups include the Sources sort and filter choices.

### Changed
- Each screen keeps its scroll position when a detail page opens over it or the
  user switches tabs, and the Library remembers its sub-tab, search and sort.
- Empty and error states across Home, Search, the category grid, Sources,
  Library and onboarding share one component; onboarding's empty sources step
  offers Retry.
- The loading skeletons match the real grids (adaptive columns, hero height,
  card width), so content does not reflow when it lands.
- The subtitle download sheet leads its language chips with the user's
  preferred or device language.
- The smooth motion screens no longer describe the automatic step-down and
  thermal pause that were removed.

### Fixed
- The player error surface sits above the controls, so Retry and Try another
  source are reachable, and it copies and opens the stream that actually failed.
- A live or unknown-duration stream is no longer scrubbed to its start by the
  seek bar or a horizontal swipe, and shows LIVE instead of a fake progress.
- Episode alerts report every episode aired since the last one, each with its
  own notification, and resolve the series by year.
- Disconnecting Trakt and signing out of a subtitle provider ask first.
- The search header counts the enabled sources, not every registered provider;
  filtering to nothing and a failed trending load say so instead of showing a
  blank grid or an endless skeleton.
- A failed extension-catalog load says so and offers Retry instead of asking to
  add a repository.
- Detail and Library no longer print internal type names (`TvSeries`,
  `AnimeMovie`); the detail rating uses the same 0 to 10 scale as the cards.
- The episode picker numbers untitled episodes per season, and hints the
  long-press that marks one watched.
- Account sign-in errors are localized.
- The subtitle sync screen uses symmetric insets, its buttons and offset field
  have accessible names, and the picker lands on the active language.
- Icons-only player buttons have accessible names, and the notification
  permission is requested once.
- A subtitle link that is not a URL is rejected with a message.
- A failed Home refresh no longer wipes the last good cache.

## 2026.12.15-1816

### Changed
- The bottom bar's selection pill is one motion now: it condenses while it
  travels, opens its label once it has mostly arrived, and during a drag the
  label and the bright icon move with it instead of staying on the old tab.
- Every page change slides sideways: a tab change, a pushed detail page, a
  picker sheet and a setup step share one push, entering from the right when
  moving forward and from the left when going back. A centred card such as the
  gesture hints pops instead of sliding.
- Dialog and picker overlays arrive and leave as one surface: the dimmed page
  fades with the card, and a dismissal plays out instead of the window vanishing
  between frames.
- Press feedback is a scale and a dim, without the platform ripple on top of it.
- Selection colours on the season, segment, sort and search filter chips run on
  the same 180 ms curve, and a selected chip keeps its width.
- A notice crossfades its text when a second message replaces the first.

### Added
- Back has an order: it closes the page on top, goes Home from another tab, and
  only leaves the app after a second back inside two seconds. The first back
  shows a notice and a light haptic, so one edge swipe with gesture navigation
  no longer closes the app. Translated for Indonesian, Spanish, Portuguese and
  French.
- Shared motion tokens for the app's durations and springs.
- Unit tests for subtitle format detection and cue timing, and a dex register
  guard that runs on every build.

### Fixed
- The navigation pill no longer flashes a one pixel sliver before the tabs are
  measured.

## 2026.12.15-1304

### Added
- Smooth motion, optional GPU frame interpolation for 24-30 fps video: a chip in
  the player, a draggable live stats readout, and a dedicated Settings > Smooth
  motion page with the panel rate, the frame rate cap, the learned rate, the
  automatic step down and a stop-instead-of-stutter fallback.
- A player rebuilt around one bottom action bar and a settings gear, inspired by
  ExoPlayer and MX Player. The top band holds back, title, resolution, lock and
  the gear; the bottom band holds the seek bar, a centred action row and the
  contextual skip chip. The gear groups Playback, Tracks, Motion and Tools.
- Pinch to zoom the video from fit to 3x, with the factor in the centre HUD.
- External players now receive a formatted title (SxxExx, Exx or year), the
  request headers including Referer, and the current playback position.
- Trakt: device-code sign-in, an account store, scrobbling start, pause and stop,
  token refresh and an in-app scrobble switch.
- The Sources screen is rebuilt as Extensions, with sorting, filtering,
  multi-select, bulk uninstall, enable, disable and update, and an Extensions tab.
- A translation workbench, with Indonesian, Spanish, Portuguese and French at
  100% and the remaining languages falling back to English per key.
- Telegram community links in the app.

### Changed
- The player stats readout is a dense two-column monospace table instead of
  separate metric cards.
- Media3 is 1.11.0 and minSdk is 24, both required by the interpolation engine.
- While the player is open the display mode is locked to the engine target, at
  the panel's current resolution, so output and panel stay aligned.

### Fixed
- A player VerifyError on some devices: the back handler now lives in a small
  composable and the chrome is split into smaller ones, keeping the main method
  under ART's verification limits.
- Haptics: the app now declares VIBRATE, so the haptics switch actually vibrates.
- The duplicate smooth motion switch was removed from Player settings; the
  dedicated page is the single entry point.

### Performance
- Smooth motion steps 120 to 90 to 60 within about 1.5 s when the phone cannot
  hold the target, then stops instead of dropping frames, and remembers the rate
  the phone held so the next video starts there.

## 2026.12.14-2021

### Added
- Online subtitles now cover four providers instead of two: OpenSubtitles, SubDL
  (sign in to fetch a free API key, or paste one), SubSource and subtitles.website.
  Settings > Online subtitles is a card per provider with its own switch, status
  and credentials, and the player's download sheet searches every enabled provider
  at once, tagging each row with where it came from.
- Ratings on the poster, CloudStream style: a small score pill in the top-right
  corner, taken from the provider's score, with a Settings > Interface switch.
- The nav bar folds away while scrolling down and returns on the way up.
- The selected nav pill refracts the bar's own glass instead of a flat fill.
- Long titles fade out at the trailing edge instead of a hard ellipsis.
- The player header formats a series like CloudStream: Series "S1:E3" - Episode.
- Onboarding: liquid-glass Back and Continue buttons, and a search field on the
  provider step.
- Settings > Interface has an Effects switch for the liquid glass, off by default
  on low-end phones.

### Changed
- The app is written BitStream everywhere. The package and class names are
  unchanged.
- Sources are called Extensions now, and only the megarepo is pre-installed: the
  second, hardcoded repository and the bundled StreamPlay extension are gone.
- The dark theme pins every Material colour role and opts out of OEM force-dark,
  so cards and their text keep their contrast on MIUI, ColorOS and One UI. Poster
  placeholders are neutral, the detail hero folds the poster hue towards the dark
  ink, and the primary button is a light glass pill with dark text.

### Performance
- The source picker is a lazy list and its rows no longer run the stepping
  auto-size, so a long source list opens without the freeze.
- On low-end phones the backdrop glass and the shimmer animation are skipped.

### Fixed
- Fixed a startup crash: the string table had grown past the dex 255 argument
  limit, which ART rejected as a VerifyError in the i18n initialiser.

## 2026.12.14-1220

### Performance
- Smoother pickers and lists. The source, subtitle and quality pickers no longer
  rebuilt their rounded outlines or registered a system listener for every row,
  which is what made a long source list stutter.
- The Home hero no longer recomposes on every swipe frame, and the feed cache is
  read off the main thread.
- The detail screen strips an episode's HTML once per season instead of on every
  redraw, and the similar row is computed once.
- The Library stops polling the download index every second when nothing is
  downloading, and reads it off the main thread.
- The subtitle sync screen finds the active line with a binary search.
- Loading placeholders redraw instead of recomposing every frame, and the
  swipe-to-remove row no longer starts work on every drag frame.

## 2026.12.14-1018

### Added
- Pull to refresh on Home and on a provider's category list.
- A shared glass notice for in-app messages. Removing a title from Continue
  watching or My list now offers Undo, and a Continue row can also be swiped
  away.
- Select mode on My list to remove several titles at once.
- Download controls: pause, resume and retry a download, see the free space
  left, and clear finished downloads in one tap.
- Search in Settings to jump to a group instead of scrolling the whole page.
- Search that ignores accents and punctuation, and remembers the last query
  when you leave and return to the tab.
- A preferred subtitle language, used before the device language when automatic
  subtitles are on.
- A one-time player gesture guide, and a long press on an episode in the picker
  to mark it watched or unwatched.
- Haptic feedback for taps, toggles and picker choices, with a switch in
  Settings.
- Softer, continuous corners on cards, dialogs and sheets, and a detail hero
  tinted from the poster.

### Fixed
- Switching episodes no longer keeps the previous episode's side-loaded
  subtitle, briefly reloads the old episode from the start, or keeps its quality
  cap.
- Embedded TTML subtitles survive the uppercase option.
- Web subtitle search sends a correctly padded IMDb id.
- Uninstalling a default provider now survives a restart instead of the
  provider reinstalling itself.
- Sources without an advertised quality no longer sort above real low
  resolutions.
- The Home hero keeps rotating after a swipe.
- Pull to refresh on a category page can no longer leave a spinner stuck
  forever.
- Home no longer shows the previous provider's feed after switching provider.
- A search that is only spaces no longer runs.
- The Library no longer reads the download database on the main thread.
- Backup import is validated before anything is written, and device-to-device
  transfer no longer carries the OpenSubtitles key or network preferences.

## 2026.12.13-2005

### Fixed: repository import and provider links
- Repository manifests are parsed with kotlinx.serialization, but the app module
  never applied the serialization compiler plugin. `Repository`, `SitePlugin`
  and `RepositoryData` had no generated serializer, so decoding any repo.json
  returned null and the Add repository dialog rejected every URL. The plugin is
  applied and the three serializers ship in the APK; added repositories are also
  persisted across restarts now.
- A manifest fetch only accepts a 2xx body, so a mirror 404 page is no longer
  mistaken for a manifest and the raw GitHub fallback runs.
- Providers whose `mainUrl` is not an http(s) URL (multi-source extensions use the
  literal "NONE") show a proper label instead of the raw value.

## 2026.12.13-1559

### Changed: continue watching on Home
- The progress bar is inset from the poster edge and rounded at both ends. At
  the poster's 18dp corner radius the old bar was clipped, so a low progress
  could vanish into the corner, and a stream with an unknown duration drew an
  empty 0% track. No bar is drawn without a duration now.
- The card is a little wider and carries the details under the title: season and
  episode, time left, the rounded percentage and when it was last watched, plus a
  play badge on the poster.

## 2026.12.13-1532

### Fixed: the update prompt only appeared once
- The auto-check ran once per process and was throttled to one request every 15
  minutes, so dismissing the prompt and reopening the app within that window
  skipped the check and the prompt did not come back. The activity now reports
  every resume and the host re-checks on each foreground entry. Dismissing with
  Later still does not pin the version, so the next open offers the update again;
  "Skip this version" still hides that version.

## 2026.12.13-1531

### Fixed: subtitle downloads and the side-loaded cache
- Downloaders inspect the payload before saving it. A VTT or ASS body is stored
  with the extension its parser expects, and an HTML error page or an empty
  response is rejected instead of being written as a broken .srt that media3
  then disabled with "Disabling track due to error".
- The subtitle cache is sanitized at startup: files from older builds that are
  empty, not a subtitle, or whose content does not match their extension are
  deleted.
- A subtitle restored from the per-title memory is validated first. A file that
  is gone or does not parse is dropped and its memory entry cleared, so it is not
  re-attached on every resume.
- OpenSubtitles downloads log the HTTP status and reply, and an expired bearer
  token is refreshed from the saved account and retried once.

## 2026.12.13-1510

### Changed: a calmer update prompt
- The in-app update popup renders the release notes instead of pasting the raw
  body: headings, bullets with a marker and paragraphs, with the notes area
  scaling to the screen so it still fits in landscape over the player. The
  version and the APK size moved into the header row, and Cancel sits centred
  under the primary action.

### Fixed: player performance and notification teardown
- The sheet bodies moved out of the PlayerScreen composable. The method had
  grown past ART's 16K instruction limit (18418 code units), so ART left it
  interpreted: the player UI could stutter and every recomposition logged
  "Method exceeds compiler instruction limit". It is 14735 now, under the
  limit, with 217 registers instead of 276.
- The playback notification paused the player while the player screen was being
  released, because PlayerNotificationManager reports a cancellation with
  dismissedByUser false during teardown. Only a deliberate swipe pauses now.
- Update packages no longer pile up in app storage. At startup the app deletes
  an APK whose version is at least the running one (the file that installed the
  update), plus any download left for more than a day.

## 2026.12.13-1500

### Added: player pickers, subtitle memory and a CloudStream-style hero
- One picker layout for every choice: a fixed left panel and a flexible right
  list. The subtitle download sheet puts the query, language and search on the
  left and the results on the right; the episode picker puts seasons on the left
  and episodes, with progress and a watched tick, on the right; the subtitle
  picker splits libraries and tracks.
- Subtitle choice is remembered per title and re-applied on resume. Side-loaded
  files come back too; an automatic language pick is not saved.
- Settings > Interface can hide each player element (source, episode name,
  resolution, side rails, progress bar, quick actions).
- Home hero follows CloudStream's banner: backdrop art, the title logo when the
  provider has one, tags, and a fixed action row. It loops and fades the
  neighbours for depth.
- Library shows a summary line and per-tab counts, continue rows with the
  season/episode, last watched time, percentage and time left, saved time on My
  list cards, and download state chips with storage size, progress and speed.
- Search has a clear button, an IME search action, a Clear action for the history
  and no "no results" state for a single character.
- Every dialog uses the liquid-glass surface, including the repository input.

### Fixed: stability pass
- Android 6 to 8.1: opening the player read the display-cutout field before the
  version check and crashed; the foreground playback service and the episode
  channel used Android 8+ APIs unguarded; air dates used java.time, which those
  versions do not have.
- Player: picking a source, cancelling the subtitle file picker or opening an
  external player no longer leaves playback paused (or double-playing); a
  forward seek on an unknown-duration stream no longer jumps to the start; auto
  next and the preferred quality stay correct after switching episodes; progress
  is saved with the season and episode that is actually playing; two subtitle
  tracks with the same label are both selectable.
- Home: a failed sync no longer leaves the feed on the loading shimmer, load
  more no longer appends a different section, and hero art is keyed by provider.
- Sources: DNS over HTTPS choices now map to the resolver shown in settings
  (AdGuard and the later entries were off by one); uninstalling a plugin no
  longer leaves the provider index stale; the add-repository dialog can be
  closed while it resolves.
- Updates: a running download can be cancelled, a failure no longer stacks two
  dialogs, and the byte loop honours cancellation.
- Notifications: the new-episode check reads the episode that aired, does not
  mark one as delivered when it cannot post, and respects the runtime permission.
- Extensions: the plugin-loaded event is fired, event observers are called
  outside the lock, and stored keys keep their type.
- Downloads: the request is enqueued once through the service and the cache and
  the download index share one database. Library download counts update on every
  tab.
- Also: resolved links are capped in memory, web subtitles are pruned, and the
  home feed cache no longer loses an update when two providers cache together.

## 2026.12.13-0901

### Added: tamper guard
- Release builds now run a native guard at startup. It verifies the signing
  certificate against an obfuscated SHA-256 reference, validates every
  `classes*.dex` (header, Adler-32, SHA-1) and folds them into a per-build digest,
  and scans for Frida, Xposed and LSPosed plus basic root signals. Every check,
  key and threshold lives in native code; Kotlin only supplies raw inputs.
- When a tamper is detected, streaming degrades silently: link resolution stops
  returning links, so playback fails with the ordinary "no playable link"
  message and nothing points at the guard. Root alone cannot trip it.

## 2026.12.13-0233

### Changed: controls spread across the bar and side rails
- The bottom bar keeps the actions that belong together (quality, source, next
  episode, episodes). Subtitles and audio (CC, audio, subtitle delay, subtitle
  style) sit in a rail on the left edge, and the short playback settings (speed,
  volume boost, aspect ratio) in a rail on the right edge, both vertically
  centred.

### Fixed: glass nav on Home
- The navigation pill looked like a solid dark panel on Home, where the content
  behind it is often flat. The blur is stronger (26dp), the tint lighter (34%)
  so the blurred page stays visible, refraction is a touch stronger, and a soft
  top sheen makes the surface read as glass even over low-detail content.

## 2026.12.13-0200

### Changed: calmer player controls
- The player no longer frames the video with three clusters of buttons. The
  scrolling side rails are gone. The playback controls (subtitles, audio,
  subtitle delay, subtitle style, quality, speed, volume boost, episodes, next
  episode, sources, aspect ratio) sit in one tidy bottom row.
- The rarely-used tools (download, sleep timer, picture-in-picture, play in
  another app) moved into a More sheet, opened from a small vertical-dots
  button tucked under the lock on the top-right.

### Added: clear series header
- The player header now shows the season and episode after the title (for
  example "Show · S1 E5") with the episode name, resolution and provider on the
  meta line, so a series is no longer indistinguishable from a movie.

### Improved: download details
- The Downloads tab now shows the downloaded and total size, the percentage and
  the live speed for each download, not just a bare percentage.

## 2026.12.12-2151

### Fixed: download service crash on start
- `OfflineDownloadService` crashed with an NPE the moment a download started
  because `DownloadNotificationHelper` was built as a field initializer, before
  the service's context was attached. It is now created in `onCreate`, where
  media3 itself sets up its notification helper.

## 2026.12.12-2144

### Fixed: offline download progress
- The download chip no longer claims the video is downloaded the moment you tap
  it. It now shows the live media3 state: **Download**, **Downloading x%** while
  in flight, or **Downloaded** when finished, and tapping while downloading
  cancels the job.
- The download service now posts a real foreground notification with a progress
  bar, so downloads stay visible in the status bar and keep running in the
  background.

## 2026.12.12-1942

### Added: offline download
- **Download any source and watch it offline.** A chip on the player rail saves
  the current source through media3's download machinery (SimpleCache + a
  foreground DownloadService); progress lives in a new **Downloads** tab in
  Library with live progress and remove. Downloaded URLs play from disk with no
  network, and a read-through cache keeps streaming from filling the store.
- Library now has three tabs: Continue watching, My list, and Downloads.

### Added: new episode notifications
- **Alerts when a series in your list airs a new episode.** A periodic
  WorkManager check resolves each watchlist series on TMDB, compares its
  next-to-air episode with the last notified one, and posts a notification only
  for episodes that have actually aired. Toggle under Settings -> App.

### Added: subtitles without an account
- **A keyless subtitle provider** (subtitles.website) joins OpenSubtitles in the
  player's download sheet, so online subtitles work on a fresh install with no
  API key or login. Episode filtering is done locally from the release name.

### Added: first-run setup wizard
- The intro is now a real setup wizard instead of a promo carousel: pick the
  language, choose providers from the full catalog grouped by category
  (Indonesian, Anime, Asian drama, Movies & series, Multi-genre, Other) with a
  content description and install/toggle per provider, and pick poster density.
- **Indonesian providers** are verified and bundled (Idlix, LayarKaca,
  Pencurimovie, Pmsm) plus the full catalog is browsable from onboarding.
- StreamPlay is no longer prioritised in the home feed.

### Added: player
- **Sleep timer**: pause playback after 15/30/45/60 minutes or at the end of the
  current episode, with a live countdown on the rail chip.
- **Playback survives the background**: the player takes a wake lock and audio
  focus, and the media notification is promoted to a foreground notification, so
  audio keeps playing when the screen is off or the app is backgrounded.
- **Monochrome toggle** replaces the cyan material switch on every settings row.

### Improved: liquid glass
- The navigation bar blurs at 20dp with a lens refraction (Android 13+), and the
  shared glass surface default is stronger, so the glass reads as real liquid
  glass instead of a flat frosted panel.

### Improved: resilience
- **Update signature verification**: downloads are rejected unless the APK is
  signed by the installed app's key.
- **Backup hardening**: the OpenSubtitles API key, password and bearer token, and
  the proxy address, are excluded from Android cloud backup; the manual Backup
  screen now also covers interface and network preferences.
- The resolver cache is bounded, and progress saves moved off the main thread.
- The git revision is no longer embedded in the APK.
- Documented the Play Protect warning and added a ready-to-paste appeal template.

### i18n
- All 32 languages plus Indonesian are complete for every optional string,
  including the new wizard, downloads and notification strings.

## 2026.12.12-1524

### Added: network
- **DNS over HTTPS.** Settings -> Network offers Google, Cloudflare, AdGuard,
  DNS.WATCH, Quad9, DNS.SB and Canadian Shield, so an ISP DNS block or a captive
  resolver can be bypassed. It applies to every request: providers, playback,
  subtitles and images.
- **Proxy.** Send requests through an HTTP or SOCKS proxy by host and port.

### Added: subtitles
- **Import a subtitle** from a pasted link or a local file, straight from the
  subtitle picker's Online section. Files are copied into the same cache folder
  the downloads use; the existing provider and OpenSubtitles paths are untouched.

### Changed: settings
- **A calmer settings page**: a compact app card, letter-spaced section labels
  and one grouped card per section with hairline dividers, instead of a flat list
  of identical cards. The new Network entry opens the DNS and proxy screen.

### Project
- **Test builds ship one universal APK** (`scripts/build.sh -t release -s -u`);
  release builds keep the arm64, armeabi-v7a and universal variants.

## 2026.12.12-1415

### Fixed: subtitles
- **The delay is remembered per title.** It used to be one global value, so
  syncing one title shifted the subtitles of every other title and forced a
  manual re-sync each time.
- **Downloading a subtitle no longer deletes the one in use.** Fetching a second
  track cleared the whole subtitle cache folder first, which could drop the
  captions of the track already playing.
- **Flags resolve far more languages.** When the track language is a raw name or
  a filename, the flag is now also derived from the row's display label.
- **Numbers stay ASCII.** Timecodes, the delay readout and the KB/MB sizes no
  longer switch to non-Latin digits and comma decimals in app languages such as
  Arabic, Persian or Bengali.

### Changed: subtitle sync, rebuilt like CloudStream
- **Left/right layout**: the cue list on the left and the delay panel on the
  right, with the screen kept in landscape while open so the panel always fits.
- The list is plain subtitle text, dimmed until a line starts, with a thin
  progress bar only while the position is inside that line, and it scrolls
  freely without being pulled back to the active line.
- The panel holds the value field between -1s / -0.1s and +0.1s / +1s steps and
  equal-width Apply, Reset and Cancel, and opening it no longer stutters.

### Changed: detail page
- **Continue resumes directly** from the saved position, like Home's
  continue-watching, instead of asking to pick a source again.
- **The source picker is the same fullscreen glass picker as the player's**, with
  the probed resolution shown as the leading badge.

### Changed: interface
- Back buttons on the detail page and the settings screens use the shared glass
  surface.

## 2026.12.12-1204

### Added: player
- **Lock-screen and notification controls.** A media session and a media-style
  notification appear while the player is open, with play, pause, seek and stop,
  so the lock screen, the notification shade and headset buttons drive playback.
  On Android 13+ the notification permission is requested the first time the
  player opens.
- **Screen orientation setting** with Auto, Landscape and Portrait; Landscape
  stays the default.
- **Play in another app.** A control on the player rail hands the current stream
  to any installed video app (VLC, MX Player) through the system chooser.
- **Next-episode preload.** With about two minutes left, the next episode's link
  is resolved in the background, so "Next episode" starts from the cache.

### Added: library and browsing
- **In-app language picker** in Settings: choose any of the 34 languages
  regardless of the system locale, RTL included.
- **Backup and restore.** Export and import settings, lists, watch history,
  episode progress and enabled providers as a JSON file. The OpenSubtitles
  account is excluded.
- **Watched episode markers** on the detail page: a tick for finished episodes
  and a progress bar for the one in progress, tracked per episode.
- **Shareable deep links.** Sharing a title emits a `bitstream://` link that
  opens the same title in the app.
- **Adaptive poster grids.** Library, Category and Search add columns on wider
  windows instead of stretching three oversized posters.

### Changed: interface
- **Liquid glass everywhere it makes sense.** A shared `GlassSurface` and
  `Modifier.glassSurface` now back the settings cards, the player pickers and
  chips, the detail call to action and icon buttons, the player transport
  controls, and the redesigned Sources and Online subtitles screens.
- **Buffering moved onto the play/pause button**, like CloudStream, with a
  fallback spinner only while the controls are hidden.
- **The player bottom bar sits higher and the seek bar is thicker** (4dp track,
  larger scrub thumb, taller hit area).
- **Sources and providers redesigned**: a segmented Installed/Available control
  with counts, a separate actions row, a provider/enabled summary with bulk
  enable and disable, a filter for long lists, glass cards, a shimmer while the
  catalog loads, real empty states, and clean plugin names.
- **Online subtitles redesigned**: a status card, the sign-in form only when
  needed with labelled fields, a masked password, a "Get an API key" link, and
  errors shown in a tinted card.
- **Branded cold-start window** through the SplashScreen API.
- **Themed-icon (monochrome) launcher icon** for Android 13+.

### Fixed
- **Subtitle flags now cover far more languages.** They are derived from the
  CloudStream language tables instead of a hand-written map, so three-letter
  codes and provider names resolve correctly.

### Accessibility
- The seek bar reports slider semantics (label, position and a set-progress
  action), and the icon-only buttons (player back, lock and skip, detail save
  and share, home search) carry content descriptions.

### Project
- Continuous integration builds the debug APKs on every push and pull request.
- Added a bug report issue form, a security policy, a sponsor-button scaffold
  and an updated README.

## 2026.12.11-2214

### Added: player
- **Continue watching everywhere.** Resuming now works from any screen, not
  only Home. The detail page shows a Continue button with the saved episode,
  progress and remaining time, and the player restores the exact position only
  when the season and episode match.
- **In-player episode list.** Jump to any episode of the current series without
  leaving the player.
- **Skip intro, recap and credits.** Uses community timestamps (TheIntroDB) when
  available, with a manual fallback, behind a setting.
- **Volume booster** that lifts quiet audio without clipping.
- **Buffering profiles** in Settings: low latency, balanced, smooth or max
  stability, so slow networks can buffer more ahead.
- **Language flags** in the subtitle picker and the online subtitle sheet,
  instead of bare codes like EN and ID.

### Changed: player
- **Fullscreen pickers.** Source, subtitle, episode, quality, audio, speed,
  subtitle style and download open as full-page overlays instead of bottom
  sheets, and the controls are laid out so nothing overlaps.
- **Live subtitle preview** in Settings shows the current style while editing.
- **Micro-animations**: press feedback, animated chip and row colours, a
  play/pause crossfade, overlay fade and slide, and an animated glass nav label.
- A slimmer seek bar and a tighter bottom bar.

### Changed: performance
- **The player no longer recomposes on every tick.** The live position updates
  only the progress row and the skip button, the gesture HUD and the scrub
  preview have their own scopes, and the track lists and gradients are memoized.
- **Showing the controls is smooth.** The system bars no longer animate with
  them (the player stays immersive), and the player body is no longer recomposed
  on each tap.
- **The glass backdrop layer is skipped while an overlay is open** (the player,
  detail, settings), so the player does not pay for a full-screen offscreen pass
  on every frame.

### Fixed
- **Volume boost no longer garbles the audio.** The processed PCM was written
  big-endian while the sink reads little-endian.
- A launch crash from a stale string-table constructor signature (the earlier
  `VerifyError`) is gone; optional strings now live in the nested table.

### Project
- Added a landing page at https://itswill00.github.io/bitstream with robots,
  sitemap, `llms.txt` and Search Console verification, plus repository topics,
  for search indexing.

## 2026.12.11-1629

### Changed: titles
- **Long titles are no longer cut off.** Cards rendered the name on a single
  line with an ellipsis, so anything long became "The Lord of the Rings: The
  Fellow...". Titles now shrink their font automatically and take up to two
  lines, so the full name shows while cards stay aligned. Applied to the home
  shelves, continue watching, the search and category grids, the library list,
  the episode and similar rows, the home hero and the player title.

### Changed: icon
- The **launcher icon** now uses the same four separated bars as the mark inside
  the app and the README, instead of the older touching-bar version.

## 2026.12.11-1525

### Fixed: subtitle sync
- **The subtitle delay now actually applies.** It used to be baked into the
  subtitle parser and re-applied by toggling the text track, which media3 never
  re-parses, so the value silently did nothing. The delay is now applied when
  choosing the line to draw, so it updates live with no stream reload.
- **Subtitles no longer vanish in Zoom.** The caption view lived inside the
  aspect-ratio frame, which grows past the screen when zoomed and dragged the
  captions below the bottom edge. It is now a direct child of the player view.
- The sync button only shows for the active side-loaded track; embedded tracks
  cannot be offset.

### Fixed: player
- **Tap to seek** on the progress bar (only dragging worked before).
- **Fullscreen cutout.** The player now uses the display cutout area and keeps
  every centred element (subtitles, transport, chips) centred even when the
  cutout is only on one side, instead of drifting to the other side.
- Captions are lifted above the controls and kept clear of the system bars.

### Changed: performance
- Showing and hiding the controls is smooth again: the caption position no longer
  recomposes the whole screen while the system bars animate.

## 2026.12.11-1412

### Changed: subtitle sync (CloudStream-style)
- The sync screen now lists **every subtitle line**, highlights the active one
  with a progress bar and dims upcoming lines. **Tapping a line aligns it** to
  the current playback position.
- Delay is edited in **milliseconds** with -1s/-0.1s/+0.1s/+1s nudges and
  Apply/Reset/Cancel; playback keeps running so the timing can be judged by ear.
- The sync button only shows for side-loaded subtitles (embedded can't be
  offset). Fixed the direction wording: **positive = subtitles appear earlier**.

### Changed: player
- **Slimmer seek bar** (3dp track, thumb only while scrubbing) so it no longer
  covers the picture.

## 2026.12.11-1340

### Fixed: subtitles
- **Downloading a subtitle did nothing.** Local files were handed to the player
  with a track id that media3 prefixes with the list index (`287:content://…`),
  which no longer matched the URL used to select them. Side-loaded ids are now
  compared without the index prefix, so downloaded **and** provider subtitles
  apply.
- **Provider subtitles dropped after a re-prepare.** Signed provider URLs rotate
  on every reload; when the exact URL is gone the selection now falls back to the
  track label and then the language instead of being lost.
- **OpenSubtitles sign-in.** The sign-in button no longer renders a squashed
  spinner, blocks double taps, and shows the real reason a login was rejected
  (also logged).
- **Clear download feedback.** A spinner on the tapped result and a proper
  failure message instead of the update error.
- **Crash on odd provider data.** Link and subtitle callbacks are guarded, so a
  provider exception can no longer take down the app.

### Added: subtitle sync comfort
- The sync panel now shows the **live subtitle line** on screen, with play,
  pause, 5s replay and 5s forward, so the timing can be nudged against the audio.
- **Sync no longer re-buffers the video**: the offset re-parses only the text
  track instead of rebuilding the media item.

### Added: in-app update
- Checks for a newer build **automatically on launch** and shows a **themed
  popup** (update or skip this version). The manual check stays in Settings.

### Changed: settings
- Removed items that were not settings (subtitle sync, the engine card and the
  share-device-info row) and moved "Show intro again" into About.

### Added: languages
- **32 new UI languages** (34 in total with English and Indonesian), following
  the system language.

## 2026.12.11-1119

### Added: bigger catalog on Home
- **Provider picker** on Home: "All" plus every enabled provider.
- The "All" feed **merges several providers** (sections labelled `Provider · Section`).
- Every main-page section is loaded, and each row has a **See all** grid with
  **pagination** (the next pages load as you scroll).

### Added: settings & diagnostics
- **Confirmation dialogs** for the destructive data tools.
- **Logs** screen with the in-app app log and a **logcat reader** (only-this-app
  filter, copy/share/refresh/clear).
- **Report a bug**: description plus device info and logs, with copy, share and a
  prefilled GitHub issue.
- **Share device info** and last-crash capture.

### Build
- Release builds ship **per-ABI APKs** (`arm64-v8a`, `armeabi-v7a`) plus a
  **universal** APK; the in-app updater picks the one matching the device.

## 2026.12.11-1048

### Fixed
- **Adding a CloudStream repository** failed with "couldn't read that repository"
  because CloudStream moved its official `repo.json` to the `master` branch at the
  root (it was on `builds`). Pasted GitHub repo links now try the common default
  branches (`master`, `main`, `builds`) and fall back to the branch GitHub reports
  as default.

## 2026.12.11-1033

### Fixed
- **Switching source no longer freezes the video.** The player keeps a single
  ExoPlayer and swaps the media item (like CloudStream) instead of rebuilding the
  player, which had left the video surface bound to a released player (audio kept
  playing while the picture froze).
- **Crash when a provider resolves links from several threads at once**
  (`ConcurrentModificationException`): results are collected in thread-safe maps.
- **Subtitle selected but not showing**: the choice is tracked by a stable key and
  re-applied whenever the media is rebuilt.

### Added: player
- **Picture-in-picture**, **skip intro**, **next episode** and a dedicated
  **speed sheet** (0.5x to 2x, remembered).
- Subtitle **sync** is now its own editor and side panel (large readout,
  commit-on-release slider, quick nudges), separate from the subtitle style.
- On error: **retry** and **try another source**, with automatic source fallback.
- Layout: primary actions centered under the seek bar, secondary actions on the
  side rails; playback position is kept across source switches.

### Added: detail page
- **Cast** section (provider data, enriched from TMDB when missing), placed above
  the episode list.
- **Episode thumbnails** (16:9 with an episode-number badge), from the provider's
  poster or bundled **TMDB** metadata.

## 2026.12.11-0930

### Added: richer player controls & settings
- Player settings are grouped into **Playback / Controls / Gestures**: default
  quality, double-tap seek duration, controls auto-hide delay, keep-screen-on,
  long-press 2x, skip-intro length and per-gesture toggles.
- New in-player menu entries: a **Speed sheet** (0.5x to 2x, remembered),
  **Picture-in-picture**, **Skip intro** and **Next episode**.

### Added: auto-play next episode
- Starting an episode from the detail page queues the episode list, so the player
  auto-advances when a stream ends (also after resuming from Continue watching).

### Fixed: subtitles not showing after selection
- The chosen subtitle is tracked by a stable key and re-applied whenever the media
  is rebuilt (sync/uppercase change, source switch, download), so a selected track
  no longer silently drops out, and it no longer targets the wrong track when the
  list is rebuilt between opening the picker and tapping an entry.

### Changed
- Replaced em dashes with standard punctuation across the UI text and docs.

## 2026.12.11-0203: First public release

## Unreleased

### Added: import repository & online subtitles
- **Add repository from URL** (Sources → Add repository): paste a `repo.json`,
  GitHub repo or blob/tree link (auto-normalized), it is validated and added.
- **Online subtitles** via **OpenSubtitles**: a "Download subtitles" action in
  the player's subtitle sheet searches by title/language, downloads (unzipping
  when needed) and attaches the track, selecting it automatically. Sign in with a
  free OpenSubtitles account under Settings → Online subtitles.
- The player can now load **local subtitle files** (composite data source).

### Fixed: duplicate subtitle/language options
- The resolver now **dedupes links and subtitles by URL** (mirroring CloudStream's
  unique-track handling), so the Sources and Subtitle lists no longer repeat
  entries.
- The subtitle picker collapses tracks that share the same visible label, and
  providers are deduped by name in the Sources tab.

### Fixed: sources & subtitles when resuming from Continue watching
- The player now **self-heals subtitles**: if a resumed stream has none attached
  (e.g. an entry saved before subtitles were stored), it resolves them from the
  provider and attaches them so the subtitle picker is populated. Subscribing
  also **warms the source list** so it opens instantly.
- Continue watching entries now also store the **detail-page URL**, and legacy
  entries without resolve-data **reopen the detail page** instead of a player
  that could not list sources.

### Added: in-app updater
- **Self-updating from GitHub Releases**: checks `releases/latest` (stable only),
  compares the date-time version stamp, and shows the changelog with the download
  size. Downloads with progress and installs through the system package installer
  (with the unknown-sources permission flow). Auto-checks at most every 12 hours,
  supports **skip this version**, and can be triggered from Settings.

### Fixed: episode runtime, loading states and misc bugs
- **Episode duration** now shows correctly (providers give minutes, not seconds);
  it is hidden instead of showing "0 menit", and long ones read "1h 24m".
- **Loading animations** wherever data comes from the network: source resolution
  badges, the player's resolution pill, the subtitle picker, the detail
  "finding a link" state and the provider catalog all show spinners.
- **Volume swipe** now accumulates properly (it barely moved before);
  **brightness is restored** when leaving the player.
- Subtitle **position** now works (raises captions by translation, not padding).
- Autoplay starts as soon as resolution finishes (no longer waits the full
  subtitle window), and failed resolutions are retried instead of cached.
- Search queries providers **in parallel** (much faster); the Sources button is
  hidden when a stream has no resolve-data.

### Fixed: continue watching
- **Finished titles no longer linger**: an entry is dropped once playback passes
  ~95%, and near-start entries (<10 s) are ignored.
- Continue watching now **dedupes by title** (one card even if a title was
  opened from several providers) and shows **time remaining** with a progress bar
  on the poster instead of a raw percentage.
- Resuming saves and restores the **active source** (and resolve-data), so it no
  longer reopens a stale stream after switching sources, and it never resumes
  near the end.

### Changed: settings polish, subtitle controls, system language
- **Language now follows the system** (English / Indonesian auto-selected); the
  in-app language picker was removed.
- **About app is now the first card in Settings** and opens a dedicated
  **About** screen (logo, version, developer card with GitHub avatar, credits,
  "built with" list, disclaimer). Section labels are normal case, not all caps.
- New **Data & storage** section: clear watch history / searches / home cache /
  my list, plus **Check for updates** (GitHub releases).
- **Subtitle style is its own player button** (no longer nested in the subtitle
  picker), and the style now actually applies; it is driven by an effect
  instead of AndroidView's update block.
- **Pickers auto-pause** playback (sources, quality, subtitles, subtitle style)
  and resume when closed.
- **Subtitle sync matches CloudStream**: millisecond offset applied by shifting
  cue times, shown as "earlier / later", stepped by ±100 ms and ±1000 ms.

### Added: CloudStream-style player gestures & lock
- **Full gesture model**: single tap toggles the UI, **double-tap left/right**
  seeks ±10s (with side feedback) and **double-tap center** toggles play/pause,
  **horizontal swipe** seeks with a live time preview, **vertical swipe** adjusts
  **brightness** (left) / **volume** (right) with a HUD, and **long-press** gives
  a temporary **2× speed boost**.
- **Lock control**: hide all controls and gestures; a single Unlock pill restores
  them (handy to avoid accidental taps).
- Gestures back off automatically when a control (slider/button) is being used.

### Added: redesigned Settings with About & credits
- **Settings overhaul**: grouped sections (Playback / App / About) with a proper
  engine status card, language switcher, and one-tap entries.
- **About app**: app logo, version, tagline, *Open repository* / *Share app*, a
  **developer card** with the GitHub avatar and profile link (`itswill00`), and
  a **credits** block (CloudStream, Kyant0/backdrop, community repositories)
  plus a not-affiliated disclaimer.
- **Subtitle style screen** in Settings, reusing the same editor as the player
  (shared `SubtitleStyleEditor`).

### Added: subtitle style & sync, in-player source/quality switching
- **Subtitle appearance controls** (in the player, via CC → Subtitle style):
  text size, text color, outline, background, bold, and vertical position; all
  applied live and persisted.
- **Subtitle sync (offset)** −10s…+10s in 0.5s steps, applied by a custom media3
  `SubtitleParser` that shifts cue times (side-loaded tracks) and persisted.
- **Switch source and quality while watching**: the player's control bar now has
  **Sources** (re-resolve and switch stream in place, keeping position, with a
  reload action) and **Quality** (Auto / 1080p / 720p …) menus, like CloudStream.
- **Cleaner subtitle names**: provider filenames like `moviesdrive.mov` are
  resolved to a real language (tag → language name → URL hints), falling back to
  `Subtitle N`; the language tag is preserved through the pipeline.
- **UI consistency pass**: unified 20dp screen gutters (home hero, library grid,
  bottom nav), 18dp card corners, and matched selector/action pill sizes across
  screens.
- **Subtitle picker in the player**: the CC control opens a sheet listing every
  available text track (side-loaded and embedded) plus Off, with the active
  track highlighted, mirroring CloudStream's track selection. Autoplay now
  waits briefly so subtitles are attached to the stream it starts.
- **Episodes grouped by season**: multi-season shows now show a season selector
  (with episode counts) and only list the selected season's episodes, sorted by
  episode number, instead of one long merged list.
- **Resolution shown in the source picker**: each source now shows its quality
  (`1080p`, `720p`, `4K`, `Auto`). It uses the link's declared quality/name
  first, then probes the HLS/DASH manifest for the real highest resolution.
- **Liquid glass navigation bar**: the floating bottom bar now renders a real
  backdrop blur with a directional glass rim and soft shadow (vendored
  Kyant0/backdrop engine, Apache-2.0), sampling the page content behind it. On
  Android < 12 it falls back to a solid translucent surface.
- **Home hero**: a full-bleed, auto-advancing featured carousel with page dots,
  provider/type chips, title and Watch/Save actions.
- **Continue watching now sits below the hero** (layout reordered).

### Changed: onboarding, navigation & player refresh
- **Onboarding no longer reappears.** Completion is persisted in
  `SharedPreferences`, which survives app updates; it only shows on a fresh
  install (or when replayed from Settings).
- Onboarding redesigned as a 3-step tour with animated page transitions, a
  progress-dots indicator, Skip and Back actions.
- Bottom navigation now has **five tabs** (Home, Search, Library, Sources,
  Settings) with a new **Library** screen (continue watching + My list) and a
  native **Sources** tab; icons are vector-based.
- Live detail pages gained a bookmark (**Save / Saved**) action wired to a new
  `WatchlistStore`.
- **Faster playback start.** Links now resolve **incrementally** through
  `PlaybackResolver`: the first working link is surfaced (or auto-played)
  immediately while the remaining sources keep loading. Resolutions launched as
  soon as a detail page opens (prefetch) and results are cached for 10 minutes.
- **Player rebuild**: auto-rotates to landscape, hides system bars when idle,
  shows the **video resolution** (e.g. `1920×1080`) and source, adds Fit/Zoom/Fill
  aspect modes, seek feedback, and a redesigned vector control layout.
- Fixed subtitles: correct SubRip/VTT/TTML mime detection, protocol-relative
  (`//`) URL fixing, and a readable default caption style.
- Skeleton loaders now mirror the real layouts (hero + sections, result grid,
  detail page) and always fit the screen width.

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
- **Root cause of empty providers:** extensions call `PluginManager.getPluginsOnline()`,
  which the compatibility loader did not expose (`NoSuchMethodError`). Added it
  (plus `getPluginsLocal` and a plugin-data registry). The StreamPlay dex is now
  verified 100% binary-compatible (0 missing classes, 0 missing members).

### Changed
- Rebuilt navigation: Material 3 `NavigationBar` with three tabs (Home / Search /
  Settings) and a separate full-screen overlay stack for detail and player.
- Engine log now captures the failing step plus the top of the stack trace, and
  can be shared from Settings.
- **Home now loads live content** from provider main pages (StreamPlay first)
  instead of the hardcoded sample list. Posters load from the provider, with a
  gradient fallback. Empty/loading/retry states are handled.

### Fixed (plugin loader)
- Read `manifest.json` directly from the `.cs3` zip instead of relying on
  class-loader resource lookup.
- Parse the manifest with `org.json` instead of Jackson.
- Mark the dex file **read-only** before `PathClassLoader`; Android 14+ refuses
  to load writable dex files (this was aborting every plugin load).
- Remove a plugin from the registry when its `load()` throws.
- Add `Plugin.openSettings` compatibility; extensions call the inherited
  `setOpenSettings(Function1)` (this was the last failure for StreamPlay).

### Player & discovery (latest)
- **Detail**: "Watch"/episode now opens a **source & quality picker** (bottom sheet)
  listing every extractor link; subtitles are collected from the provider.
- **Player**: sends `Referer`/custom headers, attaches sidecar subtitles, resumes
  from the saved position, custom controls with **double-tap seek ±10s**, tap to
  toggle controls, 10s buttons, and progress auto-saved every 5s.
- **Home**: "Continue watching" row backed by local progress; tap to resume.
- **Search**: removed all hardcoded content; persisted **recent searches** and a
  live **Trending** grid from the provider main page.
- **Removed** the hardcoded sample dataset and the sample detail screen.

### Caching & settings (latest)
- **Throttled sync**: repository updates run at most once per 24h. On launch,
  installed/bundled plugins load from disk immediately, so there is no wait.
- **Home feed cache**: persisted to disk (6h TTL) and shown instantly on cold
  start; "Resync" clears it.
- **Provider switcher**: Settings → Sources & providers lists every provider
  with an enable/disable toggle (persisted). Search and Home respect it.
- **Actionable settings**: Sources, Player settings and About are now clickable
  (Player settings has resume + auto-play toggles; About shows a dialog).
- **Fix**: poster cards swallowed taps (inner `clickable`), so opening a title
  did nothing; removed; tapping a poster now opens detail.
- **Fix**: detail now shows an error/retry state instead of spinning forever
  when a provider fails to load.

### Player parity & UI (latest)
- **Player now mirrors CloudStream**: `OkHttpDataSource` backed by the app's
  OkHttp client, provider `User-Agent`, provider video interceptor, custom
  `DefaultLoadControl`, explicit HLS/DASH MIME, buffering spinner, and an error
  overlay with an **"Open in browser"** fallback.
- Playback controls: speed (1x/1.25x/1.5x/2x), zoom (fit/zoom), subtitles
  on/off, double-tap seek, resume and auto-save.
- **Floating pill navigation** with refined Material icons (icon + label when
  selected).
- **More default providers** installed on first sync: SuperStream, IdlixProvider,
  LayarKacaProvider, Pencurimovie, KisskhProvider, Anichi, AnimePahe, Cinefreak
  (in addition to StreamPlay), all toggleable in Settings.

### Manual provider catalog & player hardening (latest)
- **Provider catalog**: Settings → Sources & providers has **Installed** and
  **Available** tabs. Available lists every provider from all configured repos
  with search + **Install**; Installed lets you enable/disable providers and
  **uninstall** plugins.
- Only **MegaProvider + StreamPlay** are auto-installed; everything else is
  chosen manually (dozens of providers available).
- **Allow cleartext HTTP** for media (fixes many links that failed silently).
- Player error overlay now shows the failing **URL** with **Copy link** /
  **Open in browser**, and errors are appended to the engine log.

### Planted megarepo & provider picking (latest)
- Megarepo is planted and a broad provider set is **auto-installed** on first
  sync: StreamPlay, SuperStream, Cinefreak, Goojara, HDhub4u, MoviesDrive,
  VegaMovies, MovieBoxProvider, UHDmoviesProvider, YTS, IdlixProvider,
  LayarKacaProvider, Pencurimovie, KisskhProvider, Anichi, AnimePahe, HiAnime,
  Kickassanime.
- Users simply **pick which providers to use** (toggle) in Settings → Sources.
- Any remaining provider can still be installed from the Available catalog.

### Network reliability & catalog snapshot (latest)
- Raw GitHub URLs are now fetched through **jsDelivr** (with a raw fallback) for
  repo metadata, plugin lists and `.cs3` downloads. Fixes the **empty Available
  catalog** on networks that block `raw.githubusercontent.com`.
- Bundled an **offline provider catalog snapshot** so `Available` is never empty.

### Search parity with CloudStream (latest)
- Provider search now calls the **paginated `search(query, 1)`** first (like
  CloudStream) and falls back to the single-arg variant. This fixes **empty
  results** for providers that only implement paginated search (e.g. StreamPlay).
- Provider search errors are written to the engine log for diagnostics.

## 2026.12.10-2152: Initial public build

### Added
- Bitstream app (Kotlin + Jetpack Compose, Material 3, dark-first).
- Design system, navigation, onboarding, home, search, detail, player, settings.
- CloudStream extension engine (repository registry + plugin loader).
- Prebuilt megarepo and automatic provider install.
- Live provider search, live detail, ExoPlayer playback.
- Smart build script (incremental by default, date-time versioning).