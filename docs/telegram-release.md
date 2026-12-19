# Telegram release posts

How to announce a Bitstream release on the Telegram channel (`@bitstreamapp`).
Posts use Telegram **Rich Messages** (`sendRichMessage`, Bot API 10.3+), not
plain photo captions. Credentials come from the environment and are never
committed.

## One-time setup

- `TELEGRAM_BOT_TOKEN`: token of the channel bot (from @BotFather).
- The bot must be an **administrator** of the channel with **Post Messages** and
  **Change info** (the latter only for `setChatTitle`/`setChatDescription`/
  `setChatPhoto`, which are one-offs).
- `TELEGRAM_CHAT_ID`: `@bitstreamapp` (or the numeric `-100...` id).
- For a test post, point `TELEGRAM_CHAT_ID` at a private chat or a test chat
  instead of the public channel.

Rotate the bot token in @BotFather if it was ever shared in plain text.

## Channel profile (one-off)

The channel avatar is the Bitstream mark on a square gradient tile. Set the
profile:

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

## Banner

The release banner is a single **evergreen** brand asset:

`assets/telegram-banner.jpg`

It is reused for every update post. Keep version numbers, dates, release labels
and feature lists out of the image; those belong in the rich message below it.
Pass the banner with `-p` and the script uploads it via multipart and embeds it
as media id `banner` (`tg://photo?id=banner`). No public image URL is needed.

`scripts/make-release-banner.py` remains available as an optional fallback or
avatar renderer, but do not generate a different banner per release unless the
maintainer explicitly asks for one.

## Rich message content

Write the post as **Rich Markdown** in a file, for example `post.md`. Rich
Messages support headings, lists, tables, block quotes, collapsible `<details>`,
inline buttons, dividers, and footers. Keep the post in English and link to the
GitHub release for the complete notes.

Recommended structure:

```markdown
## 🎬 Bitstream `2026.12.19-1301`

*Extension-based Android media center. Install, pick your providers, start watching.*

<aside>One-sentence release focus.<cite>Release focus</cite></aside>

---

### ✨ Highlights

- **Feature**: what changed and why it matters.

<details open>
<summary><b>📦 What's inside</b></summary>

- **Area**: concise user-facing change.
- **Fixes**: concise fix.

</details>

<details>
<summary><b>📄 Full release notes</b></summary>

- **Area**: more detail.
- [Read the complete release notes on GitHub](https://github.com/itswill00/bitstream/releases/tag/v<VERSION>)

</details>

---

### ⬇️ Download

| Build | Best for | Download |
|:--|:--|:--|
| **Universal** | Any device, safest choice | [Download APK](https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-release.apk) |
| **arm64-v8a** | Modern phones | [Download APK](https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-arm64-v8a-release.apk) |
| **armeabi-v7a** | Older 32-bit devices | [Download APK](https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-armeabi-v7a-release.apk) |

<tg-button-row align="center">
<tg-button type="url" style="primary" url="https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-release.apk">Universal APK</tg-button>
<tg-button type="url" style="success" url="https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-arm64-v8a-release.apk">arm64-v8a</tg-button>
<tg-button type="url" url="https://github.com/itswill00/bitstream/releases/download/v<VERSION>/bitstream-<VERSION>-armeabi-v7a-release.apk">armeabi-v7a</tg-button>
</tg-button-row>

Update in-app: **Settings → Check for updates**

<footer>Bitstream <VERSION> · #Bitstream #Android #Streaming</footer>
```

Asset URLs follow
`https://github.com/itswill00/bitstream/releases/download/v{VERSION}/bitstream-{VERSION}[-{abi}]-release.apk`.

Rich message limits: **32768 characters**, **500 blocks**, **16 levels** of
nesting, and **50 media attachments**. Reference:
https://core.telegram.org/bots/api/rich-messages.md

## Send (and pin)

Test in a private chat or test chat first:

```bash
TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@testchat \
  scripts/telegram-release.sh \
    -c post.md \
    -p assets/telegram-banner.jpg
```

Then post to the public channel and pin it:

```bash
TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@bitstreamapp \
  scripts/telegram-release.sh \
    -c post.md \
    -p assets/telegram-banner.jpg \
    --pin
```

- `--no-notify` sends silently, `--dry-run` prints what would be sent without
  calling Telegram.
- With `-p`, the script attaches the image as media id `banner`; if `post.md`
  does not already reference `![](tg://photo?id=banner)`, the script prepends
  it.
- Without `-p`, the same rich message is sent without a banner.
- Use `--caption` as an alias for `--content` if needed.
