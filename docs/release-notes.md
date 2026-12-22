# Release notes

How a Bitstream release is described. Three places carry the same release, from
longest to shortest:

1. `CHANGELOG.md`, the full history, grouped `Added` / `Changed` / `Fixed`.
2. The GitHub release body, built from the template below.
3. The Telegram rich message (`docs/telegram-release.md`), a structured summary
   that links to the release and uses the evergreen banner.

The GitHub body and the Telegram rich message are written fresh for the release;
neither is a copy of the changelog. Keep them user-facing: say what someone will notice, not
which function moved.

## Rules

- Write in English, and never use an em dash (U+2014). Use a hyphen, a colon, or
  restructure the sentence.
- **The body must not repeat the release title.** GitHub prints the title above the
  body, so a `## Bitstream <version>` heading would show the version twice.
- Lead with the outcome. The first paragraph says what this release gives the user.
- `## Highlights` holds the two or three things worth reading first, each a
  `<feature>: <benefit>` line.
- `## Changes` lists the rest as `<Area>: <what changed>`, the same areas the app
  uses (Player, Home, Detail, Library, Search, Sources, Settings, Subtitles,
  Engine). End the list with `General stability fixes.` only when it is true.
- Link the full changelog with a compare range so the reader can see every commit.
- `## Install` says which APK to pick and that it updates in place.
- `## Build` records the commit it was built from and the signing certificate. Every
  release is signed with the same key, certificate SHA-256
  `ad25f0316b2fdc2108034442aa3584831795b4692e9616ad6b6377db1c96f07f`.

## Template

```markdown
<One paragraph: what this release is and what it gives the user.>

## Highlights

- <Feature>: <the benefit, in one line>.
- <Feature>: <the benefit, in one line>.

## Changes

- <Area>: <what changed, for a user>.
- <Area>: <what changed, for a user>.
- <Fix or behaviour>: <what used to happen and what happens now>.
- General stability fixes.

Full changelog: https://github.com/itswill00/bitstream/compare/v<previous>...v<version>

## Install

The universal `bitstream-<version>-release.apk` is the safe choice; `arm64-v8a`
covers most phones and `armeabi-v7a` older 32-bit ones. It installs over the
previous version with the same signing key, or updates from inside the app.

Play Protect may ask to scan a new build because the APK hash is new. Choose
**Scan app**, then install. If it reports a harmful app, stop and compare the
APK SHA-256 with the one in this release before appealing the classification.

## Build

Built and signed from commit `<short sha>`. Every build shares the release
certificate, SHA-256 `ad25f0316b2fdc2108034442aa3584831795b4692e9616ad6b6377db1c96f07f`.
```

## Example

```markdown
Picture in picture is finished and the source picker got a filter and a health
check, alongside a crash fix in the subtitle picker.

## Highlights

- Picture in picture: the window shows only the video, with Play/Pause and Next
  buttons, and there is now an auto-enter switch.
- Source picker: filter by resolution, and see whether a source responds and how
  fast before you pick it.

## Changes

- Player: the PiP window hides the controls, disables the touch layer so the window
  can be dragged, and sizes subtitles to the window instead of a fixed size.
- Sources: the picker lists the resolutions a title offers and probes each source
  through the app's own connection.
- Subtitles: fixed a crash when a provider returned the same link twice.
- General stability fixes.

Full changelog: https://github.com/itswill00/bitstream/compare/v2026.12.16-1504...v2026.12.17-1500

## Install

The universal `bitstream-2026.12.17-1500-release.apk` is the safe choice;
`arm64-v8a` covers most phones and `armeabi-v7a` older 32-bit ones. It installs
over the previous version with the same signing key, or updates from inside the
app.

## Build

Built and signed from commit `22b847f`. Every build shares the release certificate,
SHA-256 `ad25f0316b2fdc2108034442aa3584831795b4692e9616ad6b6377db1c96f07f`.
```
