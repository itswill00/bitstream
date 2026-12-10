# Third-party notices

## CloudStream extension API (`library/`)

The `library/` module is derived from the CloudStream project:

- Project: https://github.com/recloudstream/cloudstream
- License: GNU General Public License v3.0 (see `LICENSE`)

Bitstream is an independent UI that reuses the CloudStream extension API so that
existing `.cs3` extensions keep working. All upstream copyright notices are
retained in the corresponding source files.

## Extensions

Bitstream itself ships **no** media sources. Video providers are third-party
extensions installed at runtime (e.g. from community repositories). Their code
and content are the responsibility of their respective authors.

Bitstream is not affiliated with CloudStream, nor with any extension author.

## Liquid glass engine (`app/src/main/java/com/bitstream/app/ui/glass/`)

The liquid glass backdrop engine is vendored from Kyant0/backdrop:

- Project: https://github.com/Kyant0/backdrop
- Copyright 2025 Kyant0
- License: Apache License 2.0

It is included as source under `com.bitstream.app.ui.glass` so the effect builds
against this app's Compose version. Upstream copyright/license headers are kept
in the vendored files.