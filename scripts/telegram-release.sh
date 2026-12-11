#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Send a Bitstream release post to Telegram, optionally pinning it.
#
# Credentials come from the environment (never commit them):
#   TELEGRAM_BOT_TOKEN   bot token from @BotFather
#   TELEGRAM_CHAT_ID     target channel or user, e.g. @bitstreamapp
#
# Examples:
#   scripts/telegram-release.sh -c caption.html -p banner.png
#   TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@bitstreamapp \
#     scripts/telegram-release.sh -c caption.html -p banner.png --pin
#   scripts/telegram-release.sh -c caption.html --dry-run
#
# Notes:
#   - Caption must be at most 1024 characters (Telegram photo caption limit).
#   - Text fields are sent with --form-string so values starting with @ or
#     containing ; or , are not misread as curl file/type modifiers.
# ---------------------------------------------------------------------------
set -euo pipefail

TOKEN="${TELEGRAM_BOT_TOKEN:-}"
CHAT="${TELEGRAM_CHAT_ID:-}"
CAPTION=""
PHOTO=""
PIN=0
NOTIFY=1
DRY=0

usage() {
  cat <<'EOF'
Usage: TELEGRAM_BOT_TOKEN=... TELEGRAM_CHAT_ID=@channel scripts/telegram-release.sh [options]

  -c, --caption FILE   HTML caption/announcement file (required)  [<=1024 chars]
  -p, --photo FILE     landscape banner to attach (optional)
      --pin            pin the sent message afterwards
      --no-notify      send silently (no member notification)
      --dry-run        print what would be sent, do nothing
  -h, --help           show this help

If --photo is omitted the caption is sent as a plain text message.
EOF
}

while [ $# -gt 0 ]; do
  case "$1" in
    -c|--caption) CAPTION="${2:-}"; shift 2 ;;
    -p|--photo)   PHOTO="${2:-}";   shift 2 ;;
    --pin)        PIN=1;  shift ;;
    --no-notify)  NOTIFY=0; shift ;;
    --dry-run)    DRY=1; shift ;;
    -h|--help)    usage; exit 0 ;;
    *) echo "Unknown argument: $1" >&2; usage; exit 1 ;;
  esac
done

[ -n "$TOKEN" ]   || { echo "TELEGRAM_BOT_TOKEN is not set." >&2; exit 1; }
[ -n "$CHAT" ]    || { echo "TELEGRAM_CHAT_ID is not set." >&2; exit 1; }
[ -n "$CAPTION" ] || { echo "Missing -c/--caption <file>." >&2; usage; exit 1; }
[ -f "$CAPTION" ] || { echo "Caption file not found: $CAPTION" >&2; exit 1; }
if [ -n "$PHOTO" ] && [ ! -f "$PHOTO" ]; then echo "Photo file not found: $PHOTO" >&2; exit 1; fi

API="https://api.telegram.org/bot$TOKEN"
if [ "$NOTIFY" = 1 ]; then NOTIFY_ARG="false"; else NOTIFY_ARG="true"; fi

if [ -n "$PHOTO" ]; then
  METHOD="sendPhoto"
  ARGS=(--form-string "chat_id=$CHAT" --form-string "parse_mode=HTML"
        --form-string "disable_notification=$NOTIFY_ARG"
        -F "photo=@$PHOTO" --form-string "caption=<PLACEHOLDER>")
else
  METHOD="sendMessage"
  ARGS=(--form-string "chat_id=$CHAT" --form-string "parse_mode=HTML"
        --form-string "disable_notification=$NOTIFY_ARG"
        --form-string "text=<PLACEHOLDER>" --form-string 'link_preview_options={"is_disabled":true}')
fi

if [ "$DRY" = 1 ]; then
  echo "[dry-run] POST $API/$METHOD"
  echo "          chat=$CHAT notify=$([ "$NOTIFY" = 1 ] && echo yes || echo no) pin=$PIN"
  echo "          caption: $CAPTION ($(wc -c < "$CAPTION" | tr -d ' ') bytes)"
  [ -n "$PHOTO" ] && echo "          photo:   $PHOTO"
  exit 0
fi

# Load the text and inject it (keeps curl from misparsing leading @ / ; / ,).
TEXT="$(cat "$CAPTION")"
for i in "${!ARGS[@]}"; do
  case "${ARGS[$i]}" in
    "caption=<PLACEHOLDER>") ARGS[$i]="caption=$TEXT" ;;
    "text=<PLACEHOLDER>")    ARGS[$i]="text=$TEXT" ;;
  esac
done

RESP="$(curl -sS --max-time 120 -X POST "$API/$METHOD" "${ARGS[@]}")"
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
