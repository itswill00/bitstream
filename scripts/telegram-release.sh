#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Send a Bitstream release post to Telegram as a Rich Message, optionally
# pinning it and attaching the evergreen brand banner.
#
# Credentials come from the environment (never commit them):
#   TELEGRAM_BOT_TOKEN   bot token from @BotFather
#   TELEGRAM_CHAT_ID     target channel or user, e.g. @bitstreamapp
#
# Examples:
#   scripts/telegram-release.sh -c post.md -p assets/telegram-banner.jpg
#   TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@bitstreamapp \
#     scripts/telegram-release.sh -c post.md -p assets/telegram-banner.jpg --pin
#   scripts/telegram-release.sh -c post.md --dry-run
#
# Notes:
#   - The content file is Rich Markdown (heading, lists, tables, <details>,
#     <tg-button-row>, and other tags supported by Telegram Rich Messages).
#   - With -p, the script attaches the image as media id "banner". If the
#     markdown does not already reference tg://photo?id=banner, the media
#     block is prepended automatically.
#   - Uses Bot API sendRichMessage (Bot API 10.3+). Rich message limits:
#     32768 characters, 500 blocks, 16 nesting levels, 50 media attachments.
# ---------------------------------------------------------------------------
set -euo pipefail

TOKEN="${TELEGRAM_BOT_TOKEN:-}"
CHAT="${TELEGRAM_CHAT_ID:-}"
CONTENT=""
PHOTO=""
PIN=0
NOTIFY=1
DRY=0

usage() {
  cat <<'EOF'
Usage: TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@channel scripts/telegram-release.sh [options]

  -c, --content FILE   Rich Markdown post file (required)
      --caption FILE   Alias for --content
  -p, --photo FILE     banner image to attach (optional)
      --pin            pin the sent message afterwards
      --no-notify      send silently (no member notification)
      --dry-run        print what would be sent, do nothing
  -h, --help           show this help

With -p, the image is embedded as media id "banner". The markdown may then
reference ![](tg://photo?id=banner); if it does not, the script prepends it.
EOF
}

while [ $# -gt 0 ]; do
  case "$1" in
    -c|--content|--caption) CONTENT="${2:-}"; shift 2 ;;
    -p|--photo)             PHOTO="${2:-}";   shift 2 ;;
    --pin)                  PIN=1;  shift ;;
    --no-notify)            NOTIFY=0; shift ;;
    --dry-run)              DRY=1;  shift ;;
    -h|--help)              usage; exit 0 ;;
    *) echo "Unknown argument: $1" >&2; usage; exit 1 ;;
  esac
done

[ -n "$CONTENT" ] || { echo "Missing -c/--content <file>." >&2; usage; exit 1; }
[ -f "$CONTENT" ] || { echo "Content file not found: $CONTENT" >&2; exit 1; }
if [ -n "$PHOTO" ] && [ ! -f "$PHOTO" ]; then echo "Photo file not found: $PHOTO" >&2; exit 1; fi

# Build the rich_message JSON payload. Keeping it in JSON avoids any shell
# escaping issues with tables, HTML tags, quotes, or newlines in the post.
RICH_JSON="$(CONTENT="$CONTENT" PHOTO="$PHOTO" python3 - <<'PY'
import json, os
text = open(os.environ["CONTENT"], encoding="utf-8").read()
photo = os.environ.get("PHOTO", "")
if photo and "tg://photo?id=banner" not in text:
    text = "![](tg://photo?id=banner)\n\n" + text
rich = {"markdown": text}
if photo:
    rich["media"] = [
        {"id": "banner", "media": {"type": "photo", "media": "attach://banner"}}
    ]
print(json.dumps(rich, ensure_ascii=False))
PY
)"
CONTENT_CHARS="$(RICH_JSON="$RICH_JSON" python3 - <<'PY'
import json, os
rich = json.loads(os.environ["RICH_JSON"])
print(len(rich["markdown"]))
PY
)"
if [ "$CONTENT_CHARS" -gt 32768 ]; then
  echo "Rich message is $CONTENT_CHARS characters; the Telegram limit is 32768." >&2
  exit 1
fi

if [ "$DRY" = 1 ]; then
  echo "[dry-run] POST sendRichMessage"
  echo "          chat=${CHAT:-<unset>} notify=$([ "$NOTIFY" = 1 ] && echo yes || echo no) pin=$PIN"
  echo "          content: $CONTENT ($CONTENT_CHARS chars)"
  [ -n "$PHOTO" ] && echo "          photo:   $PHOTO"
  exit 0
fi

[ -n "$TOKEN" ] || { echo "TELEGRAM_BOT_TOKEN is not set." >&2; exit 1; }
[ -n "$CHAT" ]  || { echo "TELEGRAM_CHAT_ID is not set." >&2; exit 1; }

API="https://api.telegram.org/bot$TOKEN"
if [ "$NOTIFY" = 1 ]; then DISABLE_NOTIFY="false"; else DISABLE_NOTIFY="true"; fi

if [ -n "$PHOTO" ]; then
  RESP="$(curl -sS --max-time 120 -X POST "$API/sendRichMessage" \
    --form-string "chat_id=$CHAT" \
    --form-string "disable_notification=$DISABLE_NOTIFY" \
    --form-string "rich_message=$RICH_JSON" \
    -F "banner=@$PHOTO")"
else
  RESP="$(curl -sS --max-time 120 -X POST "$API/sendRichMessage" \
    --form-string "chat_id=$CHAT" \
    --form-string "disable_notification=$DISABLE_NOTIFY" \
    --form-string "rich_message=$RICH_JSON")"
fi

MID="$(printf '%s' "$RESP" | python3 -c 'import sys,json;d=json.load(sys.stdin);print(d["result"]["message_id"] if d.get("ok") else "")' 2>/dev/null || true)"
if [ -z "$MID" ]; then
  echo "Telegram error: $RESP" >&2
  exit 1
fi
echo "Sent message_id=$MID"

if [ "$PIN" = 1 ]; then
  PRESP="$(curl -sS --max-time 30 -X POST "$API/pinChatMessage" \
    --form-string "chat_id=$CHAT" --form-string "message_id=$MID" \
    --form-string "disable_notification=true")"
  printf '%s' "$PRESP" | python3 -c 'import sys,json;d=json.load(sys.stdin);print("Pinned" if d.get("ok") else "Pin failed: %s" % d)'
fi
