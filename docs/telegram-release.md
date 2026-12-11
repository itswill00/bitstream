# Telegram release posts

How to announce a Bitstream release on the Telegram channel (`@bitstreamapp`).
The tooling is intentionally dumb and secret-free: credentials come from the
environment, and nothing is committed.

## One-time setup

- `TELEGRAM_BOT_TOKEN`: token of the channel bot (from @BotFather).
- The bot must be an **administrator** of the channel with **Post Messages** and
  **Change info** (the latter only for `setChatTitle`/`setChatDescription`/
  `setChatPhoto`, which are one-offs).
- `TELEGRAM_CHAT_ID`: `@bitstreamapp` (or the numeric `-100...` id).

Rotate the bot token in @BotFather if it was ever shared in plain text.

## Channel profile (one-off)

The channel avatar is the Bitstream mark on a square gradient tile, rendered with
the same geometry as `scripts/make-release-banner.py`. Set the profile:

```bash
curl -s -X POST "https://api.telegram.org/bot$TELEGRAM_BOT_TOKEN/setChatPhoto" \
  -F "chat_id=@bitstreamapp" -F "photo=@avatar.png"
curl -s -X POST "https://api.telegram.org/bot$TELEGRAM_BOT_TOKEN/setChatTitle" \
  --form-string "chat_id=@bitstreamapp" --form-string "title=Bitstream"
curl -s -X POST "https://api.telegram.org/bot$TELEGRAM_BOT_TOKEN/setChatDescription" \
  --form-string "chat_id=@bitstreamapp" \
  --form-string "description=Extension-based Android media center. Install, pick your providers, and start watching. Official release notes and update announcements live here.

Download: https://github.com/itswill00/bitstream/releases/latest"
```

Note: use `--form-string` (not `-F name=value`) for text fields, otherwise a
value starting with `@` is treated by curl as a file upload.

## Caption

Photo captions are limited to **1024 characters**, so keep the announcement
short and link to the release for the full notes. English only.

Template (HTML, `parse_mode=HTML`):

```html
🎬 <b>Bitstream {VERSION}</b>
<i>An extension-based Android media center. Install, pick your providers, start watching.</i>

{SUMMARY_ONE_PARAGRAPH}

<b>🆕 What's new</b>
• {ITEM}
• {ITEM}

<b>🛠️ Fixes</b>
• {ITEM}

<b>📦 Download</b>
• <a href="{URL_ARM64}">arm64-v8a</a> (modern phones)
• <a href="{URL_ARMV7}">armeabi-v7a</a> (32-bit)
• <a href="{URL_UNIVERSAL}">universal</a>

⬇️ Or update in-app: <b>Settings → Check for updates</b>
🔗 <a href="https://github.com/itswill00/bitstream/releases/latest">github.com/itswill00/bitstream/releases/latest</a>

#Bitstream #Android #Streaming
```

Asset URLs follow
`https://github.com/itswill00/bitstream/releases/download/v{VERSION}/bitstream-{VERSION}[-{abi}]-release.apk`.

## Banner

```bash
scripts/make-release-banner.py \
  --version 2026.12.11-1525 \
  --tagline "Subtitles and fullscreen, polished." \
  --chips "Subtitle sync,Zoom fix,Cutout aware,Tap to seek" \
  --out dist/telegram-2026.12.11-1525.png
```

Landscape `1280x720` by default. It needs Pillow; `numpy` is optional (used for
the background glow, with a plain gradient fallback).

## Send (and pin)

```bash
TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@bitstreamapp \
  scripts/telegram-release.sh \
    -c caption.html \
    -p dist/telegram-2026.12.11-1525.png \
    --pin
```

- `--no-notify` sends silently, `--dry-run` prints what would be sent.
- Without `-p/--photo` the caption is sent as a plain text message.
