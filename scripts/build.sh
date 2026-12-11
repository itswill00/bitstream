#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Bitstream smart build script
#
#   - Dirty / incremental build by DEFAULT (fast: keeps Gradle daemon + build cache).
#   - Clean is opt-in only (--clean) and prints a warning, because it is slower.
#   - Version defaults to a full date-time stamp: YYYY.MM.DD-HHMM
#
# Examples:
#   scripts/build.sh                      # incremental debug build
#   scripts/build.sh -t release           # incremental release + auto-sign (if keystore)
#   scripts/build.sh -t release -v 2026.12.10-2152 -s
#   scripts/build.sh -i                   # build debug and install via adb
#   scripts/build.sh --config-cache       # enable Gradle configuration cache
#   scripts/build.sh --clean              # explicit clean (slower)
# ---------------------------------------------------------------------------
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

TYPE="debug"
VERSION=""
DO_SIGN="-1"        # -1 = auto, 1 = force, 0 = never
DO_INSTALL=0
DO_CLEAN=0
CONFIG_CACHE=0

DIST="$PROJECT_DIR/dist"
KEYSTORE="${BITSTREAM_KEYSTORE:-$HOME/.bitstream-keys/bitstream-release.jks}"
KS_ALIAS="${BITSTREAM_KEY_ALIAS:-bitstream}"
# Never hardcode the password: export BITSTREAM_KEY_PASS to sign release builds.
KS_PASS="${BITSTREAM_KEY_PASS:-}"

usage() {
  sed -n '2,20p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
}

while [ $# -gt 0 ]; do
  case "$1" in
    -t|--type)        TYPE="${2:-}"; shift 2 ;;
    -v|--version)     VERSION="${2:-}"; shift 2 ;;
    -s|--sign)        DO_SIGN=1; shift ;;
    --no-sign)        DO_SIGN=0; shift ;;
    -i|--install)     DO_INSTALL=1; shift ;;
    -c|--clean)       DO_CLEAN=1; shift ;;
    --config-cache)   CONFIG_CACHE=1; shift ;;
    -h|--help)        usage; exit 0 ;;
    *) echo "Argumen tidak dikenal: $1"; usage; exit 1 ;;
  esac
done

case "$TYPE" in
  debug)   TASK=":app:assembleDebug" ;;
  release) TASK=":app:assembleRelease" ;;
  *) echo "Tipe harus 'debug' atau 'release'"; exit 1 ;;
esac

# --- SDK detection -----------------------------------------------------------
if [ -z "${ANDROID_HOME:-}" ]; then
  for candidate in "$HOME/Android/Sdk" /opt/android-sdk /usr/lib/android-sdk; do
    if [ -d "$candidate/platforms" ]; then ANDROID_HOME="$candidate"; break; fi
  done
fi
if [ -z "${ANDROID_HOME:-}" ] || [ ! -d "$ANDROID_HOME" ]; then
  echo "Android SDK tidak ditemukan. Set ANDROID_HOME." >&2
  exit 1
fi
export ANDROID_HOME
export ANDROID_SDK_ROOT="$ANDROID_HOME"

# --- Version (date + time) ---------------------------------------------------
[ -n "$VERSION" ] || VERSION="$(date +%Y.%m.%d-%H%M)"
VCODE="$(date +%s)"

# --- Gradle args -------------------------------------------------------------
GRADLE_ARGS=(
  "$TASK"
  "-PbitstreamVersion=$VERSION"
  "-PbitstreamVersionCode=$VCODE"
  "--build-cache"
  "--parallel"
  "--console=plain"
)
[ "$CONFIG_CACHE" = 1 ] && GRADLE_ARGS+=("--configuration-cache")

if [ "$DO_CLEAN" = 1 ]; then
  echo "⚠️  Clean build diminta — ini membuang cache dan lebih lambat."
  ./gradlew :app:clean --console=plain
else
  echo "⚡ Dirty / incremental build (cache dipakai)."
fi

echo "▶ Building $TYPE  version=$VERSION  code=$VCODE"
START=$(date +%s)
./gradlew "${GRADLE_ARGS[@]}"
ELAPSED=$(( $(date +%s) - START ))

# --- Collect + sign ----------------------------------------------------------
mkdir -p "$DIST"

if [ "$TYPE" = "release" ]; then
  UNSIGNED="$PROJECT_DIR/app/build/outputs/apk/release/app-release-unsigned.apk"
  SIGNED="$PROJECT_DIR/app/build/outputs/apk/release/app-release.apk"
  INPUT=""
  [ -f "$SIGNED" ] && INPUT="$SIGNED"
  [ -z "$INPUT" ] && [ -f "$UNSIGNED" ] && INPUT="$UNSIGNED"

  if [ -z "$INPUT" ]; then
    echo "APK release tidak ditemukan." >&2; exit 1
  fi

  # Auto-sign only when a keystore and password are available.
  if [ "$DO_SIGN" != "0" ] && [ -f "$KEYSTORE" ] && [ -z "$KS_PASS" ]; then
    echo "⚠️  Keystore found but BITSTREAM_KEY_PASS is not set — building unsigned."
  fi

  if [ "$DO_SIGN" != "0" ] && [ -f "$KEYSTORE" ] && [ -n "$KS_PASS" ]; then
    BUILD_TOOLS="$(ls -d "$ANDROID_HOME"/build-tools/* 2>/dev/null | sort -V | tail -1)"
    APKSIGNER="$BUILD_TOOLS/apksigner"
    if [ -x "$APKSIGNER" ] && [ "$INPUT" = "$UNSIGNED" ]; then
      OUT="$DIST/bitstream-$VERSION-release.apk"
      echo "▶ Signing with $KEYSTORE"
      "$APKSIGNER" sign \
        --ks "$KEYSTORE" --ks-key-alias "$KS_ALIAS" \
        --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
        --out "$OUT" "$INPUT"
      "$APKSIGNER" verify "$OUT" && echo "✓ Signature verified"
      INPUT="$OUT"
    fi
  fi

  if [ "$INPUT" != "$DIST/bitstream-$VERSION-release.apk" ]; then
    cp "$INPUT" "$DIST/bitstream-$VERSION-release.apk"
  fi
  OUTPUT="$DIST/bitstream-$VERSION-release.apk"
else
  OUTPUT="$DIST/bitstream-$VERSION-debug.apk"
  cp "$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk" "$OUTPUT"
fi

# --- Install (optional) ------------------------------------------------------
if [ "$DO_INSTALL" = 1 ]; then
  ADB="$ANDROID_HOME/platform-tools/adb"
  [ -x "$ADB" ] || ADB="adb"
  "$ADB" install -r "$OUTPUT"
fi

# --- Summary -----------------------------------------------------------------
SIZE="$(du -h "$OUTPUT" | cut -f1)"
echo ""
echo "────────────────────────────────────────────"
echo " Bitstream $TYPE build"
echo " version : $VERSION"
echo " output  : $OUTPUT  ($SIZE)"
echo " time    : ${ELAPSED}s ($([ "$DO_CLEAN" = 1 ] && echo clean || echo incremental))"
echo "────────────────────────────────────────────"
echo "$OUTPUT" > "$DIST/latest-$TYPE.txt"