# Security policy

## Reporting a vulnerability

Please do **not** open a public issue for a security problem. Report it privately
through GitHub's
[Report a vulnerability](https://github.com/itswill00/bitstream/security/advisories/new)
form, or message the maintainer on [Telegram](https://t.me/bitstreamapp).

Include the app version, the Android version, and steps to reproduce. If you can,
attach the relevant Settings -> Logs output.

## Scope

- **In scope:** the app itself, for example extension loading, networking, the
  in-app updater, and the new backup/restore path.
- **Out of scope:** the video extensions. They are third-party code downloaded at
  runtime; report a problem in an extension to its author. Bitstream ships no
  media sources.

## Supported versions

Only the latest release is supported. Reports are acknowledged as soon as
possible and fixed in a following release; a fix may be backported when the issue
is severe.
