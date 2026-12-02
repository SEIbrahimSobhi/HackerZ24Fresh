#!/usr/bin/env bash
# Install the already-built debug APK on the connected, authorized device.
set -euo pipefail

cd "$(dirname "$0")/.."

APK="app/build/outputs/apk/debug/app-debug.apk"
[ -f "$APK" ] || {
  echo "APK not found. Run ./scripts/build-debug.sh first." >&2
  exit 1
}

command -v adb >/dev/null || {
  echo "adb not on PATH. Add \$ANDROID_HOME/platform-tools to PATH." >&2
  exit 1
}

adb devices
adb install -r "$APK"
echo "Installed. Open 'Hacker Z24' on the phone."
