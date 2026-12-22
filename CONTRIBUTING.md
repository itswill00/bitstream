# Contributing to Bitstream

This is the short version of how work lands in the repository. `AGENTS.md` has the
architecture notes and the build and release commands; read it before a large
change.

## What to change

- Bug fixes, small improvements, translations and documentation can go straight to
  a pull request.
- A substantial feature, a refactor or a redesign should be discussed in an issue
  first, so the approach is agreed before the code is written.
- Keep pull requests focused on one change. Do not mix a fix with a refactor, a
  mass reformat or a dependency bump.

## Branches

Branch from the latest `main` and name the branch by intent:

```
fix/subtitle-delay        feat/skip-credits
docs/telegram-guide       chore/drop-unused-deps
```

## Commits

One logical change per commit. A commit that changes behaviour must not also
reformat files or touch unrelated code: a reviewer has to be able to read the diff
and see one idea.

```
<type>(<scope>): <subject>

Why it changed and what it does. Wrap the body at 100 characters.

Testing: build, unit tests, lint, or what was checked on a device.

Refs: #123
```

- **type** is one of `feat`, `fix`, `refactor`, `chore`, `test`, `docs`, `build`,
  `ci`, `perf`, `style`.
- **scope** names the area, one of `app`, `player`, `home`, `detail`, `library`,
  `search`, `sources`, `settings`, `subtitles`, `engine`, `i18n`, `theme`, `build`,
  `ci`, `docs`, `changelog`, `security`, `release`. Leave it out when the change
  spans areas.
- **subject** is imperative, lowercase, at most 72 characters, no trailing period.
- **body** is required for a `feat`, `fix`, `refactor` or `perf`: say what the
  change does and why it is the right shape. A one-line typo fix does not need one.
- **footer** references the issue or pull request it comes from: `Refs: #12`, or
  `Fixes: #12` when it closes the issue.
- Never use an em dash (U+2014). Use a hyphen, a colon, or restructure the sentence.
- Never stage with `git add .`. Stage the files you touched, or use `git add -p`.

A hook checks the message for you. Enable it once per clone, and use the template:

```bash
git config core.hooksPath .githooks
git config commit.template .gitmessage
```

You can also check a message by hand:

```bash
scripts/check-commit-msg.py --message "fix(player): drop a stale picture in picture flag"
```

## Pull requests

- Describe what changed and why, and how it was checked. A reviewer should not
  have to read the diff to learn the intent.
- Keep the diff minimal. Prefer a focused change over a broad rewrite.
- Do not add a dependency unless it is necessary; say why in the description.
- Never force-push `main`. The maintainer commits and pushes to `main` directly,
  so a pull request is only needed when it is asked for.

## Changelog

Add a `CHANGELOG.md` entry for every user-visible change, newest first, under the
version heading (`## YYYY.MM.DD-HHMM`), grouped as `### Added`, `### Changed` and
`### Fixed`. Write prose bullets in English, wrapped near 80 columns, grouped by
what a user would notice. Skip internal-only work unless it changes behaviour.

## Release notes

The GitHub release body follows `docs/release-notes.md`: a summary paragraph, then
`Highlights`, `Changes`, `Install` and `Build`. It must not repeat the release
title, because GitHub already prints it above the body. The Telegram announcement
follows `docs/telegram-release.md`: a Rich Message in English with the evergreen
`assets/telegram-banner.jpg` banner, sent with credentials from the environment.

## Release checklist

- Build the exact tagged commit with `scripts/build.sh -t release -s`.
- Verify the signing certificate and record every APK SHA-256.
- Scan the universal APK with VirusTotal and keep the report link.
- If Play Protect reports **Harmful app blocked** for that exact SHA-256, file
  the appeal from `docs/play-protect-appeal.md` before announcing the release.
- Distribute from the GitHub release, not from temporary file-sharing links.
- Check that package registration is current in Android Developer Console; see
  `docs/developer-verification.md`.

## Build and test

Always build incrementally; never run `clean`, and never delete `build/`,
`.gradle/`, `dist/` or the caches. See `AGENTS.md` for the full list.

```bash
scripts/build.sh -t release -s -u             # a test build: one universal APK
ANDROID_HOME=/opt/android-sdk ./gradlew :app:testDebugUnitTest
ANDROID_HOME=/opt/android-sdk ./gradlew :app:lintRelease
```

## Licensing

Bitstream is licensed under the GNU General Public License v3.0. Contributions must
be compatible with it, and the vendored CloudStream API under `library/` keeps its
upstream notices. Do not add bundled API keys or media sources.
