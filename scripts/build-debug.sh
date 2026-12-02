#!/usr/bin/env bash
# Build the debug APK on Kali Linux (or any Linux with JDK 17 + Android SDK 35).
set -euo pipefail

cd "$(dirname "$0")/.."

JAVA_HOME="${JAVA_HOME:-/opt/jdk-17}"
ANDROID_HOME="${ANDROID_HOME:-/home/kali/android-sdk}"
ANDROID_SDK_ROOT="$ANDROID_HOME"
export JAVA_HOME ANDROID_HOME ANDROID_SDK_ROOT
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

fail() { echo "ERROR: $*" >&2; exit 1; }

[ -x "$JAVA_HOME/bin/java" ] || fail "JDK not found at $JAVA_HOME (set JAVA_HOME)"
[ -d "$ANDROID_HOME/platforms/android-35" ] || \
  fail "android-35 missing. Run: sdkmanager \"platforms;android-35\" \"build-tools;35.0.0\""
[ -d "$ANDROID_HOME/build-tools/35.0.0" ] || \
  fail "build-tools 35.0.0 missing. Run: sdkmanager \"build-tools;35.0.0\""

if [ ! -f local.properties ]; then
  echo "sdk.dir=$ANDROID_HOME" > local.properties
  echo "Created local.properties -> $ANDROID_HOME"
fi

echo "JDK:    $JAVA_HOME"
echo "SDK:    $ANDROID_HOME"
echo "Build:  clean testDebugUnitTest assembleDebug"

./gradlew clean testDebugUnitTest assembleDebug --no-daemon "$@"

APK="app/build/outputs/apk/debug/app-debug.apk"
[ -f "$APK" ] || fail "APK was not produced"
echo
echo "APK: $APK"
ls -lh "$APK"
